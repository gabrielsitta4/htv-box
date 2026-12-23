#!/bin/sh
set -e
cd "$(dirname "$0")/.."
SDK=${ANDROID_SDK:-$HOME/Android/Sdk}
BT=$SDK/build-tools/android-13
JAR=$SDK/platforms/android-13/android.jar
KEY=$HOME/.config/htv-launcher
VERSION=$(sed -n 's/.*android:versionCode="\([0-9]*\)".*/\1/p' AndroidManifest.xml)
rm -rf build dist
mkdir -p build/gen build/classes dist
"$BT/aapt2" compile --dir res -o build/res.zip
LOCAL=""
if [ -d "${LOCAL_RES:=local-res}" ]; then
	"$BT/aapt2" compile --dir "$LOCAL_RES" -o build/local-res.zip
	LOCAL="-R build/local-res.zip"
fi
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml -o build/unsigned.apk --java build/gen $LOCAL build/res.zip
javac -nowarn -source 8 -target 8 -classpath "$JAR" -d build/classes $(find src build/gen -name '*.java')
"$BT/d8" --min-api 21 --lib "$JAR" --output build $(find build/classes -name '*.class')
(cd build && zip -q unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --ks "$KEY/key.jks" --ks-pass "file:$KEY/storepass" --ks-key-alias k --v4-signing-enabled false --out "dist/BrasilTVHome-v$VERSION.apk" build/aligned.apk
ls dist
