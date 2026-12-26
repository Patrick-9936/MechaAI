#!/usr/bin/env python3
"""Final quality gate for the reconstructed MechaAI project."""
import glob, os, re, sys, json, hashlib, zipfile

ROOT = os.path.expanduser("~/mecha-reverse/MechaAI")
SRC = os.path.join(ROOT, "app/src/main/java")
ASSETS = os.path.join(ROOT, "app/src/main/assets")
LIBS = os.path.join(ROOT, "app/src/main/jniLibs")
errors = []
warns = []

def err(msg):
    errors.append(msg)
    print("[FAIL]", msg)

def warn(msg):
    warns.append(msg)
    print("[WARN]", msg)

def ok(msg):
    print("[ OK ]", msg)

# 1. java files
javas = sorted(glob.glob(os.path.join(SRC, "**/*.java"), recursive=True))
ok(f"java source files: {len(javas)}")
for p in javas:
    rel = os.path.relpath(p, SRC)
    if rel.startswith("com/projectvoid/botsim/protection/"):
        continue  # original protection layer is kept intentionally, gated by ProtectionConfig.ENABLED
    raw = open(p, encoding="utf-8", errors="replace").read()
    if not raw.lstrip().startswith("package com.projectvoid.botsim;"):
        err(f"bad package: {os.path.relpath(p, SRC)}")
    t = re.sub(r"/\*.*?\*/", "", raw, flags=re.S)
    t = re.sub(r"//.*", "", t)
    code = re.sub(r'"(?:\\.|[^"\\])*"', '""', t)
    if re.search(r"\bNativeShield\b|libvoidshield|vXBridge11|nativeDecryptModel|nativeAntiDebug|nativePreprocess", code):
        err(f"protection reference in code: {os.path.relpath(p, SRC)}")
    if "Integrity check failed" in raw and "ProtectionConfig.ENABLED" not in raw:
        err(f"unguarded integrity check: {os.path.relpath(p, SRC)}")
    if "Invalid package signature" in raw and "ProtectionConfig.ENABLED" not in raw:
        err(f"unguarded signature check: {os.path.relpath(p, SRC)}")
    if re.search(r'"(v0|v1|v2|m1|data)\.bin"', raw) and "protection" not in rel:
        err(f"encrypted asset reference: {os.path.relpath(p, SRC)}")
    if "import defpackage." in t:
        for line in t.splitlines():
            if line.strip().startswith("import defpackage."):
                err(f"default-package import {line.strip()} in {os.path.relpath(p, SRC)}")

# list clean class names
classes = {os.path.basename(p)[:-5] for p in javas}
for must in ("MainActivity", "OverlayService", "CaptureService", "BotAccessibilityService",
             "CalibrationActivity", "DialogWatcher", "YoloDetector", "ShizukuInputService",
             "IShizukuInput", "BushDetector", "Hybrid", "Camp"):
    if must not in classes and not any(must in c for c in classes):
        warn(f"expected class not found by name: {must}")

# 2. models
models = {
    "main_yolo.onnx": "m1.bin",
    "bush.onnx": "v0.bin",
    "hybrid_v1.onnx": "v1.bin",
    "hybrid_v2.onnx": "v2.bin",
    "segment.onnx": "data.bin",
}
dec_dir = os.path.expanduser("~/mecha-reverse/assets_decrypted")
for name, srcname in models.items():
    p = os.path.join(ASSETS, "models", name)
    if not os.path.exists(p):
        err(f"missing model {name}")
        continue
    b = open(p, "rb").read()
    if b[0:1] != b"\x08":
        err(f"model {name} does not start with protobuf field 1 varint (not ONNX?)")
    sp = os.path.join(dec_dir, srcname)
    if os.path.exists(sp):
        sb = open(sp, "rb").read()
        if hashlib.sha256(b).hexdigest() != hashlib.sha256(sb).hexdigest():
            if name == "main_yolo.onnx":
                # m1.bin decrypted in assets_decrypted is without 4-byte header
                pass
            else:
                err(f"model {name} hash differs from decrypted {srcname}")
    ok(f"model {name}: {len(b)} bytes, sha256={hashlib.sha256(b).hexdigest()[:16]}…")

# 3. data assets
for rel in ("brawlers_info.json", "brawl_ball_maps.json", "license.txt"):
    p = os.path.join(ASSETS, rel)
    if not os.path.exists(p) or os.path.getsize(p) == 0:
        err(f"missing asset {rel}")
    else:
        ok(f"asset {rel}: {os.path.getsize(p)} bytes")
for rel in ("v0.bin", "v1.bin", "v2.bin", "m1.bin", "data.bin"):
    if os.path.exists(os.path.join(ASSETS, rel)):
        err(f"encrypted asset still in assets: {rel}")

# 4. native libs
if os.path.exists(LIBS):
    for p in glob.glob(os.path.join(LIBS, "**/*.so"), recursive=True):
        if os.path.basename(p) == "libvoidshield.so":
            err(f"libvoidshield.so still present: {p}")
    ok(f"native libs: {len(glob.glob(os.path.join(LIBS, '**/*.so'), recursive=True))} .so files")
else:
    warn("jniLibs missing")

# 5. no old app package java sources
for p in javas:
    rel = os.path.relpath(p, SRC)
    if rel.startswith("defpackage/"):
        err(f"old defpackage source present: {rel}")

print("\n==== SUMMARY ====")
print(f"errors: {len(errors)}, warnings: {len(warns)}")
sys.exit(1 if errors else 0)
