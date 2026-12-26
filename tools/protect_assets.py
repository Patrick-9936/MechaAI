#!/usr/bin/env python3
"""Re-encrypt plain ONNX models in assets/models/ into the original protected .bin assets.

Layout (identical to Mecha AI Free 2.8.4):
  m1.bin    : b"\\xde\\xad\\xbe\\xef" + XOR(plain, KeyA[i%32] ^ KeyB[i%32])
  v0.bin    : IV(12) + AES-256-GCM(key0, AAD=b"\\x00") ciphertext + tag(16)
  v1.bin    : IV(12) + AES-256-GCM(key1, AAD=b"\\x01") ciphertext + tag(16)
  v2.bin    : IV(12) + AES-256-GCM(key2, AAD=b"\\x02") ciphertext + tag(16)
  data.bin  : IV(12) + AES-256-GCM(data_key, no AAD) ciphertext + tag(16)

Output: <project>/app/src/main/assets/protected/{m1,v0,v1,v2,data}.bin
Then set ProtectionConfig.ENABLED = true (or use `Tools > protect` scripts) to activate.
"""
import os, sys, hashlib
from cryptography.hazmat.primitives.ciphers.aead import AESGCM

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PROJECT = ROOT
MODELS = os.path.join(PROJECT, "app", "src", "main", "assets", "models")
OUT = os.path.join(PROJECT, "app", "src", "main", "assets", "protected")

KEY_A = bytes.fromhex("1fa2773be8059c44d06229b15e8a13f67d0c9138c54f26ab88146ef32a9751c0")
KEY_B = bytes.fromhex("454160f2aa8ef395fef621072d702697d433e0fa9dab2d3da5e30ae999171d15")
# Correct AES-GCM keys computed from the signed byte[] arrays in vX9.java
# (the values in BRIEFING.md have typos: vX9[0] byte 18, vX9[1] byte 23,
# vX9[2] bytes 6/15/19).
GCM_KEYS = [
    bytes.fromhex("2c161f2607d62d0f7b9570fecf0ba74d5919a9091c47e01e3ab64fa1a27fe09a"),
    bytes.fromhex("25a7b4a49ed6cf1772dd3bf0d84363ae164ddfc86725bfdcd4f227710dee1e80"),
    bytes.fromhex("11c66e2b43be9726c5d4b3a1b6eaecfae26f2182a4e1fe7a0d11b2a28ed681a3"),
]
DATA_KEY = bytes.fromhex("1993e430f9be3d245768bca64b49e346d8500384b90ec7cf34f7b6ae223070e5")


def enc_gcm(plain, key, aad):
    iv = os.urandom(12)
    ct_tag = AESGCM(key).encrypt(iv, plain, aad)
    return iv + ct_tag


def main():
    os.makedirs(OUT, exist_ok=True)
    jobs = [
        ("main_yolo.onnx", "m1.bin", "xor"),
        ("bush.onnx", "v0.bin", (0, b"\x00")),
        ("hybrid_v1.onnx", "v1.bin", (1, b"\x01")),
        ("hybrid_v2.onnx", "v2.bin", (2, b"\x02")),
        ("segment.onnx", "data.bin", "data"),
    ]
    for src, dst, mode in jobs:
        plain = open(os.path.join(MODELS, src), "rb").read()
        if mode == "xor":
            out = b"\xde\xad\xbe\xef" + bytes(b ^ KEY_A[i & 31] ^ KEY_B[i & 31] for i, b in enumerate(plain))
            # verify
            assert bytes(out[4 + i] ^ KEY_A[i & 31] ^ KEY_B[i & 31] for i in range(len(plain))) == plain
        elif mode == "data":
            out = enc_gcm(plain, DATA_KEY, None)
            assert AESGCM(DATA_KEY).decrypt(out[:12], out[12:], None) == plain
        else:
            idx, aad = mode
            out = enc_gcm(plain, GCM_KEYS[idx], aad)
            assert AESGCM(GCM_KEYS[idx]).decrypt(out[:12], out[12:], aad) == plain
        open(os.path.join(OUT, dst), "wb").write(out)
        print(f"{src} -> protected/{dst}: {len(plain)} -> {len(out)} bytes sha256={hashlib.sha256(out).hexdigest()[:16]}")
    print("\nDone. Set ProtectionConfig.ENABLED = true (or build with --protect) to use protected assets.")


if __name__ == "__main__":
    main()
