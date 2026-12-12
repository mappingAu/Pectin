#!/usr/bin/env bash
# Install the current debug APK on the running device, launch it, and capture a
# screenshot into artifacts/. Useful for the "install and look at it" gate.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
ADB_BIN="$ANDROID_HOME/platform-tools/adb"

adb() {
  if [[ -n "${ANDROID_SERIAL:-}" ]]; then
    "$ADB_BIN" -s "$ANDROID_SERIAL" "$@"
  else
    "$ADB_BIN" "$@"
  fi
}

APK="${1:-app/build/outputs/apk/debug/app-debug.apk}"
[[ -f "$APK" ]] || { echo "APK not found: $APK" >&2; exit 1; }

adb wait-for-device
adb install -r "$APK"
adb shell am force-stop dev.pectin.browser
adb shell am start -W -n dev.pectin.browser/.MainActivity

sleep 2
mkdir -p artifacts
adb exec-out screencap -p > "artifacts/home-$(date +%Y%m%d-%H%M%S).png"
echo "screenshot written under artifacts/"
