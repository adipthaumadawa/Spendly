#!/usr/bin/env bash
set -euo pipefail

sdk=${ANDROID_HOME:?Android SDK is required}
temp=${RUNNER_TEMP:?Runner temporary directory is required}
adb="$sdk/platform-tools/adb"
emulator="$sdk/emulator/emulator"
avdmanager="$sdk/cmdline-tools/latest/bin/avdmanager"
if [[ ! -x "$avdmanager" ]]; then
  avdmanager=$(command -v avdmanager)
fi
export ANDROID_SERIAL=emulator-5554

# The standard Ubuntu x64 runner supplies KVM. Require acceleration so a host
# issue fails promptly instead of silently falling back to a very slow boot.
if [[ -e /dev/kvm && ! -w /dev/kvm ]]; then
  printf 'KERNEL=="kvm", GROUP="kvm", MODE="0660", OPTIONS+="static_node=kvm"\n' |
    sudo tee /etc/udev/rules.d/99-spendly-kvm.rules >/dev/null
  sudo udevadm control --reload-rules
  sudo udevadm trigger --name-match=kvm
  sudo udevadm settle
  if [[ ! -w /dev/kvm ]]; then
    sudo chgrp "$(id -gn)" /dev/kvm
    sudo chmod g+rw /dev/kvm
  fi
fi
"$emulator" -accel-check
test -w /dev/kvm

echo no | "$avdmanager" create avd --name spendly-ci \
  --package 'system-images;android-36;google_apis;x86_64' --device pixel_5
"$emulator" -avd spendly-ci -port 5554 -no-window -no-audio -no-boot-anim \
  -gpu swiftshader_indirect -accel on -cores 2 -memory 2048 -no-snapshot \
  >"$temp/spendly-emulator.log" 2>&1 &
emulator_pid=$!
cleanup() {
  timeout 10s "$adb" emu kill >/dev/null 2>&1 || kill "$emulator_pid" 2>/dev/null || true
  wait "$emulator_pid" 2>/dev/null || true
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

deadline=$((SECONDS + 240))
until [[ $(timeout 5s "$adb" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true) == 1 ]]; do
  if ! kill -0 "$emulator_pid" 2>/dev/null || (( SECONDS >= deadline )); then
    echo '::error::Android emulator did not complete boot within four minutes'
    tail -n 60 "$temp/spendly-emulator.log" >&2
    exit 1
  fi
  sleep 3
done
"$adb" shell input keyevent KEYCODE_WAKEUP
"$adb" shell wm dismiss-keyguard
"$adb" shell settings put global window_animation_scale 0
"$adb" shell settings put global transition_animation_scale 0
"$adb" shell settings put global animator_duration_scale 0

./gradlew :app:connectedDebugAndroidTest \
  --no-daemon --no-parallel --max-workers=2 --console=plain
