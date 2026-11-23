#!/usr/bin/env bash
# Fails if the debug APK requests any Android permission (DECISIONS D5.10: no INTERNET, no permissions in V1).
# The only allowed entry is AndroidX's app-private DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION, which is
# defined by the app itself, grants no access to anything and is added automatically by androidx.core.
set -euo pipefail

APK="${1:-app/build/outputs/apk/debug/app-debug.apk}"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
AAPT2="$(ls -d "$SDK"/build-tools/*/ | sort -V | tail -1)aapt2"

if [[ ! -f "$APK" ]]; then echo "APK not found: $APK (run ./gradlew assembleDebug first)"; exit 2; fi

PERMS="$("$AAPT2" dump permissions "$APK" | grep -E "uses-permission" || true)"
echo "Requested permissions:"
echo "${PERMS:-  (none)}"

UNEXPECTED="$(echo "$PERMS" | grep -v "DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" | grep -E "name=" || true)"
if [[ -n "$UNEXPECTED" ]]; then
  echo "ERROR: unexpected permissions found:"
  echo "$UNEXPECTED"
  exit 1
fi
echo "OK: no Android permissions requested."
