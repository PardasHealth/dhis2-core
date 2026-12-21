#!/usr/bin/env bash
# Run only the platform bootstrap with temporary state. No operator data or network.
set -euo pipefail
platform=$(realpath "${1:?pass dhis2-platform checkout}")
docker run --rm --pull=never --network none --user 10001:10001 --read-only \
  --tmpfs /tmp:uid=10001,mode=0700,exec --tmpfs /run/secrets:uid=10001,mode=0700 \
  --tmpfs /opt/app:uid=10001,mode=0700 -v "$platform/container:/opt/platform:ro" \
  -e DHIS2_HOME=/tmp/home -e DHIS2_BASE_URL=https://localhost -e DHIS2_HTTPS=on \
  --entrypoint bash -i "${JAVA_IMAGE:-eclipse-temurin:21-jre-jammy}" <<'CHECK'
set -euo pipefail
umask 077
java -version
for name in db_app_password signing_password encryption_password; do
  head -c 32 /dev/urandom | base64 > "/run/secrets/$name"
done
# Stop at the java launch boundary. Keep the image's real keytool.
printf '#!/bin/sh\ntest "$*" = "-jar /opt/app/dhis.war"\n' > /tmp/java
chmod 700 /tmp/java
export PATH="/tmp:$PATH"
echo fixture > /opt/app/dhis.war
export DHIS2_WAR_SHA256=$(sha256sum /opt/app/dhis.war | cut -d' ' -f1)
start() { bash /opt/platform/entrypoint.sh; }
start
store=$DHIS2_HOME/keys/signing.p12
conf=$DHIS2_HOME/dhis.conf
test "$(stat -c %a "$store")" = 600
test "$(stat -c %a "$conf")" = 600
test "$(stat -c %a "$DHIS2_HOME/keys")" = 700
grep -Fxq 'encryption.require_explicit_password = on' "$conf"
grep -Fxq 'oauth2.server.jwt.keystore.generate-if-missing = off' "$conf"
grep -Fxq 'server.https = on' "$conf"
keytool -list -v -alias dhis2 -keystore "$store" -storetype PKCS12 \
  -storepass:file /run/secrets/signing_password > /tmp/metadata
grep -q '3072-bit RSA' /tmp/metadata
sha256sum "$store" "$conf" > /tmp/expected
start
sha256sum --status -c /tmp/expected
mv /run/secrets/encryption_password /tmp/retained
if start 2>/tmp/error; then exit 1; fi
grep -Fxq 'Missing secret: encryption_password' /tmp/error
sha256sum --status -c /tmp/expected
echo 'PASS isolated RSA signing store, file modes, retained settings, restart and missing secret'
CHECK
