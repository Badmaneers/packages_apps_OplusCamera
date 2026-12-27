#!/usr/bin/env bash
set -euo pipefail

OUT="$1"
SHA_FILE="$2"
PATCH4="$3"
PATCH5="$4"
APPLY_PATCH="$5"
AXML_ADD_PERM="$6"
BAKSMALI_JAR="$7"
SMALI_JAR="$8"
D8_BIN="$9"
ZIPALIGN_BIN="${10}"
COMPAT_JAR="${11}"
PART0="${12}"
PART1="${13}"
PART2="${14}"

WORK="$(dirname "$OUT")/_gallery_work"
rm -rf "$WORK"
mkdir -p "$WORK/smali4" "$WORK/smali5" "$WORK/smali6" "$WORK/dex10"

cat "$PART0" "$PART1" "$PART2" > "$WORK/orig.apk"

expected="$(awk '{print $1}' "$SHA_FILE")"
actual="$(sha256sum "$WORK/orig.apk" | awk '{print $1}')"
if [ "$expected" != "$actual" ]; then
    echo "SHA256 mismatch for OppoGallery2_orig.apk (expected=$expected actual=$actual)" >&2
    exit 1
fi

python3 - "$WORK/orig.apk" "$WORK/classes4_orig.dex" "$WORK/classes5_orig.dex" "$WORK/classes6_orig.dex" "$WORK/AndroidManifest_orig.xml" <<'PY'
import sys, zipfile
with zipfile.ZipFile(sys.argv[1], "r") as z:
    with open(sys.argv[2], "wb") as f:
        f.write(z.read("classes4.dex"))
    with open(sys.argv[3], "wb") as f:
        f.write(z.read("classes5.dex"))
    with open(sys.argv[4], "wb") as f:
        f.write(z.read("classes6.dex"))
    with open(sys.argv[5], "wb") as f:
        f.write(z.read("AndroidManifest.xml"))
PY

python3 "$AXML_ADD_PERM" "$WORK/AndroidManifest_orig.xml" "$WORK/AndroidManifest.xml" android.permission.WRITE_MEDIA_STORAGE

java -jar "$BAKSMALI_JAR" d -j 1 "$WORK/classes4_orig.dex" -o "$WORK/smali4"
python3 "$APPLY_PATCH" "$WORK/smali4" "$PATCH4"
java -jar "$SMALI_JAR" a -j 1 --api 31 "$WORK/smali4" -o "$WORK/classes4.dex"

java -jar "$BAKSMALI_JAR" d -j 1 "$WORK/classes5_orig.dex" -o "$WORK/smali5"
python3 "$APPLY_PATCH" "$WORK/smali5" "$PATCH5"
java -jar "$SMALI_JAR" a -j 1 --api 31 "$WORK/smali5" -o "$WORK/classes5.dex"

java -jar "$BAKSMALI_JAR" d -j 1 "$WORK/classes6_orig.dex" -o "$WORK/smali6"
rm -f "$WORK/smali6/com/oplus/resolver/OplusGalleryLoadIconHelper.smali"
java -jar "$SMALI_JAR" a -j 1 --api 31 "$WORK/smali6" -o "$WORK/classes6.dex"

"$D8_BIN" --min-api 31 --output "$WORK/dex10" "$COMPAT_JAR"

python3 - "$WORK/orig.apk" "$WORK/unsigned.apk" "$WORK/classes4.dex" "$WORK/classes5.dex" "$WORK/classes6.dex" "$WORK/dex10/classes.dex" "$WORK/AndroidManifest.xml" <<'PY'
import sys, zipfile

orig_apk, out_apk, dex4, dex5, dex6, dex10, manifest = sys.argv[1:8]

with zipfile.ZipFile(orig_apk, "r") as zin, zipfile.ZipFile(out_apk, "w") as zout:
    for info in zin.infolist():
        if info.filename in ("classes4.dex", "classes5.dex", "classes6.dex", "classes10.dex", "AndroidManifest.xml"):
            continue
        if info.filename.startswith("META-INF/"):
            continue
        zout.writestr(info, zin.read(info.filename))
    with open(manifest, "rb") as f:
        zout.writestr("AndroidManifest.xml", f.read(), zipfile.ZIP_DEFLATED)
    with open(dex4, "rb") as f:
        zout.writestr("classes4.dex", f.read(), zipfile.ZIP_DEFLATED)
    with open(dex5, "rb") as f:
        zout.writestr("classes5.dex", f.read(), zipfile.ZIP_DEFLATED)
    with open(dex6, "rb") as f:
        zout.writestr("classes6.dex", f.read(), zipfile.ZIP_DEFLATED)
    with open(dex10, "rb") as f:
        zout.writestr("classes10.dex", f.read(), zipfile.ZIP_DEFLATED)
PY

"$ZIPALIGN_BIN" -f 4 "$WORK/unsigned.apk" "$OUT"
rm -rf "$WORK"
