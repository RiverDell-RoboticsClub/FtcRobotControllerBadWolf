#!/bin/sh
# Copies the robot's logs to robot-logs/ on this computer. Connect to the Control Hub first
# (USB cable, or its Wi-Fi and then: adb connect 192.168.43.1:5555).
cd "$(dirname "$0")/.." || exit 1
ADB=$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")
mkdir -p robot-logs
"$ADB" pull /sdcard/FIRST/badwolf-logs/. robot-logs/ || exit 1
# The robot app's own log of each run. It has the full error when an OpMode crashes.
"$ADB" pull /sdcard/FIRST/matchlogs robot-logs/
ls -t robot-logs/*.csv | head -5
