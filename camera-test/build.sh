#!/usr/bin/env bash
# Builds both camera overlay test apps into ../dist. Needs ANDROID_HOME.
set -euo pipefail
cd "$(dirname "$0")"
tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
jar="$ANDROID_HOME/platforms/android-28/android.jar"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p ../dist "$work/classes"
javac -nowarn --release 11 -classpath "$jar" -d "$work/classes" src/com/yoderman/camtest/*.java
"$tools/d8" --min-api 28 --lib "$jar" --output "$work" "$work"/classes/com/yoderman/camtest/*.class
"$tools/aapt2" compile --dir res -o "$work/res.zip"
for v in normal system; do
  "$tools/aapt2" link -I "$jar" --manifest $v.xml --min-sdk-version 28 --target-sdk-version 28 \
    -o "$work/$v.apk" "$work/res.zip"
  zip -qj "$work/$v.apk" "$work/classes.dex"
done
# Normal: a throwaway key. System: the public platform key the unit is built with.
keytool -genkeypair -keystore "$work/k.jks" -storepass android -keypass android -alias k \
  -keyalg RSA -keysize 2048 -validity 10000 -dname CN=camtest >/dev/null 2>&1
"$tools/zipalign" -f 4 "$work/normal.apk" "$work/normal-aligned.apk"
"$tools/apksigner" sign --ks "$work/k.jks" --ks-pass pass:android \
  --out ../dist/camera-test-normal.apk "$work/normal-aligned.apk"
base=https://android.googlesource.com/platform/build/+/refs/heads/pie-release/target/product/security
for f in platform.pk8 platform.x509.pem; do
  curl -sSf --retry 3 "$base/$f?format=TEXT" | base64 -d > "$work/$f"
done
"$tools/zipalign" -f 4 "$work/system.apk" "$work/system-aligned.apk"
"$tools/apksigner" sign --key "$work/platform.pk8" --cert "$work/platform.x509.pem" \
  --out ../dist/camera-test-system.apk "$work/system-aligned.apk"
rm -f ../dist/*.idsig
for v in normal system; do "$tools/apksigner" verify --print-certs ../dist/camera-test-$v.apk | head -2; done
