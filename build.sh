#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/home/ssd-two/Android/Sdk}
BT=$SDK/build-tools/36.0.0
JAR=$SDK/platforms/android-36/android.jar
rm -rf build && mkdir -p build/classes build/dex
# Version code must rise with every build, or launchers keep showing a cached icon/label.
VERSION_CODE=$(( $(git rev-list --count HEAD 2>/dev/null || echo 0) + 1 ))
VERSION_NAME="1.$VERSION_CODE"
javac --release 11 -classpath "$JAR" -d build/classes src/local/gmsguard/*.java
"$BT/d8" --min-api 24 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk --manifest AndroidManifest.xml -I "$JAR" -R build/res.zip --auto-add-overlay \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  --min-sdk-version 24 --target-sdk-version 22
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias gmsguard -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=GMS Guard" >/dev/null 2>&1
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out gmsguard.apk build/aligned.apk
echo "built $(pwd)/gmsguard.apk (version $VERSION_NAME, code $VERSION_CODE)"
