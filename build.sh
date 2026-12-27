#!/bin/bash
set -euxo pipefail
BT=$ANDROID_HOME/build-tools/$(ls $ANDROID_HOME/build-tools | sort -V | tail -1)
[ -f $ANDROID_HOME/platforms/android-30/android.jar ] || { yes | $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager "platforms;android-30" >/dev/null || true; }
AJ=$ANDROID_HOME/platforms/android-30/android.jar
rm -rf out && mkdir -p out/stubs out/classes
javac --release 8 -encoding utf8 -cp $AJ -d out/stubs stubs/android/view/*.java
javac --release 8 -encoding utf8 -cp $AJ:out/stubs -d out/classes src/io/github/dombisa/clock/*.java
$BT/d8 --min-api 29 --lib $AJ --classpath out/stubs --output out $(find out/classes -name '*.class')
$BT/aapt2 link -o out/base.apk -I $AJ --manifest AndroidManifest.xml --min-sdk-version 29 --target-sdk-version 30
(cd out && zip -j base.apk classes.dex)
$BT/zipalign -f 4 out/base.apk out/aligned.apk
# temporary key: a new one for every build (permanent key will go to Secrets)
keytool -genkeypair -keystore out/k.jks -storepass android -keypass android -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=dombisa
$BT/apksigner sign --ks out/k.jks --ks-pass pass:android --out out/adaptive-clock.apk out/aligned.apk
$BT/apksigner verify out/adaptive-clock.apk
