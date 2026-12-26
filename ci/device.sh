#!/usr/bin/env bash
set -euo pipefail
SDK="$ANDROID_HOME"
export PATH="$SDK/emulator:$SDK/platform-tools:$SDK/cmdline-tools/latest/bin:$PATH"
if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then
  sudo chown "$(id -u):$(id -g)" /dev/kvm
fi
IMG='system-images;android-34;google_apis;x86_64'
sdkmanager --install emulator platform-tools "$IMG" > "$RUNNER_TEMP/sdk.log" || { tail -15 "$RUNNER_TEMP/sdk.log"; exit 1; }
export ANDROID_AVD_HOME="$RUNNER_TEMP/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd --force -n cine -k "$IMG" -d pixel_5 -p "$ANDROID_AVD_HOME/cine.avd"
test -s "$ANDROID_AVD_HOME/cine.avd/config.ini"
if [[ ! -s "$ANDROID_AVD_HOME/cine.ini" ]]; then
    printf 'avd.ini.encoding=UTF-8\npath=%s/cine.avd\ntarget=android-34\n' "$ANDROID_AVD_HOME" > "$ANDROID_AVD_HOME/cine.ini"
fi
emulator -list-avds
adb start-server
emulator -avd cine -no-window -no-boot-anim -no-snapshot -no-audio -gpu swiftshader -memory 2304 -cores 2 -camera-back none -camera-front none > "$RUNNER_TEMP/avd.log" 2>&1 &
pid=$!
trap 'adb emu kill || true' EXIT
for round in $(seq 1 120); do
    if ! kill -0 "$pid" 2>/dev/null; then tail -40 "$RUNNER_TEMP/avd.log"; exit 1; fi
    if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" == "1" ]]; then break; fi
    sleep 2
done
if [[ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" != "1" ]]; then tail -45 "$RUNNER_TEMP/avd.log"; exit 1; fi
adb shell input keyevent 82
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 0
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | sed -n 's/^instrumentation:\([^ ]*SmokeRunner\).*/\1/p' | tr -d '\r' | head -1)
test -n "$runner"
timeout 150 adb shell am instrument -w -r "$runner" | tee "$RUNNER_TEMP/smoke.log"
if ! grep -q CINELIVRE_SMOKE_OK "$RUNNER_TEMP/smoke.log"; then
    adb logcat -d -s AndroidRuntime:E chromium:E ActivityManager:E | tail -65
    exit 1
fi
