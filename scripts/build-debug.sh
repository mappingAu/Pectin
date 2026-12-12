#!/usr/bin/env bash
# Build the debug APK, copy it into dist/ with a versioned name.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"

VERSION="$(sed -n 's/.*versionName = "\(.*\)"/\1/p' app/build.gradle.kts | head -1)"
VERSION="${VERSION:-0.0.0}"

./gradlew --console=plain :app:assembleDebug "$@"

mkdir -p dist
OUT="dist/pectin-${VERSION}-debug.apk"
cp app/build/outputs/apk/debug/app-debug.apk "$OUT"
echo "APK: $OUT ($(du -h "$OUT" | cut -f1))"
