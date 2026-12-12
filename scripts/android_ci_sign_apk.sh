#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
# SPDX-License-Identifier: EUPL-1.2
set -euo pipefail
source_apk="${1:?source APK required}"
output="${2:?output directory required}"
mkdir -p "$output"
tools="$ANDROID_HOME/build-tools/36.0.0"
"$tools/apksigner" verify --min-sdk-version 26 "$source_apk"
if [ -n "$ANDROID_KEYSTORE_BASE64" ] && [ -n "$ANDROID_KEYSTORE_PASSWORD" ] && [ -n "$ANDROID_KEY_ALIAS" ] && [ -n "$ANDROID_KEY_PASSWORD" ]; then
  umask 077
  keyfile=$(mktemp "$RUNNER_TEMP/android-signing.XXXXXX")
  trap 'rm -f "$keyfile"' EXIT
  printf '%s' "$ANDROID_KEYSTORE_BASE64" | base64 --decode > "$keyfile"
  "$tools/apksigner" sign --ks "$keyfile" --ks-type PKCS12 --ks-key-alias "$ANDROID_KEY_ALIAS" --ks-pass env:ANDROID_KEYSTORE_PASSWORD --key-pass env:ANDROID_KEY_PASSWORD --min-sdk-version 26 --out "$output/app-debug.apk" "$source_apk"
  expected_cert=$(keytool -exportcert -storetype PKCS12 -keystore "$keyfile" -alias "$ANDROID_KEY_ALIAS" -storepass:env ANDROID_KEYSTORE_PASSWORD | sha256sum | cut -d' ' -f1)
  actual_cert=$("$tools/apksigner" verify --print-certs --min-sdk-version 26 "$output/app-debug.apk" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p')
  test -n "$expected_cert" && test "$expected_cert" = "$actual_cert"
  echo "configured=true" >> "$GITHUB_OUTPUT"
else
  cp "$source_apk" "$output/app-debug.apk"
  echo "::warning::Stable signing unavailable; output is test-only runner-signed APK."
  echo "configured=false" >> "$GITHUB_OUTPUT"
fi
"$tools/apksigner" verify --verbose --min-sdk-version 26 "$output/app-debug.apk"
"$tools/zipalign" -c -P 16 4 "$output/app-debug.apk"
python3 scripts/android_ci_apk_payload.py "$source_apk" "$output/app-debug.apk"
cd "$output"
unzip -tq app-debug.apk
sha256sum app-debug.apk > app-debug.apk.sha256
