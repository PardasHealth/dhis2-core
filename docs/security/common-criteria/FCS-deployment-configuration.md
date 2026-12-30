# FCS deployment checks

Before rollout inspect dhis.conf on every node. For artemis.ssl.enabled and
encryption.require_explicit_password use on, true, off or false (case insensitive).
Both default to off in core. Correct blank, misspelled or padded values before
restart. An invalid value stops the affected bean. Embedded Artemis ignores the
external switch. Protect configuration files and keep secrets out of logs.

For NATIVE transport follow [broker setup](afta-external-broker-tls.md).
Require on, a matching DNS name and a reviewed JVM or explicit truststore.
Confirm TLS 1.2/1.3 and rejection of an untrusted peer before sending audit data.
Verify both audit destinations after restart.

The platform container/entrypoint.sh enables strict encryption. Preserve
encryption.password exactly. Follow [key migration](afta-explicit-encryption-key.md)
and verify restored copies before switching profiles. If startup fails, restore
the previous configuration and retained key. Do not generate a replacement.
For signing, inventory oauth2.server.jwt.keystore.path, .alias, .password,
.key-password and .generate-if-missing under the same prefix. Verify stable
public key identity across restarts where persistence is required.

Platform 5d2490b compose.https.yaml overrides backend ports. In
container/nginx/https.conf.template the HTTP catch-all redirects to DHIS2_PUBLIC_URL,
443 uses TLS 1.2/1.3 and the DHIS2_DOMAIN fullchain.pem and privkey.pem.
Check effective port exposure, ACME renewal, file permissions, proxy reload,
trust and revocation on the real deployment. JVM, OS, database, CA, backup
operator and TLS terminator evidence must come from the evaluated environment.

## Repeatable operator checks

From the core root run the following against a trusted sibling platform checkout.
The scripts require Bash, Docker and preloaded images. The edge check also needs
OpenSSL and curl. They use temporary data, publish only loopback ports and never
read .env, production keys or the operator's secret values.

```sh
bash docs/security/common-criteria/checks/test-fcs-edge.sh ../dhis2-platform
bash docs/security/common-criteria/checks/test-fcs-signing.sh ../dhis2-platform
```

Record image digests, platform revision and local overrides. Use NGINX_IMAGE
and JAVA_IMAGE to repeat with the approved images. The signing test runs as
10001 on a read-only filesystem with temporary mounts. It substitutes the
application launch only. The edge uses a fixture backend and local certificate.
Neither script is a production probe.

- [ ] Check effective Compose settings offline. Production must use the HTTPS
  overlay, no development overlay or direct web host port. Verify database
  exposure separately. Keep the rendered configuration private.
- [ ] Verify container/entrypoint.sh validates the WAR digest. Confirm the
  actual Tomcat port, trusted proxy and origin using
  dhis-2/dhis-web-server/src/main/java/org/hisp/dhis/web/tomcat/Main.java
  main(), server.port and SERVER_PORT. The default upstream is HTTP on 8080.
  Document isolation or additional transport protection for that hop.
- [ ] Validate domain, chain, expiry, SAN, approved protocols, ciphers, key
  exchange and identity rules at the actual edge. Verify HTTP health and
  ACME exceptions, login cookies and a protected API route. Rehearse renewal
  in staging and compare the served certificate after reload. Inspect
  container/renew-certificates.sh and container/nginx-entrypoint.sh logs.
- [ ] Verify ownership and traversal on .secrets (0700), mounted secret
  readability by the intended UID, and access to .env and backups. Platform
  dhis2 sets individual secret files to 0644 inside the private directory for
  container reads. Confirm mount isolation and ACLs before relying on this.
  Check dhis.conf and keys/signing.p12 (0600), keys (0700) and retained volume.
- [ ] Retain the current Java provider list, truststore provenance, UTC time,
  OS patch inventory, image digests, JDK security properties and database
  transport evidence. Test restores on a separate copy before key rotation.
  Preserve approved rollback material until retention policy allows disposal.
- [ ] Check redis.use.ssl on both cache paths. Omission retains off. Use on or
  true for TLS and off or false only for an intentional non-TLS profile.
  Correct malformed entries before rollout. Test real Redis hostname and
  chain rejection and reconnect behavior on both clients. Capture each
  integration's effective identity and trust configuration without credentials.

## Signing preflight and rollback · 36e22e5070

Inspect a protected copy of the configured store with the deployed JDK's
`keytool -list -v -keystore /path/to/copy.p12 -alias dhis2`, substituting the
actual path and alias. Enter passwords interactively. Check PrivateKeyEntry,
RSA size of at least 2048 bits and a stable public fingerprint. Test the real
application on an isolated restore. Set oauth2.server.jwt.keystore.generate-if-missing
to off for retained signing. Omission still defaults to true in core. Accepted
switch values are on, true, off and false without padding. Invalid values stop
startup. A configured store error never selects ephemeral generation.

If the entry needs replacement, stage a separately approved key and plan
verification of outstanding tokens across all nodes before cutover. Preserve
the old protected store and settings for rollback. Never overwrite the sole
copy. Restore the prior application, configuration and store together if
verification fails. Obtain explicit retention and destruction decisions for
originals, replicas, provider objects and backups. Temporary PIN clearing
cannot establish disposal of those materials.

The edge script needs OpenSSL s_client, timeout, curl and a local Docker engine.
Only the isolated negative client offers legacy protocol versions. Require an
incoming protocol_version alert. A local unsupported-protocol error is inconclusive.
For every approved client-authentication route, record the authority, expected
identity, trust source and outcomes for absent, valid, expired, untrusted and
revoked certificates. Keep these tests pending until the exact clauses arrive.

## Validate the referenced deployment files

From core run `python3 -B docs/security/tools/render_afta_traceability.py --check --platform ../dhis2-platform`.
The sibling checkout used for this record is 5d2490b. Validation reads the
listed Compose overlay, bootstrap and Nginx files. It never reads an operator
secret file. The core-only check omits sibling file validation. Run the edge
script with both the temporary certificate and its separate certificate-free
container as provided. Confirm 503 on /api/me without certificates, 200 on
/healthz, 404 on a missing challenge, and a Secure cookie and HTTPS scheme
on the proxied fixture. Repeat the route checks with disposable accounts on
an approved staging environment before asserting external verification.

## Client rollout · e144604720

- For SMTP use the certificate's DNS name, an approved JVM trust root and
  keyEmailTls=true. A relay without STARTTLS or with an invalid certificate
  now fails delivery. Repair the relay or trust configuration instead of
  turning TLS off. Inventory intentionally plaintext profiles separately.
- Check all webhook and integration redirect chains. Replace HTTPS-to-HTTP
  targets with their final HTTPS URLs. Preserve destination identity checks.
- Require HTTPS endpoint configuration for OIDC discovery, tokens, user info,
  JWKS, SMS, data exchange, app downloads, webhooks and filestore.endpoint.
  Verify both SDK operations and generated S3 signed URL schemes without
  recording query parameters. Review route.remote_servers_allowed and avoid
  broad plaintext entries. Check proxy and JVM overrides separately.
- For each approved endpoint in staging record route, configured scheme,
  provider, expected identity, chain and negotiated protocol. Check a matching
  trusted peer, wrong name, unknown issuer, expiry, connection failure and
  attempted downgrade. Confirm no follow-up request reaches an HTTP sink.
  Include Lettuce cache and invalidation paths, broker reconnects, SMTP and
  external storage. No live credentials are needed in repository tests.
- Retain current audit source keys and replay history. The relay still reads
  source.<id>.key from the protected properties file. Only its decoded working
  copy is cleared. No signing store, database or encrypted data migration is
  required for this increment.
