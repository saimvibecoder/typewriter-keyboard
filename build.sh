#!/bin/bash
# Builds Typewriter-Keyboard.apk. Debian/Ubuntu: apt install aapt zipalign apksigner dalvik-exchange libandroid-23-java android-framework-res default-jdk
set -e; cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
RES=/usr/share/android-framework-res/framework-res.apk   # newer manifest attributes
rm -rf out; mkdir -p out/gen out/cls signing
[ -f signing/typewriter-keyboard.jks ] || { PW=$(head -c 18 /dev/urandom | base64 | tr -dc A-Za-z0-9); echo "$PW" > signing/password.txt
  keytool -genkeypair -keystore signing/typewriter-keyboard.jks -storepass "$PW" -keypass "$PW" -alias typewriter -keyalg RSA -keysize 2048 -validity 12000 -dname "CN=Typewriter Keyboard" 2>/dev/null; }
aapt package -f -m -J out/gen -M AndroidManifest.xml -S res -A assets -I $RES -0 arsc -0 wav -0 ttf -F out/a.apk
javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath $JAR -d out/cls $(find src out/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=24 --output=out/classes.dex out/cls
(cd out && aapt add a.apk classes.dex >/dev/null)
zipalign -f 4 out/a.apk out/b.apk
apksigner sign --v1-signing-enabled false --v2-signing-enabled true --v3-signing-enabled true --ks signing/typewriter-keyboard.jks --ks-pass file:signing/password.txt --out out/Typewriter-Keyboard.apk out/b.apk
apksigner verify --verbose --min-sdk-version 24 out/Typewriter-Keyboard.apk | head -5
ls -la out/Typewriter-Keyboard.apk
