#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
set -euo pipefail
cd "$(dirname "$0")"
src=src/main/java/local/bluering/relay
mkdir -p build
out=$(mktemp -d build/compile.XXXXXXXX)
mkdir -p "$out/tests" "$out/classes"
javac --release 17 -encoding UTF-8 -d "$out/tests" "$src/Link.java" tests/LinkTest.java
java -cp "$out/tests" local.bluering.relay.LinkTest
if [[ ${1:-} == test ]]; then exit 0; fi
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}
b="$sdk/build-tools/36.0.0"
a="$sdk/platforms/android-36/android.jar"
"$b/aapt2" compile --dir src/main/res -o "$out/res.zip"
"$b/aapt2" link -o "$out/base.apk" -I "$a" --manifest src/main/AndroidManifest.xml "$out/res.zip"
javac --release 17 -g:none -encoding UTF-8 -cp "$a" -d "$out/classes" "$src"/*.java
"$b/d8" --release --min-api 34 --lib "$a" --output "$out" "$out"/classes/local/bluering/relay/*.class
(cd "$out" && zip -q -X base.apk classes.dex)
"$b/zipalign" -f -P 16 4 "$out/base.apk" "$out/unsigned.apk"
if [[ ${1:-} != release ]]; then echo "$out/unsigned.apk"; exit 0; fi
: "${BR_KEYSTORE:?Specify the PKCS12 signing keystore}"
: "${BR_PASSWORD_FILE:?Specify the password file}"
mkdir -p dist
name=BlueRingRelay-0.3.1-release.apk
"$b/apksigner" sign --ks "$BR_KEYSTORE" --ks-pass "file:$BR_PASSWORD_FILE" \
  --v4-signing-enabled false --out "$out/$name" "$out/unsigned.apk"
"$b/apksigner" verify --verbose --print-certs "$out/$name"
"$b/zipalign" -c -P 16 4 "$out/$name"
cp "$out/$name" dist/
(cd dist && sha256sum "$name" > SHA256SUMS)
