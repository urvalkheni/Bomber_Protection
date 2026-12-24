#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <path-to-apk>"
  exit 2
fi

APK_PATH="$1"
if [[ ! -f "$APK_PATH" ]]; then
  echo "ERROR: APK not found: $APK_PATH"
  exit 1
fi

AAPT2_BIN="${AAPT2_BIN:-$(command -v aapt2 || true)}"
if [[ -z "$AAPT2_BIN" && -n "${ANDROID_HOME:-}" ]]; then
  AAPT2_BIN="$(find "$ANDROID_HOME/build-tools" -maxdepth 2 -name aapt2 2>/dev/null | sort -V | tail -n 1 || true)"
fi

if [[ -z "$AAPT2_BIN" ]]; then
  echo "ERROR: aapt2 not found on PATH or ANDROID_HOME/build-tools"
  exit 1
fi

echo "=== Inspecting APK permissions with $AAPT2_BIN ==="
PERMS="$("$AAPT2_BIN" dump permissions "$APK_PATH")"
echo "$PERMS"

FORBIDDEN_PERMS=(
  "android.permission.INTERNET"
  "android.permission.ACCESS_NETWORK_STATE"
  "android.permission.ACCESS_WIFI_STATE"
  "android.permission.CHANGE_NETWORK_STATE"
  "android.permission.CHANGE_WIFI_STATE"
  "android.permission.NEARBY_WIFI_DEVICES"
)

FAILED=0
for perm in "${FORBIDDEN_PERMS[@]}"; do
  if echo "$PERMS" | grep -Fq "$perm"; then
    echo "FAIL: Forbidden network permission detected: $perm"
    FAILED=1
  fi
done

if [[ "$FAILED" -ne 0 ]]; then
  exit 1
fi

echo "PASS: Zero forbidden network/Wi-Fi permissions found in $APK_PATH"
