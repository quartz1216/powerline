#!/usr/bin/env bash
# Runs the instrumented tests on a connected emulator or device.
#
# Powerline only reacts to Alt+Space from a physical keyboard, so OverlayE2ETest writes the
# keys straight to a keyboard's node under /dev/input. On an emulator or rooted device the
# script makes the nodes writable as root. On a production device the test registers a virtual
# USB keyboard with the hid tool instead. Without either, the E2E tests are skipped.
#
# The APKs are installed over the existing app (its data stays) and tests run with
# `am instrument`. AGP 9's connectedAndroidTest is not used: it reports a failed run as a
# successful build and uninstalls the app afterwards.
#
#   scripts/device-tests.sh                                   # all tests
#   scripts/device-tests.sh -e class dev.quxomiya.powerline.overlay.OverlayE2ETest#escCloses
set -e
cd "$(dirname "$0")/.."

PKG=dev.quxomiya.powerline
RUNNER="$PKG.test/androidx.test.runner.AndroidJUnitRunner"

./gradlew -q :app:assembleDebug :app:assembleDebugAndroidTest

adb wait-for-device
if adb root 2>/dev/null | grep -qv "cannot run as root"; then
    adb wait-for-device
    # Git Bash on Windows rewrites /dev/... paths unless told not to
    MSYS_NO_PATHCONV=1 adb shell "chmod 666 /dev/input/event*"
fi

# Installed with pm on the device: Xiaomi asks for a confirmation on the screen for each
# `adb install` ("Install via USB"). With pm it asks only for a first install, so both APKs stay
# installed after the run and later runs update them without asking.
install() {
    MSYS_NO_PATHCONV=1 adb push "$1" /data/local/tmp/powerline-install.apk >/dev/null
    MSYS_NO_PATHCONV=1 adb shell pm install -r -t -g /data/local/tmp/powerline-install.apk
    MSYS_NO_PATHCONV=1 adb shell rm /data/local/tmp/powerline-install.apk
}
install app/build/outputs/apk/debug/app-debug.apk >/dev/null
install app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk >/dev/null

output=$(adb shell am instrument -w "$@" "$RUNNER" | tr -d '\r')

# Put the device back the way Powerline needs it: am instrument ends the app process, which leaves
# the accessibility service marked crashed and unbound, and on HyperOS updating the app drops its
# battery exemption
adb shell settings delete secure enabled_accessibility_services >/dev/null
adb shell settings put secure enabled_accessibility_services "$PKG/$PKG.services.PowerlineAccessibilityService"
adb shell settings put secure accessibility_enabled 1
adb shell dumpsys deviceidle whitelist "+$PKG" >/dev/null
echo "$output"
# JUnit's summary is "OK (N tests)" on success; anything else (failures, a crash) fails the run
echo "$output" | grep -q "^OK (" || exit 1
