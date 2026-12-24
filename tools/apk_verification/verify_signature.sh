#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 ]]; then
  echo "Usage: $0 <path-to-apk> [--require-signed]"
  exit 2
fi

APK_PATH="$1"
REQUIRE_SIGNED="${2:-}"

if [[ ! -f "$APK_PATH" ]]; then
  echo "ERROR: APK not found: $APK_PATH"
  exit 1
fi

echo "=== SHA-256 Checksum ==="
sha256sum "$APK_PATH"

APKSIGNER_BIN="${APKSIGNER_BIN:-$(command -v apksigner || true)}"
if [[ -z "$APKSIGNER_BIN" && -n "${ANDROID_HOME:-}" ]]; then
  APKSIGNER_BIN="$(find "$ANDROID_HOME/build-tools" -maxdepth 2 -name apksigner 2>/dev/null | sort -V | tail -n 1 || true)"
fi

if [[ -n "$APKSIGNER_BIN" ]]; then
  echo "=== Verifying APK signature with $APKSIGNER_BIN ==="
  "$APKSIGNER_BIN" verify --verbose --print-certs "$APK_PATH"
elif [[ "$REQUIRE_SIGNED" == "--require-signed" ]]; then
  echo "ERROR: apksigner not found and --require-signed was specified"
  exit 1
else
  echo "INFO: apksigner not found; skipping signature verification (checksum computed above)."
fi
