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
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hisp.dhis.audit.*;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.user.UserDetails;
import org.springframework.context.ApplicationListener;
import org.springframework.security.core.session.SessionDestroyedEvent;

/** Canonical AE-013 observation of Spring session destruction notifications. */
@Slf4j
@RequiredArgsConstructor
public class SessionDestroyedAuditListener implements ApplicationListener<SessionDestroyedEvent> {
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper objectMapper;

  @Override
  public boolean supportsAsyncExecution() {
    // Session security contexts may disappear as soon as the destruction callback returns.
    return false;
  }

  @Override
  public void onApplicationEvent(SessionDestroyedEvent event) {
    try {
      collect(event);
    } catch (RuntimeException e) {
      // An irreversible lifecycle notification must still reach registry/cleanup listeners.
      log.error(
          "SECURITY_SESSION_AUDIT_FAILURE eventId=AE-013 reason=CONTEXT_OR_CONFIG_FAILURE action=CONTINUE_CLEANUP");
    }
  }

  private record Subjects(List<String> uids, boolean available) {}

  private Subjects subjects(SessionDestroyedEvent event) {
    try {
      var contexts = event.getSecurityContexts();
      if (contexts == null) return new Subjects(List.of(), false);
      var uids = new TreeSet<String>();
      for (var context : contexts) {
        if (context == null) continue;
        var authentication = context.getAuthentication();
        if (authentication == null
            || !authentication.isAuthenticated()
            || authentication
                instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)
          continue;
        if (authentication.getPrincipal() instanceof UserDetails details) {
          String uid = details.getUid();
          if (uid != null && !uid.isBlank()) uids.add(uid);
        }
      }
      return new Subjects(List.copyOf(uids), true);
    } catch (RuntimeException e) {
      log.error("SECURITY_SESSION_SUBJECT_UNAVAILABLE eventId=AE-013 action=RECORD_UNRESOLVED");
      return new Subjects(List.of(), false);
    }
  }

  private void collect(SessionDestroyedEvent event) {
    boolean logEnabled = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
    boolean databaseEnabled = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
    if (!logEnabled && !databaseEnabled) return;
    var subjects = subjects(event);
    String recordId = UUID.randomUUID().toString();
    Instant occurredAt = Instant.ofEpochMilli(event.getTimestamp());
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("eventId", "AE-013");
    fields.put("recordId", recordId);
    fields.put("occurredAt", occurredAt.toString());
    fields.put("actor", "SYSTEM");
    fields.put("initiatorVerified", false);
    fields.put("operation", "SESSION_DESTROYED_NOTIFICATION");
    fields.put("outcome", "OBSERVED");
    fields.put("cause", "UNSPECIFIED");
    fields.put("scope", "LOCAL_APPLICATION_EVENT");
    fields.put("contextSnapshotAvailable", subjects.available());
    fields.put(
        "subjectAssociation",
        subjects.uids().isEmpty() ? "UNRESOLVED" : "NATIVE_AUTHENTICATED_SESSION_SNAPSHOT");
    fields.put("subjectUids", subjects.uids());
    String payload;
    try {
      payload = objectMapper.writeValueAsString(fields);
    } catch (JsonProcessingException e) {
      log.error("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId=AE-013 action=CONTINUE_CLEANUP");
      return;
    }
    if (logEnabled) log.info("SECURITY_AUDIT_RECORD {}", payload);
    if (databaseEnabled) {
      AuditAttributes attributes = new AuditAttributes();
      attributes.put("eventId", "AE-013");
      attributes.put("recordId", recordId);
      attributes.put("outcome", "OBSERVED");
      if (subjects.uids().size() == 1) attributes.put("subjectUid", subjects.uids().get(0));
      Audit audit =
          Audit.builder()
              .auditScope(AuditScope.API)
              .auditType(AuditType.SECURITY)
              .createdAt(LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
              .createdBy("SYSTEM")
              .klass(SessionDestroyedAuditListener.class.getName())
              .uid(recordId)
              .code("AE-013")
              .attributes(attributes)
              .data(payload)
              .build();
      try {
        persistence.persist(audit);
      } catch (RuntimeException e) {
        log.error(
            "SECURITY_AUDIT_STORAGE_FAILURE eventId=AE-013 recordId={} action=CONTINUE_CLEANUP",
            recordId);
      }
    }
  }
}
