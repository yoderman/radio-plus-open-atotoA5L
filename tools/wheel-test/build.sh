#!/usr/bin/env bash
# Builds both test apps: wheel-test.apk (normal) and wheel-test-system.apk (signed with the
# public AOSP platform key this unit uses). Needs ANDROID_JAR, BUILD_TOOLS and a JDK.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
out=$(mktemp -d)
javac -d "$out/classes" --release 8 -Xlint:-options -cp "$ANDROID_JAR" "$here"/src/io/github/yoderman/wheeltest/*.java
"$BUILD_TOOLS/d8" --min-api 28 --lib "$ANDROID_JAR" --output "$out" "$out"/classes/io/github/yoderman/wheeltest/*.class
for kind in normal system; do
  if [ $kind = system ]; then
    sed 's/ SHARED/ android:sharedUserId="android.uid.system"/; s/LABEL/Wheel Test (system)/' "$here/manifest.xml" > "$out/m.xml"
    rename=(--rename-manifest-package io.github.yoderman.wheeltest.system)
  else
    sed 's/ SHARED//; s/LABEL/Wheel Test/' "$here/manifest.xml" > "$out/m.xml"
    rename=()
  fi
  "$BUILD_TOOLS/aapt2" link -I "$ANDROID_JAR" --manifest "$out/m.xml" "${rename[@]}" -o "$out/$kind.apk"
  (cd "$out" && zip -qj $kind.apk classes.dex)
  "$BUILD_TOOLS/zipalign" -f 4 "$out/$kind.apk" "$out/$kind-aligned.apk"
done
# The normal build gets a throwaway key; the system build needs the platform key.
keytool -genkeypair -keystore "$out/k.p12" -storepass android -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=wheeltest 2>/dev/null
mkdir -p "$here/dist"
"$BUILD_TOOLS/apksigner" sign --ks "$out/k.p12" --ks-pass pass:android --out "$here/dist/wheel-test.apk" "$out/normal-aligned.apk"
base=https://android.googlesource.com/platform/build/+/refs/heads/pie-release/target/product/security
for f in platform.pk8 platform.x509.pem; do curl -sSf --retry 3 "$base/$f?format=TEXT" | base64 -d > "$out/$f"; done
"$BUILD_TOOLS/apksigner" sign --key "$out/platform.pk8" --cert "$out/platform.x509.pem" --out "$here/dist/wheel-test-system.apk" "$out/system-aligned.apk"
rm -f "$here"/dist/*.idsig
rm -rf "$out"
