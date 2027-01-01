#!/usr/bin/env bash
set -euo pipefail
SDK="$ANDROID_HOME"
export PATH="$SDK/emulator:$SDK/platform-tools:$SDK/cmdline-tools/latest/bin:$PATH"
if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then
  sudo chown "$(id -u):$(id -g)" /dev/kvm
fi
IMG='system-images;android-34;google_apis;x86_64'
PROFILE=pixel_5
if [[ "${TV_SYSTEM:-}" == 'true' ]]; then
  sdkmanager --list > "$RUNNER_TEMP/images"
  grep -E 'system-images;android-[0-9]+;(android-tv|google-tv);x86' "$RUNNER_TEMP/images" | tail -22
  IMG=$(grep -Eo 'system-images;android-(28|29|30|31|32|33|34);(android-tv|google-tv);x86(_64)?' "$RUNNER_TEMP/images" | sort -V | tail -1)
  PROFILE=tv_1080p
  avdmanager list device | grep -i tv || true
  echo "TV system $IMG"
fi
sdkmanager --install emulator platform-tools "$IMG" > "$RUNNER_TEMP/sdk.log" || { tail -15 "$RUNNER_TEMP/sdk.log"; exit 1; }
export ANDROID_AVD_HOME="$RUNNER_TEMP/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd --force -n cine -k "$IMG" -d "$PROFILE" -p "$ANDROID_AVD_HOME/cine.avd"
test -s "$ANDROID_AVD_HOME/cine.avd/config.ini"
if [[ ! -s "$ANDROID_AVD_HOME/cine.ini" ]]; then
    printf 'avd.ini.encoding=UTF-8\npath=%s/cine.avd\ntarget=%s\n' "$ANDROID_AVD_HOME" "$(cut -d\; -f2 <<< "$IMG")" > "$ANDROID_AVD_HOME/cine.ini"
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
adb shell svc wifi disable || true
adb shell cmd connectivity airplane-mode enable || true
adb install -r app-debug.apk
if [[ "${TV_SYSTEM:-}" == 'true' ]]; then
  adb shell getprop ro.build.version.release
  adb shell pm list features | grep -Ei 'leanback|television'
  pkg=br.com.cinelivre.universal20
  trap 'adb logcat -d -s AndroidRuntime:E CineLivre:E | tail -70; adb emu kill || true' EXIT
  adb shell input keyevent KEYCODE_WAKEUP
  adb shell wm dismiss-keyguard || true
  adb shell logcat -c
  start_check(){
    adb shell am force-stop "$pkg"
    adb shell am start -W -a android.intent.action.MAIN -c android.intent.category."$1" -p "$pkg" | tee "$RUNNER_TEMP/start"
    grep -q 'Status: ok' "$RUNNER_TEMP/start"
    sleep 6
    adb shell dumpsys activity activities > "$RUNNER_TEMP/activities"
    grep -E '(ResumedActivity|topResumedActivity|mResumedActivity).*cinelivre' "$RUNNER_TEMP/activities"
    adb shell rm -f /sdcard/cine.xml
    for i in 1 2 3; do
      adb shell uiautomator dump /sdcard/cine.xml || true
      if adb shell test -s /sdcard/cine.xml; then break; fi
      sleep 2
    done
    adb exec-out cat /sdcard/cine.xml > "$RUNNER_TEMP/ui.xml"
    grep -oE 'text="(CineLivre|Filmes|Séries|Animes|Salvos|TV-01[^"]*)"' "$RUNNER_TEMP/ui.xml"
    grep -q 'text="Filmes"' "$RUNNER_TEMP/ui.xml"
    grep -q 'text="Animes"' "$RUNNER_TEMP/ui.xml"
    grep -q "CineLivre TV" "$RUNNER_TEMP/ui.xml"
    echo "LAUNCH_OK $1"
  }
  start_check LEANBACK_LAUNCHER
  adb install -r -t app-universal-debug-androidTest.apk
  runner=$(adb shell pm list instrumentation | sed -n 's/^instrumentation:\([^ ]*SmokeRunner\).*/\1/p' | tr -d '\r' | head -1)
  adb shell am force-stop "$pkg"
  adb shell logcat -c
  timeout 150 adb shell am instrument -w -r "$runner" | tee "$RUNNER_TEMP/tv.log"
  if grep -q 'Process crashed' "$RUNNER_TEMP/tv.log"; then
    adb shell dumpsys activity exit-info "$pkg" | head -60
    adb logcat -d -b all | grep -Ei 'cinelivre|killing|fatal signal|lowmemory|lmkd|AndroidRuntime|am_crash|am_anr' | tail -60
  fi
  if ! grep -q CINELIVRE_SMOKE_OK "$RUNNER_TEMP/tv.log"; then adb logcat -d -b crash | tail -65; adb logcat -d -s ActivityManager:E chromium:E CineLivre:E | tail -25; fi
  adb shell svc wifi disable || true
  adb shell svc data disable || true
  adb shell cmd connectivity airplane-mode enable || true
  provider=$(adb shell dumpsys webviewupdate | sed -n 's/.*Current WebView package.*(\([^,]*\),.*/\1/p'|head -1|tr -d '\r')
  case "$provider" in
    com.android.webview|com.google.android.webview|com.android.chrome) adb shell pm disable-user --user 0 "$provider" || true ;;
  esac
  adb shell dumpsys webviewupdate | head -12
  start_check LAUNCHER
  start_check LEANBACK_LAUNCHER
  grep -q CINELIVRE_SMOKE_OK "$RUNNER_TEMP/tv.log"
  exit 0
fi
adb install -r -t app/build/outputs/apk/androidTest/$DEVICE/debug/app-$DEVICE-debug-androidTest.apk
runner=$(adb shell pm list instrumentation | sed -n 's/^instrumentation:\([^ ]*SmokeRunner\).*/\1/p' | tr -d '\r' | head -1)
test -n "$runner"
timeout 150 adb shell am instrument -w -r "$runner" | tee "$RUNNER_TEMP/smoke.log"
if ! grep -q CINELIVRE_SMOKE_OK "$RUNNER_TEMP/smoke.log"; then
    adb logcat -d -s AndroidRuntime:E chromium:E ActivityManager:E | tail -65
    exit 1
fi
