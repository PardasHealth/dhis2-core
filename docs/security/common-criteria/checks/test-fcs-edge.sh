#!/usr/bin/env bash
# Exercise a disposable copy of the platform edge. Never mount operator certificates.
set -euo pipefail
umask 077
platform=$(realpath "${1:?pass dhis2-platform checkout}")
image=${NGINX_IMAGE:-nginx:1.28-alpine}
tmp=$(mktemp -d)
edge=
bootstrap=
backend=
network=
cleanup() {
  if [[ -n "$bootstrap" ]]; then docker rm -f "$bootstrap" >/dev/null || true; fi
  if [[ -n "$edge" ]]; then docker rm -f "$edge" >/dev/null || true; fi
  if [[ -n "$backend" ]]; then docker rm -f "$backend" >/dev/null || true; fi
  if [[ -n "$network" ]]; then docker network rm "$network" >/dev/null || true; fi
  rm -rf -- "$tmp"
}
trap cleanup EXIT
mkdir -p "$tmp/live/localhost"
cert="$tmp/live/localhost/fullchain.pem"
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=localhost \
  -addext subjectAltName=DNS:localhost -keyout "$tmp/live/localhost/privkey.pem" \
  -out "$cert" 2>"$tmp/key.log"
printf '%s\n' 'server { listen 8080; location / { add_header Set-Cookie "fixture=1; Path=/"; return 200 "$http_x_forwarded_proto"; } }' > "$tmp/backend.conf"
network=$(docker network create "fcs-edge-${tmp##*/}")
backend=$(docker run --pull=never -d --network "$network" --network-alias web \
  -v "$tmp/backend.conf:/etc/nginx/conf.d/default.conf:ro" "$image")
edge=$(docker run --pull=never -d --network "$network" -p 127.0.0.1::80 -p 127.0.0.1::443 \
  -v "$tmp/live:/etc/letsencrypt/live:ro" -v "$platform/container:/opt/platform:ro" \
  -e DHIS2_DOMAIN=localhost -e NGINX_CLIENT_MAX_BODY_SIZE=20m -e NGINX_PROXY_READ_TIMEOUT=300s \
  --entrypoint /opt/platform/nginx-entrypoint.sh "$image")
docker exec "$edge" nginx -v
http=$(docker port "$edge" 80/tcp)
https=$(docker port "$edge" 443/tcp)
url="https://localhost:${https##*:}/api/me"
request=(curl -q --noproxy '*' -4 --max-time 5 -sS)
# No certificates mounted. Health is public but application traffic must stop at the edge.
bootstrap=$(docker run --pull=never -d --network "$network" -p 127.0.0.1::80 \
  -v "$platform/container:/opt/platform:ro" -e DHIS2_DOMAIN=localhost \
  --entrypoint /opt/platform/nginx-entrypoint.sh "$image")
plain=$(docker port "$bootstrap" 80/tcp)
[[ $("${request[@]}" --retry 5 --retry-connrefused -f "http://$plain/healthz") == ok ]]
[[ $("${request[@]}" -o /dev/null -w '%{http_code}' "http://$plain/api/me") == 503 ]]
[[ $("${request[@]}" -o /dev/null -w '%{http_code}' "http://$plain/.well-known/acme-challenge/absent") == 404 ]]
"${request[@]}" --retry 5 --retry-connrefused -o /dev/null -D "$tmp/headers" "http://$http/api/me"
grep -q '^HTTP/1.1 301 ' "$tmp/headers"
grep -iq $'^location: https://localhost/api/me\r$' "$tmp/headers"
for version in 1.2 1.3; do
  result=$("${request[@]}" -f --cacert "$cert" "--tlsv$version" --tls-max "$version" -H 'X-Forwarded-Proto: http' -D "$tmp/headers" "$url")
  [[ "$result" == https ]]
  grep -Eiq '^set-cookie: fixture=1;.*;[[:space:]]*secure([;[:space:]]|$)' "$tmp/headers"
  grep -iq '^strict-transport-security: max-age=31536000' "$tmp/headers"
done
# Only a certificate validation failure counts. Refused connections must fail this test.
reject_cert() {
  local rc=0
  "${request[@]}" "$@" >/dev/null 2>&1 || rc=$?
  [[ "$rc" == 60 ]]
}
reject_cert "$url"
reject_cert --cacert "$cert" "https://$https/api/me"
# Test the actual listener. A local cipher error or refused socket cannot count as rejection.
probe=(timeout 8 openssl s_client -brief -connect "$https" -servername localhost
  -verify_hostname localhost -verify_return_error -CAfile "$cert")
"${probe[@]}" -tls1_2 -cipher ECDHE-RSA-AES128-GCM-SHA256 </dev/null >"$tmp/session" 2>&1
grep -q 'Ciphersuite: ECDHE-RSA-AES128-GCM-SHA256' "$tmp/session"
grep -q 'Verification: OK' "$tmp/session"
# The RSA-only fixture cannot authenticate with an ECDSA-only TLS 1.2 offer.
# This tests incompatible negotiation, not a policy prohibition on ECDSA.
if "${probe[@]}" -tls1_2 -cipher ECDHE-ECDSA-AES128-GCM-SHA256 -msg </dev/null >"$tmp/cipher" 2>&1; then
  exit 1
fi
grep -Eiq '^<<< .*Alert .*fatal handshake_failure' "$tmp/cipher"
# Move only the verifier's clock past this one-day certificate's expiration.
if "${probe[@]}" -tls1_3 -attime "$(( $(date +%s) + 172800 ))" </dev/null >"$tmp/expiry" 2>&1; then
  exit 1
fi
grep -qi 'certificate has expired' "$tmp/expiry"
# Only the disposable negative probe may offer legacy versions. Keep certificate verification on.
for legacy in -tls1 -tls1_1; do
  if "${probe[@]}" "$legacy" -cipher "DEFAULT:@SECLEVEL=0" -msg </dev/null >"$tmp/legacy" 2>&1; then exit 1; fi
  grep -Eiq '^<<< .*Alert .*fatal protocol_version' "$tmp/legacy" || { tail -12 "$tmp/legacy" >&2; exit 1; }
done
# The shipped template accepts a connection without a client certificate.
# Record this boundary independently of any unresolved client-authentication clauses.
docker exec "$edge" /opt/platform/nginx-entrypoint.sh --reload
echo 'PASS bootstrap 503, health, ACME isolation, secure cookie, redirect, TLS 1.2/1.3, HSTS, forwarded scheme, unknown CA, hostname mismatch, expiry, TLS 1.0/1.1 rejection, TLS 1.2 cipher negotiation and mismatch, and reload'
