#!/bin/sh
# Run ONCE on your PC (needs JDK keytool). Back up rhythm.jks: lose it = users can never update. Never commit it.
set -e
P=$(openssl rand -hex 12)
keytool -genkeypair -keystore rhythm.jks -alias rhythm -keyalg RSA -keysize 2048 -validity 36500 -storepass "$P" -keypass "$P" -dname "CN=Rhythm"
base64 -w0 rhythm.jks > rhythm.jks.b64
echo "GitHub > Settings > Secrets > Actions, add:"
echo "KEYSTORE_BASE64 = contents of rhythm.jks.b64"
echo "KEYSTORE_PASSWORD = $P"; echo "KEY_PASSWORD = $P"; echo "KEY_ALIAS = rhythm"
