/*
 * Copyright (c) 2004-2022, University of Oslo
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 * list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 * this list of conditions and the following disclaimer in the documentation
 * and/or other materials provided with the distribution.
 *
 * 3. Neither the name of the copyright holder nor the names of its contributors 
 * may be used to endorse or promote products derived from this software without
 * specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
 * ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package org.hisp.dhis.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hisp.dhis.audit.Audit;
import org.hisp.dhis.audit.AuditAttributes;
import org.hisp.dhis.audit.AuditScope;
import org.hisp.dhis.audit.AuditType;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.apikey.ApiTokenAuthenticationToken;
import org.hisp.dhis.security.oidc.DhisOidcUser;
import org.hisp.dhis.user.UserDetails;
import org.springframework.context.ApplicationListener;
import org.springframework.security.authentication.event.AbstractAuthenticationEvent;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

/** Canonical AE-007/008/009 records, in addition to legacy authentication diagnostic logs. */
@Slf4j
@RequiredArgsConstructor
public class AuthenticationAuditListener
    implements ApplicationListener<AbstractAuthenticationEvent> {
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper objectMapper;

  @Override
  public boolean supportsAsyncExecution() {
    // Required audit collection must finish before the publisher returns.
    return false;
  }

  @Override
  public void onApplicationEvent(AbstractAuthenticationEvent event) {
    String eventId;
    String outcome;
    if (event instanceof AuthenticationSuccessEvent) {
      eventId = "AE-007";
      outcome = "SUCCESS";
    } else if (event instanceof AbstractAuthenticationFailureEvent) {
      eventId = "AE-008";
      outcome = "FAILURE";
    } else if (event instanceof LogoutSuccessEvent) {
      eventId = "AE-009";
      outcome = "SUCCESS";
    } else return;

    boolean logEnabled = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
    boolean databaseEnabled = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
    if (!logEnabled && !databaseEnabled) return;

    Authentication authentication = event.getAuthentication();
    String actor = actor(authentication);
    String recordId = UUID.randomUUID().toString();
    Instant occurredAt = Instant.ofEpochMilli(event.getTimestamp());
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("eventId", eventId);
    fields.put("recordId", recordId);
    fields.put("occurredAt", occurredAt.toString());
    fields.put("actor", actor);
    fields.put("outcome", outcome);
    fields.put("authenticationType", authentication.getClass().getSimpleName());
    if (authentication.getPrincipal() instanceof UserDetails details
        && details.getUid() != null
        && !details.getUid().isBlank()) fields.put("subjectUid", details.getUid());
    if (authentication.getDetails() instanceof WebAuthenticationDetails details) {
      // Servlet-resolved address only: do not read client-supplied forwarding headers.
      fields.put("remoteAddress", details.getRemoteAddress());
    }

    String payload;
    try {
      payload = objectMapper.writeValueAsString(fields);
    } catch (JsonProcessingException e) {
      log.error("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId={} action=FAIL_EVENT", eventId);
      throw new IllegalStateException("Unable to serialize security audit record");
    }
    if (logEnabled) log.info("SECURITY_AUDIT_RECORD {}", payload);
    if (databaseEnabled) {
      AuditAttributes attributes = new AuditAttributes();
      attributes.put("eventId", eventId);
      attributes.put("recordId", recordId);
      attributes.put("outcome", outcome);
      Audit audit =
          Audit.builder()
              .auditScope(AuditScope.API)
              .auditType(AuditType.SECURITY)
              .createdAt(LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
              .createdBy(actor.replace(String.valueOf((char) 0), "\\u0000"))
              .klass(AuthenticationAuditListener.class.getName())
              .uid(recordId)
              .code(eventId)
              .attributes(attributes)
              .data(payload)
              .build();
      try {
        persistence.persist(audit);
      } catch (RuntimeException e) {
        log.error(
            "SECURITY_AUDIT_STORAGE_FAILURE eventId={} recordId={} action=FAIL_EVENT",
            eventId,
            recordId);
        throw new IllegalStateException("Unable to persist security audit record");
      }
    }
  }

  private static String actor(Authentication authentication) {
    // Unresolved PAT names can contain key material; never use their fallback name.
    if (authentication instanceof ApiTokenAuthenticationToken token) {
      return token.getPrincipal() == null ? "" : safe(token.getPrincipal().getUsername());
    }
    if (authentication.getPrincipal() instanceof DhisOidcUser user) return safe(user.getUsername());
    return safe(authentication.getName());
  }

  private static String safe(String value) {
    return value == null ? "" : value;
  }
}
