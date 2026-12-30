#!/usr/bin/env bash
# Sign build outputs without writing any signing credentials into the repository.
set -euo pipefail
umask 077
: "${ANDROID_KEYSTORE_BASE64:?Missing signing secret}"
: "${ANDROID_KEYSTORE_PASSWORD:?Missing signing secret}"
: "${ANDROID_KEY_ALIAS:?Missing signing secret}"
: "${ANDROID_KEY_PASSWORD:?Missing signing secret}"
: "${BUILD_TYPE:?Missing build type}"
: "${ANDROID_HOME:?Missing SDK path}"
case "$BUILD_TYPE" in release|aab|all) ;; *) exit 2 ;; esac
edition="${COREFETCH_EDITION:-standard}"
case "$edition" in standard|foss) ;; *) exit 2 ;; esac
apk_name=app-release-sign.apk
aab_name=app-release.aab
if [[ "$edition" == foss ]]; then
  apk_name=app-foss.apk
  aab_name=app-foss-release.aab
fi
variant="${edition}Release"
tmp="$(mktemp -d "${RUNNER_TEMP:-/tmp}/corefetch-sign.XXXXXXXX")"
trap 'rm -rf -- "$tmp"' EXIT
keystore="$tmp/signing.keystore"
printf '%s' "$ANDROID_KEYSTORE_BASE64" | base64 --decode > "$keystore"
unset ANDROID_KEYSTORE_BASE64
test -s "$keystore"
# Direct-distribution APKs from v2.5.4 onward use the dedicated ShizuCoreFetch release certificate.
# SHA-256 fingerprint of the dedicated release certificate (public information).
expected_apk_sha256="E2C3218F11A99520DA349EB1B561BEFBA7485F9033D4157976CE88E8624EA767"
if [[ "$BUILD_TYPE" == release || "$BUILD_TYPE" == all ]]; then
  expected_pin="$expected_apk_sha256"
else
  # Play upload keys may differ from the direct-distribution signing key.
  expected_pin="${ANDROID_SIGNING_CERT_SHA256:-}"
fi
if [[ -n "$expected_pin" ]]; then
  found="$(keytool -list -v -J-Duser.language=en -J-Duser.country=US -keystore "$keystore" \
    -storepass:env ANDROID_KEYSTORE_PASSWORD -alias "$ANDROID_KEY_ALIAS" |
    awk -F'SHA256: ' '/SHA256:/ && !seen++ {print $2}' | tr -d ':[:space:]' | tr '[:lower:]' '[:upper:]')"
  expected="$(printf '%s' "$expected_pin" | tr -d ':[:space:]' | tr '[:lower:]' '[:upper:]')"
  [[ "$found" =~ ^[A-F0-9]{64}$ && "$expected" =~ ^[A-F0-9]{64}$ && "$found" == "$expected" ]] || {
    echo "Signing certificate does not match the expected SHA-256 fingerprint." >&2; exit 1;
  }
fi
out="signed-artifacts"
mkdir -p "$out"
tools="$ANDROID_HOME/build-tools/37.0.0"
if [[ "$BUILD_TYPE" == release || "$BUILD_TYPE" == all ]]; then
  input="app/build/outputs/apk/$edition/release/app-$edition-release-unsigned.apk"
  test -f "$input"
  "$tools/zipalign" -P 16 -f 4 "$input" "$tmp/aligned.apk"
  "$tools/apksigner" sign --ks "$keystore" --ks-key-alias "$ANDROID_KEY_ALIAS" \
    --ks-pass env:ANDROID_KEYSTORE_PASSWORD --key-pass env:ANDROID_KEY_PASSWORD \
    --out "$out/$apk_name" "$tmp/aligned.apk"
  "$tools/apksigner" verify --verbose --print-certs "$out/$apk_name"
  actual="$("$tools/apksigner" verify --print-certs "$out/$apk_name" |
    awk -F'certificate SHA-256 digest: ' '/certificate SHA-256 digest/ && !seen++ {print $2}' | tr -d ':[:space:]' | tr '[:lower:]' '[:upper:]')"
  [[ "$actual" == "$expected_apk_sha256" ]] || { echo "Signed APK certificate mismatch." >&2; exit 1; }
fi
if [[ "$BUILD_TYPE" == aab || "$BUILD_TYPE" == all ]]; then
  input="app/build/outputs/bundle/$variant/app-$edition-release.aab"
  test -f "$input"
  jarsigner -keystore "$keystore" -storepass:env ANDROID_KEYSTORE_PASSWORD \
    -keypass:env ANDROID_KEY_PASSWORD -signedjar "$out/$aab_name" "$input" "$ANDROID_KEY_ALIAS"
  jarsigner -verify "$out/$aab_name"
fi
