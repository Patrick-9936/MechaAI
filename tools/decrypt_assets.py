#!/usr/bin/env python3
"""Reproducible asset decryptor for Mecha AI Free 2.8.4 (com.projectvoid.botsim).

Reads the original APK (a zip archive expected to contain assets/m1.bin,
assets/v0.bin, assets/v1.bin, assets/v2.bin, assets/data.bin) and restores the
five plaintext ONNX models into an output directory.

Encryption schemes recovered from the app (see docs/NATIVE_SHIELD.md):

  assets/m1.bin (main YOLO)
      NativeShield.nativeDecryptModel(byte[]) in libvoidshield.so:
      4-byte header ("de ad be ef") is skipped; the remaining bytes are XORed
      with a 32-byte key that repeats every 32 bytes.

  assets/v0.bin (BushDetector, vXBridge11.b(data, 0))
  assets/v1.bin (Hybrid v1,         vXBridge11.b(data, 1))
  assets/v2.bin (Hybrid v2,         vXBridge11.b(data, 2))
      AES-256-GCM (128-bit tag). Layout: 12-byte IV || ciphertext || 16-byte tag.
      AAD = single byte {index} (0x00 / 0x01 / 0x02).
      Keys are the vX9.a(index) byte arrays.

  assets/data.bin (zQ5 segmentation, zQb.a(byte[]))
      AES-256-GCM (128-bit tag). Layout: 12-byte IV || ciphertext || 16-byte tag.
      No AAD. Key is the zQb.java byte array.

Usage:
  python3 decrypt_assets.py [APK] [OUT_DIR] [--manifest PATH]

Defaults:
  APK       /storage/emulated/0/Download/Telegram/Mecha-AI-Free-26-Universal.apk
  OUT_DIR   <this repo>/work/assets/models
  --manifest  OUT_DIR/decryption_manifest.json

Requires: Python 3.8+ and `cryptography` (AESGCM). Pure stdlib fallback is not
provided because Python has no built-in AES.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import sys
import zipfile

try:
    from cryptography.hazmat.primitives.ciphers.aead import AESGCM
except ImportError as exc:  # pragma: no cover
    sys.stderr.write("error: pip package 'cryptography' is required (%s)\n" % exc)
    raise SystemExit(2)

DEFAULT_APK = "/storage/emulated/0/Download/Telegram/Mecha-AI-Free-26-Universal.apk"
DEFAULT_OUT = os.path.normpath(
    os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "work", "assets", "models")
)

# 32-byte XOR key from libvoidshield.so .rodata (arm64-v8a @ 0x880, also stored
# obfuscated as p1 XOR p2 at 0x8a0 ^ 0x8c0 / .rodata 0x698 ^ 0x6b8 on armv7).
M1_XOR_KEY = bytes.fromhex(
    "5ae317c9428b6fd12e9408b673fa3561a93f71c258e40b962df7641ab3804cd5"
)
M1_HEADER = bytes.fromhex("deadbeef")

# vX9.a(0..2) / zQb key byte arrays (signed Java bytes -> unsigned).
# NOTE: computed directly from the signed byte[] literals in vX9.java. The
# values quoted in BRIEFING.md contain transcription typos (vX9[0] byte 18,
# vX9[1] byte 23, vX9[2] bytes 6/15/19) and fail GCM tag verification.
GCM_KEYS = {
    0: bytes.fromhex("2c161f2607d62d0f7b9570fecf0ba74d5919a9091c47e01e3ab64fa1a27fe09a"),
    1: bytes.fromhex("25a7b4a49ed6cf1772dd3bf0d84363ae164ddfc86725bfdcd4f227710dee1e80"),
    2: bytes.fromhex("11c66e2b43be9726c5d4b3a1b6eaecfae26f2182a4e1fe7a0d11b2a28ed681a3"),
}
ZQB_KEY = bytes.fromhex(
    "1993e430f9be3d245768bca64b49e346d8500384b90ec7cf34f7b6ae223070e5"
)

GCM_IV_LEN = 12
GCM_TAG_BITS = 128

# (asset name in APK, output name, scheme)
TARGETS = [
    ("m1.bin", "main_yolo.onnx", "xor"),
    ("v0.bin", "bush.onnx", "gcm", 0),
    ("v1.bin", "hybrid_v1.onnx", "gcm", 1),
    ("v2.bin", "hybrid_v2.onnx", "gcm", 2),
    ("data.bin", "segment.onnx", "gcm_data"),
]

# SHA-256 of the plaintext models produced by this script. Used to guarantee
# reproducibility across runs / APK copies.
EXPECTED_SHA256 = {
    "main_yolo.onnx": "bd9e4b81620f452a9e7b049772233fbf24495e2e1e7220fc91b95df9b7f86061",
    "bush.onnx": "8079150e8c04b326d990ef26d4e1ae18b9452c56443623090438af8747731ad7",
    "hybrid_v1.onnx": "7f8c44059f89c519ba19b85a1aac13e37f9bc942f5f45f7bca6df0c0c016fe91",
    "hybrid_v2.onnx": "d2ce7d21b7b5192f9d6691c1f4a9c72eb6bca69a71985bfd509fac2a8497f01a",
    "segment.onnx": "4903f62ed00fccd8f9f93d25f8627b07ade73c1f3e85b83bd82a8beea8ccc2a5",
}


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def decrypt_m1(blob: bytes) -> bytes:
    """Skip the 4-byte header and XOR with the repeating 32-byte key."""
    if len(blob) < 5:
        raise ValueError("m1.bin too short: %d bytes" % len(blob))
    header = blob[:4]
    if header != M1_HEADER:
        # Original asset starts with 0xdeadbeef; warn but keep going so a
        # differently padded build can still be inspected.
        sys.stderr.write(
            "warning: m1.bin header is %s (expected deadbeef)\n" % header.hex()
        )
    body = blob[4:]
    key = M1_XOR_KEY
    klen = len(key)
    out = bytearray(len(body))
    # Byte-for-byte equivalent of nativeDecryptModel: out[i] = body[i] ^ key[i % 32].
    for i, b in enumerate(body):
        out[i] = b ^ key[i % klen]
    return bytes(out)


def decrypt_gcm(blob: bytes, key: bytes, aad: bytes | None) -> bytes:
    """AES-256-GCM: 12-byte IV || ciphertext || 16-byte tag."""
    if len(blob) < GCM_IV_LEN + GCM_TAG_BITS // 8:
        raise ValueError("AES-GCM blob too short: %d bytes" % len(blob))
    nonce = blob[:GCM_IV_LEN]
    ct_and_tag = blob[GCM_IV_LEN:]
    aesgcm = AESGCM(key)
    return aesgcm.decrypt(nonce, ct_and_tag, aad)


def decrypt_asset(name: str, blob: bytes) -> bytes:
    for target in TARGETS:
        if target[0] != name:
            continue
        kind = target[2]
        if kind == "xor":
            return decrypt_m1(blob)
        if kind == "gcm":
            idx = target[3]
            return decrypt_gcm(blob, GCM_KEYS[idx], bytes([idx]))
        if kind == "gcm_data":
            return decrypt_gcm(blob, ZQB_KEY, None)
    raise KeyError(name)


def read_apk_asset(zf: zipfile.ZipFile, name: str) -> bytes:
    candidates = ["assets/" + name, name]
    for cand in candidates:
        try:
            return zf.read(cand)
        except KeyError:
            continue
    raise FileNotFoundError("asset %s not found in APK" % name)


def main(argv: list[str]) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("apk", nargs="?", default=DEFAULT_APK, help="path to original APK")
    ap.add_argument("out_dir", nargs="?", default=DEFAULT_OUT, help="output directory")
    ap.add_argument("--manifest", default=None, help="manifest JSON path (default: OUT_DIR/decryption_manifest.json)")
    ap.add_argument("--no-verify", action="store_true", help="skip SHA-256 verification (not recommended)")
    args = ap.parse_args(argv)

    if not os.path.isfile(args.apk):
        sys.stderr.write("error: APK not found: %s\n" % args.apk)
        return 1
    os.makedirs(args.out_dir, exist_ok=True)
    manifest_path = args.manifest or os.path.join(args.out_dir, "decryption_manifest.json")

    manifest = {
        "apk": os.path.abspath(args.apk),
        "apk_sha256": sha256(open(args.apk, "rb").read()),
        "schemes": {
            "m1.bin": "skip 4-byte header (deadbeef) + repeating 32-byte XOR",
            "v0.bin": "AES-256-GCM, AAD={0x00}, IV=12B prefix, tag=16B suffix (vX9.a(0))",
            "v1.bin": "AES-256-GCM, AAD={0x01}, IV=12B prefix, tag=16B suffix (vX9.a(1))",
            "v2.bin": "AES-256-GCM, AAD={0x02}, IV=12B prefix, tag=16B suffix (vX9.a(2))",
            "data.bin": "AES-256-GCM, no AAD, IV=12B prefix, tag=16B suffix (zQb key)",
        },
        "files": [],
    }

    failures = 0
    with zipfile.ZipFile(args.apk, "r") as zf:
        for target in TARGETS:
            asset_name, out_name = target[0], target[1]
            try:
                enc = read_apk_asset(zf, asset_name)
                plain = decrypt_asset(asset_name, enc)
            except Exception as exc:
                sys.stderr.write("FAIL  %-10s -> %-16s: %s\n" % (asset_name, out_name, exc))
                failures += 1
                continue
            digest = sha256(plain)
            expected = EXPECTED_SHA256[out_name]
            ok = digest == expected
            if not ok and not args.no_verify:
                sys.stderr.write(
                    "FAIL  %-10s -> %-16s: sha256 %s != expected %s\n"
                    % (asset_name, out_name, digest, expected)
                )
                failures += 1
                continue
            out_path = os.path.join(args.out_dir, out_name)
            with open(out_path, "wb") as fh:
                fh.write(plain)
            entry = {
                "asset": "assets/" + asset_name,
                "output": out_path,
                "encrypted_size": len(enc),
                "encrypted_sha256": sha256(enc),
                "size": len(plain),
                "sha256": digest,
                "expected_sha256": expected,
                "verified": ok,
            }
            manifest["files"].append(entry)
            print(
                "OK    %-10s -> %-16s %10d bytes  sha256=%s%s"
                % (asset_name, out_name, len(plain), digest, "" if ok else "  (UNVERIFIED)")
            )

    with open(manifest_path, "w", encoding="utf-8") as fh:
        json.dump(manifest, fh, indent=2, sort_keys=True)
        fh.write("\n")
    print("manifest: %s" % manifest_path)
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv[1:]))
