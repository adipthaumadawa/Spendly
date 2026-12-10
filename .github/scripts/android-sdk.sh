#!/usr/bin/env bash
set -euo pipefail

sdk=${ANDROID_HOME:?Android SDK is required}
packages=()
[[ -f "$sdk/platforms/android-37.0/android.jar" ]] || packages+=("platforms;android-37.0")
[[ -x "$sdk/build-tools/36.0.0/aapt2" ]] || packages+=("build-tools;36.0.0")

if [[ ${1:-} == connected ]]; then
  [[ -x "$sdk/emulator/emulator" ]] || packages+=("emulator")
  [[ -f "$sdk/system-images/android-36/google_apis/x86_64/system.img" ]] ||
    packages+=("system-images;android-36;google_apis;x86_64")
fi

if (( ${#packages[@]} > 0 )); then
  sdkmanager="$sdk/cmdline-tools/latest/bin/sdkmanager"
  if [[ ! -x "$sdkmanager" ]]; then
    sdkmanager=$(command -v sdkmanager)
  fi
  "$sdkmanager" --install "${packages[@]}"
fi
java -version
test -f "$sdk/platforms/android-37.0/android.jar"
