#!/bin/bash
# Build OneHandBrowser APK without Gradle.
# Requires tools/jdk and tools/sdk (see README). Signing key: build/debug.keystore
# IMPORTANT: keep using the same keystore so updates install over the old version.
set -e
cd "$(dirname "$0")"
export JAVA_HOME=$PWD/tools/jdk
export PATH=$JAVA_HOME/bin:$PWD/tools/sdk/build-tools/34.0.0:$PATH
export LC_ALL=C.UTF-8 LANG=C.UTF-8
VERSION=$(grep -o 'versionName="[^"]*"' AndroidManifest.xml | head -1 | cut -d'"' -f2)
rm -rf build/classes build/dex build/compiled build/unsigned.apk build/aligned.apk
mkdir -p build/classes build/dex build/compiled
aapt2 compile --dir res -o build/compiled/res.zip
aapt2 link -o build/unsigned.apk -I tools/sdk/platforms/android-34/android.jar \
  --manifest AndroidManifest.xml build/compiled/res.zip
javac -encoding UTF-8 -source 8 -target 8 \
  -classpath tools/sdk/platforms/android-34/android.jar \
  -d build/classes $(find src -name '*.java')
d8 --min-api 26 --lib tools/sdk/platforms/android-34/android.jar \
  --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../unsigned.apk classes.dex)
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
if [ ! -f build/debug.keystore ]; then
  keytool -genkeypair -keystore build/debug.keystore -storepass android \
    -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
    -validity 10000 -dname 'CN=Android Debug,O=Android,C=US' >/dev/null 2>&1
fi
OUT="OneHandBrowser_v${VERSION}.apk"
apksigner sign --ks build/debug.keystore --ks-pass pass:android \
  --key-pass pass:android --out "$OUT" build/aligned.apk
rm -f "$OUT.idsig"
apksigner verify "$OUT" && echo "SIGNATURE_OK $OUT"
aapt2 dump badging "$OUT" | head -4
ls -lh "$OUT"
sha256sum "$OUT"
