#!/usr/bin/env python3
"""Drives the minified release build through a guest session using adb only.

The instrumented tests run against the debug build, so this is what catches code
that R8 removed or renamed by mistake. Needs a running emulator.
Usage: release_smoke.py <signed.apk> <output dir>
"""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PKG = "com.breatheonline.breathe"
apk, out = sys.argv[1], sys.argv[2]


def adb(*args, check=True):
    return subprocess.run(["adb", *args], check=check, capture_output=True).stdout


def find(label):
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml", check=False)
    raw = adb("exec-out", "cat", "/sdcard/ui.xml", check=False)
    try:
        nodes = ET.fromstring(raw).iter("node")
    except ET.ParseError:
        return None
    for node in nodes:
        if node.get("text") == label:
            x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
            return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def wait(label, timeout=60):
    end = time.time() + timeout
    while time.time() < end:
        point = find(label)
        if point:
            return point
        time.sleep(0.5)
    shot("failure")
    sys.exit(f'FAILED: "{label}" not shown')


def tap(label):
    x, y = wait(label)
    adb("shell", "input", "tap", str(x), str(y))
    print("tapped", label)


def shot(name):
    with open(f"{out}/release-{name}.png", "wb") as f:
        f.write(adb("exec-out", "screencap", "-p"))


def launch():
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-W", "-n", f"{PKG}/.MainActivity")


# UI dumps never finish while the breathing orb is animating
adb("shell", "settings", "put", "global", "animator_duration_scale", "0")
adb("uninstall", PKG, check=False)
adb("install", apk)
adb("logcat", "-c")

launch()
wait("Welcome to Breathe")
shot("0-welcome")
while not find("Skip"):
    adb("shell", "input", "swipe", "540", "1800", "540", "600", "300")
tap("Skip")
wait("Continue without an account")
shot("1-login")
tap("Music")
wait("Music Library")
wait("40 tracks")  # network call parsed by Gson in minified code
shot("2-music")

launch()
tap("Continue without an account")
tap("▶ Start Breathing")
time.sleep(6)
shot("3-session")
tap("End")
tap("Skip")
wait("Session Complete")
shot("4-complete")
tap("Done")
wait("Continue without an account")

log = adb("logcat", "-d").decode("utf-8", "replace")
with open(f"{out}/release-logcat.txt", "w", encoding="utf-8") as f:
    f.write(log)
if "FATAL EXCEPTION" in log and PKG in log.split("FATAL EXCEPTION", 1)[1][:600]:
    sys.exit("FAILED: the release build crashed")
print("Release smoke test passed")
