#!/usr/bin/env bash
# Runs the on-device checks and collects screenshots and logs in ./walkthrough.
# Needs a running emulator or device. Run from the Breathe/ folder.
set -u
mkdir -p walkthrough
adb logcat -G 16M
adb logcat -c
bash ./gradlew connectedDebugAndroidTest --no-configuration-cache \
  -Pandroid.testInstrumentationRunnerArguments.class=com.breatheonline.breathe.WalkthroughTest
status=$?
adb logcat -d > walkthrough/logcat.txt
adb logcat -b crash -d > walkthrough/crash.txt
adb pull /sdcard/breathe-shots walkthrough/ || true
cp -r app/build/outputs/androidTest-results walkthrough/results || true

# Minified release build, signed with a throwaway key for this test only
smoke=1
if bash ./gradlew assembleRelease --no-configuration-cache; then
  tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
  keytool -genkeypair -keystore /tmp/smoke.keystore -storepass android -keypass android -alias smoke \
    -keyalg RSA -keysize 2048 -validity 2 -dname CN=smoke
  "$tools/apksigner" sign --ks /tmp/smoke.keystore --ks-pass pass:android \
    --out walkthrough/release-smoke.apk app/build/outputs/apk/release/app-release-unsigned.apk \
    && python3 app/src/androidTest/release_smoke.py walkthrough/release-smoke.apk walkthrough
  smoke=$?
fi
adb logcat -b crash -d > walkthrough/release-crash.txt
rm -f walkthrough/release-smoke.apk

[ "$status" -eq 0 ] && [ "$smoke" -eq 0 ]
