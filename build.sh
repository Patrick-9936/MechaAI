#!/usr/bin/env bash
# MechaAI offline builder for Termux/Android (no Gradle, no Android SDK install needed).
#
# Pipeline:
#   1. aapt2 compile res/                         -> res.zip
#   2. aapt2 link (manifest, assets, R.java)      -> gen/com/projectvoid/botsim/R.java + base apk
#   3. javac app sources + generated R.java       (cp: android.jar : app/libs/thirdparty.jar)
#   4. d8 --min-api 26 app classes + thirdparty.jar -> classes*.dex
#   5. append classes*.dex + lib/<abi>/*.so (stored) to apk
#   6. zipalign 16 KiB (uncompressed entries; 16KB-page friendly) ; apksigner (debug keystore)
#
# Requires in PATH: javac, d8, aapt2, zipalign, apksigner, keytool, python3, zip
# Env overrides:
#   ANDROID_JAR     path to android.jar (default ~/liquid-blackbox-v2/android/android.jar)
#   APP_JAVA_DIR    app java source dir (default app/src/main/java) — useful for stub tests
#   JAVA_HEAP       javac heap (default 1024m)
#   SKIP_SIGN       set to 1 to stop after zipalign (output build/MechaAI-2.8.4-unsigned.apk)
#   OUT_APK         output apk path (default build/MechaAI-2.8.4-debug.apk)
#   KEYSTORE_PATH   custom keystore (default: auto-generated build/debug.keystore)
#   KEYSTORE_PASS   keystore password (default android)
#   KEY_ALIAS       key alias (default androiddebugkey)
#   KEY_PASS        key password (default = KEYSTORE_PASS)
#
# Output: build/MechaAI-2.8.4-debug.apk  (or -unsigned.apk with SKIP_SIGN=1)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
APP="$ROOT/app/src/main"
JAR="$ROOT/app/libs/thirdparty.jar"
BUILD="$ROOT/build"
ANDROID_JAR="${ANDROID_JAR:-$HOME/liquid-blackbox-v2/android/android.jar}"
JAVA_SRC="${APP_JAVA_DIR:-$APP/java}"
JAVA_HEAP="${JAVA_HEAP:-1024m}"
INTER="$BUILD/intermediate"
OUT="${OUT_APK:-$BUILD/MechaAI-2.8.4-debug.apk}"

die() { echo "build.sh: $*" >&2; exit 1; }

[ -f "$ANDROID_JAR" ] || die "android.jar not found: $ANDROID_JAR (set ANDROID_JAR=...)"
[ -f "$JAR" ] || die "thirdparty.jar not found: $JAR (run ../tools/build_thirdparty_jar.sh)"
[ -f "$APP/AndroidManifest.xml" ] || die "manifest not found"
[ -d "$JAVA_SRC" ] || die "java source dir not found: $JAVA_SRC"
for t in javac d8 aapt2 zipalign apksigner keytool python3 zip; do
    command -v "$t" >/dev/null 2>&1 || die "missing tool: $t"
done

rm -rf "$INTER"
mkdir -p "$INTER/gen" "$INTER/classes" "$INTER/dex"

# --- 1. resources -----------------------------------------------------------
echo "[1/7] aapt2 compile res"
aapt2 compile --dir "$APP/res" -o "$INTER/res.zip"

# --- 2. link resources + assets, generate R.java -----------------------------
echo "[2/7] aapt2 link (manifest + assets + R.java)"
# AGP 8 forbids package="..." in the source manifest (namespace is in build.gradle),
# while aapt2 link requires it. Inject it into a build-only copy.
python3 - "$APP/AndroidManifest.xml" "$INTER/AndroidManifest.xml" <<'PYEOF'
import sys
s = open(sys.argv[1], encoding='utf-8').read()
if 'package="' not in s.split('>', 1)[0]:
    i = s.index('<manifest')
    j = s.index('>', i)
    head = s[i:j]
    s = s[:i] + head + ' package="com.projectvoid.botsim"' + s[j:]
open(sys.argv[2], 'w', encoding='utf-8').write(s)
PYEOF
aapt2 link -I "$ANDROID_JAR" \
    --manifest "$INTER/AndroidManifest.xml" \
    -A "$APP/assets" \
    --java "$INTER/gen" \
    --min-sdk-version 26 --target-sdk-version 35 \
    --version-code 62 --version-name "2.8.4" \
    -0 onnx -0 tflite -0 binarypb -0 prof -0 profm \
    -o "$INTER/base.apk" \
    "$INTER/res.zip"
[ -f "$INTER/gen/com/projectvoid/botsim/R.java" ] || die "R.java was not generated"
[ -f "$INTER/gen/com/projectvoid/botsim/Manifest.java" ] && rm -f "$INTER/gen/com/projectvoid/botsim/Manifest.java"

# --- 3. javac app sources -----------------------------------------------------
echo "[3/7] javac app sources"
find "$JAVA_SRC" -name '*.java' | sort | grep -v '/com/projectvoid/botsim/R\.java$' > "$INTER/app-sources.txt"
N_SRC=$(wc -l < "$INTER/app-sources.txt")
[ "$N_SRC" -gt 0 ] || die "no .java sources found in $JAVA_SRC"
echo "$INTER/gen/com/projectvoid/botsim/R.java" >> "$INTER/app-sources.txt"
javac -J-Xmx"$JAVA_HEAP" -source 8 -target 8 -encoding UTF-8 -nowarn -Xlint:-options \
    -classpath "$ANDROID_JAR:$JAR" \
    -d "$INTER/classes" @"$INTER/app-sources.txt"
( cd "$INTER/classes" && zip -q -r "$INTER/app-classes.jar" . )

# --- 4. d8: app classes + thirdparty.jar -> classes*.dex ----------------------
echo "[4/7] d8 (app classes + thirdparty.jar)"
d8 --min-api 26 --lib "$ANDROID_JAR" --output "$INTER/dex" \
    "$INTER/app-classes.jar" "$JAR" 2>"$INTER/d8.log" || { cat "$INTER/d8.log" >&2; die "d8 failed"; }
if grep -q '^Error' "$INTER/d8.log"; then cat "$INTER/d8.log" >&2; die "d8 reported errors"; fi
ls "$INTER/dex"/classes*.dex >/dev/null 2>&1 || die "d8 produced no dex"
echo "      dex: $(ls "$INTER/dex"/classes*.dex | xargs -n1 basename | tr '\n' ' ')(d8 warnings: $(grep -c '^Warning' "$INTER/d8.log" || true))"

# --- 5. append dex + native libs (stored) to the apk ---------------------------
echo "[5/7] packaging dex + jniLibs"
python3 - "$INTER/base.apk" "$INTER/dex" "$APP/jniLibs" <<'PYEOF'
import os, sys, zipfile
apk, dexdir, jnidir = sys.argv[1:4]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED, allowZip64=True) as z:
    existing = set(z.namelist())
    for f in sorted(os.listdir(dexdir)):
        if f.startswith('classes') and f.endswith('.dex') and f not in existing:
            z.write(os.path.join(dexdir, f), f, compress_type=zipfile.ZIP_DEFLATED)
    for abi in sorted(os.listdir(jnidir)):
        d = os.path.join(jnidir, abi)
        if not os.path.isdir(d):
            continue
        for f in sorted(os.listdir(d)):
            if not f.endswith('.so'):
                continue
            arc = 'lib/%s/%s' % (abi, f)
            if arc in existing:
                continue
            zi = zipfile.ZipInfo.from_file(os.path.join(d, f), arc)
            zi.compress_type = zipfile.ZIP_STORED   # extractNativeLibs=false -> must be stored
            with open(os.path.join(d, f), 'rb') as src, z.open(zi, 'w') as dst:
                while True:
                    buf = src.read(1024 * 1024)
                    if not buf:
                        break
                    dst.write(buf)
PYEOF

# --- 6. zipalign ---------------------------------------------------------------
echo "[6/7] zipalign"
# 16 KiB alignment for uncompressed entries (.so, resources.arsc) -> works on
# 4 KB and 16 KB page-size devices. New build-tools use -P 16 -f 4, old Termux
# zipalign lacks -P so we align everything to 16384.
if zipalign -h 2>&1 | grep -q -- "-P"; then
    zipalign -P 16 -f 4 "$INTER/base.apk" "$INTER/aligned.apk" || die "zipalign failed"
else
    zipalign -f 16384 "$INTER/base.apk" "$INTER/aligned.apk" || die "zipalign failed"
fi
rm -f "$INTER/base.apk" "$INTER/res.zip" "$INTER/app-classes.jar"
rm -rf "$INTER/classes" "$INTER/dex" "$INTER/gen"

if [ "${SKIP_SIGN:-0}" = "1" ]; then
    mv "$INTER/aligned.apk" "$BUILD/MechaAI-2.8.4-unsigned.apk"
    echo "[7/7] skipped signing -> $BUILD/MechaAI-2.8.4-unsigned.apk"
    exit 0
fi

# --- 7. sign (custom keystore via env, or generated debug keystore) -------------
KS="${KEYSTORE_PATH:-$BUILD/debug.keystore}"
KS_PASS="${KEYSTORE_PASS:-android}"
KPASS="${KEY_PASS:-$KS_PASS}"
KALIAS="${KEY_ALIAS:-androiddebugkey}"
if [ -z "${KEYSTORE_PATH:-}" ] && [ ! -f "$KS" ]; then
    echo "[7/7] apksigner (generated debug key)"
    keytool -genkeypair -v -keystore "$KS" -storepass "$KS_PASS" -keypass "$KPASS" \
        -alias "$KALIAS" -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1 || die "keytool failed"
else
    echo "[7/7] apksigner ($KS)"
fi
[ -f "$KS" ] || die "keystore not found: $KS"
rm -f "$OUT"
apksigner sign --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KPASS" \
    --ks-key-alias "$KALIAS" --v1-signing-enabled false --v2-signing-enabled true \
    --v4-signing-enabled false \
    --in "$INTER/aligned.apk" --out "$OUT"
rm -f "$INTER/aligned.apk"
apksigner verify --verbose "$OUT" >/dev/null 2>&1 || die "apksigner verify failed"
rm -rf "$INTER"
echo "OK: $OUT ($(du -h "$OUT" | cut -f1))"
