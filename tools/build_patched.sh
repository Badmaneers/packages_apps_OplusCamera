#!/usr/bin/env bash
# Reassembles the stock OplusCamera APK, applies smali patches, compiles
# compat + helper classes into classes3.dex, injects 61 LUT assets, and signs.
set -euo pipefail

REPO_DIR="$(cd "$(dirname "$0")/.." && pwd)"
TOOLS_DIR="${OPLUS_CAM_TOOLS:-/home/zylex/Desktop/even/cam/tools}"
OUT_APK="${1:-$REPO_DIR/OplusCamera.apk}"
WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

JAVA="$TOOLS_DIR/jdk/bin/java"
JAVAC="$TOOLS_DIR/jdk/bin/javac"
[[ -x "$JAVA" ]] || JAVA="$(command -v java)"
[[ -x "$JAVAC" ]] || JAVAC="$(command -v javac)"

echo "[1/6] Reassembling stock APK..."
cat "$REPO_DIR"/parts/OplusCamera_orig.apk.part* > "$WORK_DIR/orig.apk"
expected="$(awk '{print $1}' "$REPO_DIR/OplusCamera_orig.apk.sha256")"
actual="$(sha256sum "$WORK_DIR/orig.apk" | awk '{print $1}')"
if [[ "$expected" != "$actual" ]]; then
    echo "SHA256 mismatch: expected=$expected actual=$actual" >&2
    exit 1
fi

echo "[2/6] Disassembling classes.dex..."
python3 -c "
import zipfile
with zipfile.ZipFile('$WORK_DIR/orig.apk') as z:
    with open('$WORK_DIR/classes_orig.dex', 'wb') as f:
        f.write(z.read('classes.dex'))
"
"$JAVA" -jar "$TOOLS_DIR/baksmali.jar" d "$WORK_DIR/classes_orig.dex" -o "$WORK_DIR/smali"

echo "[3/6] Applying smali patch..."
(cd "$WORK_DIR/smali" && patch -p1 < "$REPO_DIR/patches/oplus_camera_fixes.patch")
"$JAVA" -jar "$TOOLS_DIR/smali.jar" a "$WORK_DIR/smali" -o "$WORK_DIR/classes.dex"

echo "[4/6] Compiling compat + helper classes into classes3.dex..."
mkdir -p "$WORK_DIR/compat_classes" "$WORK_DIR/extra_classes" "$WORK_DIR/dex3"
"$JAVAC" -cp "$TOOLS_DIR/android-33.jar" -d "$WORK_DIR/compat_classes" $(find "$REPO_DIR/compat/src" -name '*.java')
"$JAVAC" -cp "$TOOLS_DIR/android-33.jar:$WORK_DIR/compat_classes" -d "$WORK_DIR/extra_classes" $(find "$REPO_DIR/extras_src" -name '*.java')
"$JAVA" -cp "$TOOLS_DIR/r8.jar" com.android.tools.r8.D8 --min-api 28 --lib "$TOOLS_DIR/android-33.jar" \
    --output "$WORK_DIR/dex3" $(find "$WORK_DIR/compat_classes" "$WORK_DIR/extra_classes" -name '*.class')

echo "[5/6] Repacking APK with patched dex + LUT assets..."
python3 -c "
import zipfile, os
lut_dir = '$REPO_DIR/assets/videofilter_lut'
with zipfile.ZipFile('$WORK_DIR/orig.apk', 'r') as zin, zipfile.ZipFile('$WORK_DIR/patched.apk', 'w') as zout:
    for item in zin.infolist():
        if item.filename in ('classes.dex', 'classes3.dex') or item.filename.startswith('META-INF/'):
            continue
        if item.filename.startswith('assets/videofilter_lut/'):
            continue
        zout.writestr(item, zin.read(item.filename))
    with open('$WORK_DIR/classes.dex', 'rb') as f:
        zout.writestr('classes.dex', f.read(), compress_type=zipfile.ZIP_DEFLATED)
    with open('$WORK_DIR/dex3/classes.dex', 'rb') as f:
        zout.writestr('classes3.dex', f.read(), compress_type=zipfile.ZIP_DEFLATED)
    for fn in sorted(os.listdir(lut_dir)):
        with open(os.path.join(lut_dir, fn), 'rb') as f:
            zout.writestr('assets/videofilter_lut/' + fn, f.read(), compress_type=zipfile.ZIP_STORED)
"

echo "[6/6] Aligning and signing APK..."
mkdir -p "$WORK_DIR/signed"
"$JAVA" -jar "$TOOLS_DIR/uber-apk-signer.jar" --apks "$WORK_DIR/patched.apk" -o "$WORK_DIR/signed"
cp "$WORK_DIR/signed/patched-aligned-debugSigned.apk" "$OUT_APK"
echo "Done: $OUT_APK"
