#!/usr/bin/env bash
# Full local gate: unit tests, debug build, lint (error level must be clean), APK copy.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"

echo "==> unit tests"
./gradlew --console=plain testDebugUnitTest

echo "==> assembleDebug"
./gradlew --console=plain :app:assembleDebug

echo "==> lintDebug"
./gradlew --console=plain :app:lintDebug

VERSION="$(sed -n 's/.*versionName = "\(.*\)"/\1/p' app/build.gradle.kts | head -1)"
mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk "dist/pectin-${VERSION}-debug.apk"
echo "==> OK: dist/pectin-${VERSION}-debug.apk"
