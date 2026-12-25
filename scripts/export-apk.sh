#!/usr/bin/env bash
# Build the Pluck debug APK, archive it under dist/ with a version name, and
# copy the latest to the Desktop. Run this LOCALLY on the machine whose Desktop
# you want it on (e.g. Claude Code on your Mac) — a cloud session has no access
# to your Desktop, so the copy step only works locally.
#
# Mirrors the injectx workflow. Usage, from the repo root or anywhere:
#   scripts/export-apk.sh
set -euo pipefail

cd "$(dirname "$0")/.."   # -> repo root

# --- JDK 17 (the build targets 17). Override by exporting JAVA_HOME. ----------
: "${JAVA_HOME:=$(/usr/libexec/java_home -v 17 2>/dev/null || true)}"
[ -n "${JAVA_HOME:-}" ] || { echo "Set JAVA_HOME to a JDK 17 (none auto-found)." >&2; exit 1; }
export JAVA_HOME

./gradlew :app:assembleDebug --console=plain

APK="app/build/outputs/apk/debug/app-debug.apk"
[ -f "$APK" ] || { echo "no APK at $APK" >&2; exit 1; }

# --- Re-sign with v1 + v2 + v3 so OEM installers that reject v2-only APKs
#     ("package appears invalid") still accept it. minSdk 21 forces the v1 JAR
#     signature. Harmless if already signed this way. -----------------------
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
APKSIGNER="$(ls "$SDK"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -n1 || true)"
KS="$HOME/.android/debug.keystore"
if [ -n "$APKSIGNER" ] && [ -f "$KS" ]; then
  "$APKSIGNER" sign --ks "$KS" --ks-pass pass:android \
    --ks-key-alias androiddebugkey --key-pass pass:android \
    --min-sdk-version 21 \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
    "$APK"
else
  echo "note: apksigner/debug keystore not found — leaving AGP's signature as-is." >&2
fi

# --- Name by versionName + versionCode (bump these to trace builds). ----------
VER="$(sed -n 's/.*versionName *= *"\([^"]*\)".*/\1/p' app/build.gradle.kts | head -n1)"
CODE="$(sed -n 's/.*versionCode *= *\([0-9][0-9]*\).*/\1/p' app/build.gradle.kts | head -n1)"
NAME="Pluck-debug-v${VER}-vc${CODE}.apk"

mkdir -p dist
cp "$APK" "dist/$NAME"
echo ""
echo "archived : dist/$NAME"

# --- Desktop carries exactly one Pluck APK — the latest, versioned by name.
#     Only possible when run locally (a cloud session has no ~/Desktop). -------
if [ -d "$HOME/Desktop" ]; then
  rm -f "$HOME"/Desktop/Pluck-debug-v*.apk
  cp "$APK" "$HOME/Desktop/$NAME"
  echo "desktop  : ~/Desktop/$NAME"
else
  echo "desktop  : skipped — no ~/Desktop here (run this locally to get the Desktop copy)."
fi

if [ -n "$APKSIGNER" ]; then
  echo "signed   :"
  "$APKSIGNER" verify --min-sdk-version 19 -v "$APK" 2>/dev/null | grep -E 'Verified using' || true
fi
