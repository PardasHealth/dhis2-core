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
