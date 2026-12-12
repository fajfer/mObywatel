#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
set -euo pipefail
api="${1:?API required}"
case "$api" in 26|34) ;; *) exit 2 ;; esac
out="$RUNNER_TEMP/test-parity"
mkdir -p "$out"
root="$GITHUB_WORKSPACE/obywatel-android"
filter=()
tasks=(:app:connectedDebugAndroidTest :pades-android:connectedDebugAndroidTest)
if [ "$api" = 26 ]; then
  filter=(-Pandroid.testInstrumentationRunnerArguments.class=pl.gov.obywatel.android.ai.assistant.data.LlamaNativeSmokeTest)
  tasks=(:app:connectedDebugAndroidTest)
fi
legacy=0
(cd "$root" && timeout 30m gradle --daemon --max-workers=2 --console=plain --continue "${tasks[@]}" "${filter[@]}") > "$out/gradle.log" 2>&1 || legacy=$?
for module in app pades-android; do
  if [ -d "$root/$module/build/outputs/androidTest-results/connected/debug" ]; then
    cp -a "$root/$module/build/outputs/androidTest-results/connected/debug" "$out/$module-xml"
  fi
done
# Ensure the second test route starts with fresh app data.
for package in pl.gov.obywatel.android.prototype.test pl.gov.obywatel.android.prototype pl.gov.obywatel.pades.test; do
  adb uninstall "$package" >/dev/null 2>&1 || true
done
status=0
args=()
if [ "$api" = 26 ]; then
  args=(--class-filter pl.gov.obywatel.android.ai.assistant.data.LlamaNativeSmokeTest)
fi
python3 scripts/android_ci_instrumentation.py --target-apk "$root/app/build/outputs/apk/debug/app-debug.apk" --test-apk "$root/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk" --runner pl.gov.obywatel.android.prototype.test/androidx.test.runner.AndroidJUnitRunner --report "$out/app-adb.txt" --timeout 1800 "${args[@]}" || status=1
python3 scripts/android_ci_test_parity.py "$out/app-xml" "$out/app-adb.txt" | tee "$out/app-parity.txt" || status=1
if [ "$api" = 34 ]; then
  python3 scripts/android_ci_instrumentation.py --test-apk "$root/pades-android/build/outputs/apk/androidTest/debug/pades-android-debug-androidTest.apk" --runner pl.gov.obywatel.pades.test/androidx.test.runner.AndroidJUnitRunner --report "$out/pades-adb.txt" --timeout 1800 || status=1
  python3 scripts/android_ci_test_parity.py "$out/pades-android-xml" "$out/pades-adb.txt" | tee "$out/pades-parity.txt" || status=1
fi
printf 'Legacy Gradle exit: %s; direct/parity exit: %s\n' "$legacy" "$status" | tee -a "$GITHUB_STEP_SUMMARY"
test "$legacy" -eq 0 && test "$status" -eq 0
