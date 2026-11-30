#!/bin/zsh
# Builds the signed Play Store bundle. Asks for the upload-key password with
# hidden typing, checks it against the key, then builds. The password lives
# only in this process's environment and is never saved or printed.
set -e
cd "$(dirname "$0")"
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
KEYTOOL="$JAVA_HOME/bin/keytool"

store=$(grep '^storeFile=' keystore.properties | cut -d= -f2-)
alias_name=$(grep '^keyAlias=' keystore.properties | cut -d= -f2-)
if [[ ! -f "$store" ]]; then
  echo "Key file not found: $store"
  exit 1
fi
echo "Key: $store (alias: $alias_name)"

for attempt in 1 2 3; do
  read -rs "pw?Upload key password: "
  echo
  export TOOLBOX_STORE_PASSWORD="$pw"
  unset pw
  if "$KEYTOOL" -list -keystore "$store" -alias "$alias_name" -storepass:env TOOLBOX_STORE_PASSWORD >/dev/null 2>&1; then
    echo "Password OK."
    break
  fi
  unset TOOLBOX_STORE_PASSWORD
  echo "That password doesn't open the key. Try again ($attempt of 3)."
  if [[ $attempt == 3 ]]; then
    exit 1
  fi
done

# --no-daemon: a fresh Gradle process, so it always sees the password above.
./gradlew --no-daemon --console=plain clean bundleRelease
unset TOOLBOX_STORE_PASSWORD

echo
echo "Signed bundle: $PWD/app/build/outputs/bundle/release/app-release.aab"
