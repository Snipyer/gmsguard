#!/bin/bash
# Builds and signs gmsguard.apk without Gradle.
#
# Optional environment:
#   VERSION_NAME       defaults to `git describe` (tag without the leading "v", e.g. 1.2.0 or 1.2.0-3-gabc1234)
#   VERSION_CODE       defaults to the git commit count + 1, so every commit gets a higher code
#   KEYSTORE_FILE      defaults to debug.keystore (created on first run if missing)
#   KEYSTORE_PASSWORD  defaults to "android"
#   KEY_ALIAS          defaults to "gmsguard"
#   KEY_PASSWORD       defaults to KEYSTORE_PASSWORD
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/home/ssd-two/Android/Sdk}
BT=$SDK/build-tools/36.0.0
JAR=$SDK/platforms/android-36/android.jar

VERSION_CODE=${VERSION_CODE:-$(( $(git rev-list --count HEAD 2>/dev/null || echo 0) + 1 ))}
VERSION_NAME=${VERSION_NAME:-$(git describe --tags --always --dirty 2>/dev/null | sed 's/^v//' || echo "0.0.0")}
KEYSTORE_FILE=${KEYSTORE_FILE:-debug.keystore}
KEYSTORE_PASSWORD=${KEYSTORE_PASSWORD:-android}
KEY_ALIAS=${KEY_ALIAS:-gmsguard}
KEY_PASSWORD=${KEY_PASSWORD:-$KEYSTORE_PASSWORD}

rm -rf build && mkdir -p build/classes build/dex
javac --release 11 -classpath "$JAR" -d build/classes src/local/gmsguard/*.java
"$BT/d8" --min-api 24 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk --manifest AndroidManifest.xml -I "$JAR" -R build/res.zip --auto-add-overlay \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  --min-sdk-version 24 --target-sdk-version 22
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk

if [ ! -f "$KEYSTORE_FILE" ]; then
  keytool -genkeypair -keystore "$KEYSTORE_FILE" -storepass "$KEYSTORE_PASSWORD" -keypass "$KEY_PASSWORD" \
    -alias "$KEY_ALIAS" -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=GMS Guard" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KEYSTORE_FILE" --ks-key-alias "$KEY_ALIAS" \
  --ks-pass "pass:$KEYSTORE_PASSWORD" --key-pass "pass:$KEY_PASSWORD" --out gmsguard.apk build/aligned.apk
echo "built $(pwd)/gmsguard.apk (version $VERSION_NAME, code $VERSION_CODE)"
