#!/usr/bin/env bash
# Runs the on-device smoke tests and collects screenshots and logs in ./walkthrough.
# Needs a running emulator or device. Run from the Breathe/ folder.
set -u
mkdir -p walkthrough
adb logcat -G 16M
adb logcat -c
bash ./gradlew connectedDebugAndroidTest --no-configuration-cache
status=$?
adb logcat -d > walkthrough/logcat.txt
adb logcat -b crash -d > walkthrough/crash.txt
adb pull /sdcard/breathe-shots walkthrough/ || true
cp -r app/build/outputs/androidTest-results walkthrough/results || true
exit $status
