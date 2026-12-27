#!/usr/bin/env bash
set -euo pipefail

OUT="$1"
SHA_FILE="$2"
PATCH_FILE="$3"
APPLY_PATCH="$4"
BAKSMALI_JAR="$5"
SMALI_JAR="$6"
D8_BIN="$7"
ZIPALIGN_BIN="$8"
COMPAT_JAR="$9"
PART0="${10}"
PART1="${11}"
PART2="${12}"
shift 12

WORK="$(dirname "$OUT")/_oplus_work"
rm -rf "$WORK"
mkdir -p "$WORK/smali" "$WORK/dex3"

cat "$PART0" "$PART1" "$PART2" > "$WORK/orig.apk"

expected="$(awk '{print $1}' "$SHA_FILE")"
actual="$(sha256sum "$WORK/orig.apk" | awk '{print $1}')"
if [ "$expected" != "$actual" ]; then
    echo "SHA256 mismatch for OplusCamera_orig.apk (expected=$expected actual=$actual)" >&2
    exit 1
fi

python3 - "$WORK/orig.apk" "$WORK/classes_orig.dex" <<'PY'
import sys, zipfile
with zipfile.ZipFile(sys.argv[1], "r") as z:
    with open(sys.argv[2], "wb") as f:
        f.write(z.read("classes.dex"))
PY

java -jar "$BAKSMALI_JAR" d -j 1 "$WORK/classes_orig.dex" -o "$WORK/smali"
python3 "$APPLY_PATCH" "$WORK/smali" "$PATCH_FILE"
java -jar "$SMALI_JAR" a -j 1 --api 29 "$WORK/smali" -o "$WORK/classes.dex"
"$D8_BIN" --min-api 28 --output "$WORK/dex3" "$COMPAT_JAR"

python3 - "$WORK/orig.apk" "$WORK/unsigned.apk" "$WORK/classes.dex" "$WORK/dex3/classes.dex" "$@" <<'PY'
import os, sys, zipfile

orig_apk, out_apk, dex1, dex3 = sys.argv[1:5]
luts = sys.argv[5:]

with zipfile.ZipFile(orig_apk, "r") as zin, zipfile.ZipFile(out_apk, "w") as zout:
    for info in zin.infolist():
        if info.filename in ("classes.dex", "classes3.dex"):
            continue
        if info.filename.startswith("META-INF/"):
            continue
        if info.filename.startswith("assets/videofilter_lut/"):
            continue
        zout.writestr(info, zin.read(info.filename))
    with open(dex1, "rb") as f:
        zout.writestr("classes.dex", f.read(), zipfile.ZIP_DEFLATED)
    with open(dex3, "rb") as f:
        zout.writestr("classes3.dex", f.read(), zipfile.ZIP_DEFLATED)
    for p in luts:
        with open(p, "rb") as f:
            zout.writestr("assets/videofilter_lut/" + os.path.basename(p), f.read(), zipfile.ZIP_STORED)
PY

"$ZIPALIGN_BIN" -f 4 "$WORK/unsigned.apk" "$OUT"
rm -rf "$WORK"
