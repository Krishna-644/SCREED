#!/usr/bin/env bash
# Builds dist/screed.apk with the plain Android SDK tools. No Gradle, no libraries.
# Needs ANDROID_HOME with a platform 34+ and build-tools 34+, and JDK 11+.
set -euo pipefail
cd "$(dirname "$0")"
ls "$ANDROID_HOME/platforms" "$ANDROID_HOME/build-tools"
PLAT=$(find "$ANDROID_HOME"/platforms/android-3[4-9]* -maxdepth 1 -name android.jar | sort -V | head -1)
BT=$(dirname "$(find "$ANDROID_HOME"/build-tools/3[4-9]* -maxdepth 1 -name aapt2 | grep -v rc | sort -V | tail -1)")
echo "using $PLAT and $BT"
CODE=${VERSION_CODE:-1}
rm -rf build && mkdir -p build/{gen,obj,dex} dist
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$PLAT" --manifest AndroidManifest.xml --java build/gen --auto-add-overlay \
  --min-sdk-version 26 --target-sdk-version 34 --version-code "$CODE" --version-name "0.$CODE" build/res.zip
javac -nowarn -source 8 -target 8 -encoding UTF-8 -Xlint:-options -bootclasspath "$PLAT:$BT/core-lambda-stubs.jar" -d build/obj $(find src build/gen -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$PLAT" --output build/dex $(find build/obj -name '*.class')
cp build/base.apk build/u.apk && (cd build/dex && zip -q ../u.apk classes.dex)
"$BT/zipalign" -f -p 4 build/u.apk build/a.apk
KEY=${SCREED_KEY:-signing/screed.jks}; export SCREED_KEY_PASS=${SCREED_KEY_PASS:-screed-local}
# no key yet: make one. Keep it: updates only install over builds signed with the same key.
[ -f "$KEY" ] || { mkdir -p "$(dirname "$KEY")"; keytool -genkeypair -keystore "$KEY" -storepass:env SCREED_KEY_PASS -alias screed -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Screed"; }
"$BT/apksigner" sign --ks "$KEY" --ks-pass env:SCREED_KEY_PASS --out dist/screed.apk build/a.apk
rm -f dist/*.idsig
"$BT/apksigner" verify --verbose dist/screed.apk | head -4
ls -l dist
