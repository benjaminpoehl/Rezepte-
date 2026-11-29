#!/bin/bash
# Baut rezepte.apk ohne Gradle. Benötigt ANDROID_HOME mit platforms;android-35 und build-tools;35.0.0
set -e
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-/home/user/android-sdk}; BT=$SDK/build-tools/35.0.0; JAR=$SDK/platforms/android-35/android.jar
python3 manifest.py
rm -rf build && mkdir -p build/gen build/classes build/dex
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/unaligned.apk -I $JAR --manifest AndroidManifest.xml -A assets --java build/gen \
  --min-sdk-version 29 --target-sdk-version 34 --version-code 4 --version-name 4.0 build/res.zip
javac -source 11 -target 11 -nowarn -classpath $JAR -d build/classes $(find src build/gen -name '*.java')
$BT/d8 --lib $JAR --min-api 29 --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q -j ../unaligned.apk classes.dex)
$BT/zipalign -f 4 build/unaligned.apk build/aligned.apk
[ -f rezepte.keystore ] || keytool -genkeypair -keystore rezepte.keystore -storepass rezepte -keypass rezepte -alias rezepte \
  -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=Rezepte" >/dev/null 2>&1
$BT/apksigner sign --ks rezepte.keystore --ks-pass pass:rezepte --out rezepte.apk build/aligned.apk
$BT/apksigner verify --verbose rezepte.apk | head -4
$BT/aapt2 dump badging rezepte.apk | head -4
ls -la rezepte.apk
