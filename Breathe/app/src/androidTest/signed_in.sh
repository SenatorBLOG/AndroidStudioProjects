#!/usr/bin/env bash
# Runs SignedInTest against the website's backend on this machine (port 5000).
# Needs a running emulator and the server. Run from the Breathe/ folder.
set -u
mkdir -p signed-in
adb logcat -G 16M
adb logcat -c
bash ./gradlew connectedDebugAndroidTest --no-configuration-cache \
  -PapiBaseUrl=http://10.0.2.2:5000/api/ \
  -Pandroid.testInstrumentationRunnerArguments.class=com.breatheonline.breathe.SignedInTest
status=$?
adb logcat -d > signed-in/logcat.txt
adb logcat -b crash -d > signed-in/crash.txt
adb pull /sdcard/breathe-shots signed-in/ || true
cp -r app/build/outputs/androidTest-results signed-in/results || true
exit $status
