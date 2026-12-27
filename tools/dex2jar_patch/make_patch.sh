#!/data/data/com.termux/files/usr/bin/bash
# Regenerates the patched dex2jar 2.4 NewTransformer classes from lib/dex-ir-v2.4.jar.
# Usage: tools/dex2jar_patch/make_patch.sh <dex2jar/lib dir> <out classes dir>
# (the outer reverse workspace wrapper is ~/mecha-reverse/tools/dex2jar/patch/make_patch.sh)
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
LIB="${1:?dex2jar lib dir}"
OUT="${2:-$HERE/patched}"
ASM_CP="$LIB/asm-9.5.jar:$LIB/asm-tree-9.5.jar:$LIB/asm-commons-9.5.jar"
mkdir -p "$HERE/build"
javac -cp "$ASM_CP" -d "$HERE/build" "$HERE/PatchNewTransformer.java"
rm -rf "$OUT"
java -Xmx256m -cp "$ASM_CP:$HERE/build" PatchNewTransformer "$LIB/dex-ir-v2.4.jar" "$OUT"
