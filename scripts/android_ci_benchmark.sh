#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
set -euo pipefail
out="$RUNNER_TEMP/android-benchmark"
mkdir -p "$out"
export CCACHE_DIR="$RUNNER_TEMP/benchmark-isolated-ccache"
mkdir -p "$CCACHE_DIR"
ccache --clear
ccache --zero-stats
cd obywatel-android
# Only isolate project outputs and compilation cache. Dependency and SDK
# downloads are preconditioned, so this measures compilation, not network speed.
export GRADLE_USER_HOME="$RUNNER_TEMP/benchmark-gradle"
mkdir -p "$GRADLE_USER_HOME"
# Copy dependency caches only; do not copy previous task output caches.
if [ -d "$HOME/.gradle/caches/modules-2" ]; then
  mkdir -p "$GRADLE_USER_HOME/caches"
  cp -a "$HOME/.gradle/caches/modules-2" "$GRADLE_USER_HOME/caches/"
fi
tasks=(:app:assembleDebug :app:assembleDebugAndroidTest :pades-android:assembleDebugAndroidTest)
printf 'phase,seconds,from_cache,up_to_date\n' > "$out/measurements.csv"
# Configuration and dependency preconditioning are outside the timed interval.
gradle --daemon --max-workers="$OBYWATEL_GRADLE_WORKERS" "-Dorg.gradle.jvmargs=-Xmx${OBYWATEL_GRADLE_HEAP_MB}m -Dfile.encoding=UTF-8" --console=plain --no-build-cache :app:dependencies > "$out/dependencies.log"
for phase in cold warm; do
  # Remove only disposable project-generated state from this ephemeral checkout.
  # Preserve the isolated Gradle task cache and native object cache between runs.
  gradle --daemon --max-workers="$OBYWATEL_GRADLE_WORKERS" "-Dorg.gradle.jvmargs=-Xmx${OBYWATEL_GRADLE_HEAP_MB}m -Dfile.encoding=UTF-8" --console=plain clean > "$out/$phase-clean.log"
  rm -rf app/.cxx .gradle app/build pades-android/build pades-validator/build ppocr-sdk/build
  ccache --zero-stats
  start=$(date +%s)
  gradle --daemon --max-workers="$OBYWATEL_GRADLE_WORKERS" "-Dorg.gradle.jvmargs=-Xmx${OBYWATEL_GRADLE_HEAP_MB}m -Dfile.encoding=UTF-8" --console=plain --build-cache --profile "${tasks[@]}" | tee "$out/$phase.log"
  elapsed=$(( $(date +%s) - start ))
  from_cache=$(grep -c ' FROM-CACHE$' "$out/$phase.log" || true)
  up_to_date=$(grep -c ' UP-TO-DATE$' "$out/$phase.log" || true)
  printf '%s,%s,%s,%s\n' "$phase" "$elapsed" "$from_cache" "$up_to_date" >> "$out/measurements.csv"
  ccache --show-stats > "$out/$phase-ccache.txt"
  mkdir -p "$out/$phase-profile"
  cp -a build/reports/profile/. "$out/$phase-profile/"
done
cat "$out/measurements.csv" | tee -a "$GITHUB_STEP_SUMMARY"
