#!/bin/bash
# Release APK build (manual: aapt2 + kotlinc + d8 + zipalign + apksigner).
# Signs with the release keystore (NOT debug). Password is read from
# ~/workspace/android-build/.release-pw (never printed, never committed).
set -e
export JAVA_HOME=/home/hatch/jdk17/jdk-17.0.21.1+2
export ANDROID_HOME=/home/hatch/Android/Sdk
export PATH=$JAVA_HOME/bin:/home/hatch/kotlin-compiler/kotlinc/bin:$ANDROID_HOME/build-tools/34.0.0:$ANDROID_HOME/platform-tools:$PATH

APP=/home/hatch/workspace/android-build/ManualApp/app/src/main
BUILD=/home/hatch/workspace/android-build/manual-out
OUT=/home/hatch/workspace/your_files/parent-control-app/parent-control-release-v1.3.apk
PW=$(cat /home/hatch/workspace/android-build/.release-pw)
rm -rf "$BUILD"
mkdir -p "$BUILD/classes" "$BUILD/dex"

echo "== 1. aapt2 compile resources =="
aapt2 compile --dir "$APP/res" -o "$BUILD/compiled.zip"

echo "== 2. aapt2 link =="
aapt2 link -o "$BUILD/app-unsigned.apk" --manifest "$APP/AndroidManifest.xml" \
  -I "$ANDROID_HOME/platforms/android-34/android.jar" "$BUILD/compiled.zip" \
  --auto-add-overlay

echo "== 3. kotlinc =="
kotlinc -cp "$ANDROID_HOME/platforms/android-34/android.jar" \
  -d "$BUILD/classes" "$APP/java/com/hood/parentcontrol/"*.kt 2>&1 | tail -20

echo "== 4. d8 dex =="
(cd "$BUILD/classes" && jar --create --file "$BUILD/app-classes.jar" com/)
d8 --lib "$ANDROID_HOME/platforms/android-34/android.jar" --min-api 26 \
  --output "$BUILD/dex" "$BUILD/app-classes.jar" /home/hatch/kotlin-compiler/kotlinc/lib/kotlin-stdlib.jar
ls -lh "$BUILD/dex/"

echo "== 5. add dex to apk =="
python3 - "$BUILD/app-unsigned.apk" "$BUILD/dex" <<'PY'
import sys, zipfile, glob, os
apk, dexdir = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    for f in sorted(glob.glob(os.path.join(dexdir, '*.dex'))):
        z.write(f, os.path.basename(f), compress_type=zipfile.ZIP_STORED)
print("dex added")
PY

echo "== 6. zipalign =="
zipalign -f 4 "$BUILD/app-unsigned.apk" "$BUILD/app-aligned.apk"

echo "== 7. apksigner (RELEASE key, v1+v2+v3) =="
apksigner sign --ks /home/hatch/workspace/android-build/release.keystore \
  --ks-pass "pass:$PW" --key-pass "pass:$PW" \
  --ks-key-alias parentcontrol \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out "$BUILD/app-release.apk" "$BUILD/app-aligned.apk"

echo "== 8. verify =="
apksigner verify --verbose "$BUILD/app-release.apk"
aapt2 dump badging "$BUILD/app-release.apk" | head -12
mkdir -p "$(dirname "$OUT")"
cp "$BUILD/app-release.apk" "$OUT"
ls -lh "$OUT"
file "$OUT"
echo "RELEASE BUILD DONE: $OUT"
