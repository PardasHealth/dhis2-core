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
import org.hisp.dhis.audit.*;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/** Canonical AE-056 accepted-finish records after the store-owned SQL transaction commits. */
@Slf4j
@Component
@RequiredArgsConstructor
public class JobFinishAuditListener implements ApplicationListener<JobFinishEvent> {
  private final ApplicationContext applicationContext;
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper objectMapper;

  @Override
  public boolean supportsAsyncExecution() {
    // Collect synchronously; an enclosing Spring transaction did not own the finish write.
    return false;
  }

  @Override
  public void onApplicationEvent(JobFinishEvent event) {
    if (event.getSource() != applicationContext) return;
    boolean logEnabled = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
    boolean databaseEnabled = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
    if (!logEnabled && !databaseEnabled) return;
    record(event, logEnabled, databaseEnabled);
  }

  private void record(JobFinishEvent event, boolean logEnabled, boolean databaseEnabled) {
    String eventId = "AE-056";
    String recordId = UUID.randomUUID().toString();
    Instant occurredAt = Instant.now();
    boolean knownTarget = event.getSubjectUid() != null && !event.getSubjectUid().isBlank();
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("eventId", eventId);
    fields.put("recordId", recordId);
    fields.put("occurredAt", occurredAt.toString());
    fields.put("stagedAt", Instant.ofEpochMilli(event.getTimestamp()).toString());
    fields.put("actor", "SYSTEM");
    fields.put("initiatorVerified", false);
    fields.put("operation", "JOB_FINISH");
    fields.put("requestedStatus", event.getRequestedStatus().name());
    fields.put(
        "databaseStatus",
        event.getDatabaseStatus() == null
            ? "UNRESOLVED_RETURNED_STATUS"
            : event.getDatabaseStatus().name());
    fields.put("stateScope", "SQL_FINISH_RETURNED_STATUS");
    fields.put("actorSource", "SCHEDULER_FINISH_NO_REQUESTER_ATTRIBUTION");
    fields.put(
        "targetSource", knownTarget ? "JOB_CONFIGURATION_UID" : "UNRESOLVED_JOB_CONFIGURATION_UID");
    if (knownTarget) fields.put("subjectUid", event.getSubjectUid());
    fields.put("outcome", "FINISH_ACCEPTED");
    fields.put("completionScope", "STORE_OWNED_STATELESS_TRANSACTION");
    String payload;
    try {
      payload = objectMapper.writeValueAsString(fields);
    } catch (JsonProcessingException e) {
      log.error("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId={} action=FAIL_EVENT", eventId);
      throw new IllegalStateException("Unable to serialize job finish record");
    }
    if (logEnabled) log.info("SECURITY_AUDIT_RECORD {}", payload);
    if (databaseEnabled) {
      AuditAttributes attributes = new AuditAttributes();
      attributes.put("eventId", eventId);
      attributes.put("recordId", recordId);
      attributes.put("outcome", "FINISH_ACCEPTED");
      attributes.put("operation", "JOB_FINISH");
      attributes.put("requestedStatus", event.getRequestedStatus().name());
      attributes.put(
          "databaseStatus",
          event.getDatabaseStatus() == null
              ? "UNRESOLVED_RETURNED_STATUS"
              : event.getDatabaseStatus().name());
      attributes.put("stateScope", "SQL_FINISH_RETURNED_STATUS");
      if (knownTarget) attributes.put("subjectUid", event.getSubjectUid());
      Audit audit =
          Audit.builder()
              .auditScope(AuditScope.API)
              .auditType(AuditType.SECURITY)
              .createdAt(LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
              .createdBy("SYSTEM")
              .klass(JobFinishAuditListener.class.getName())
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
        throw new IllegalStateException("Unable to persist job finish record");
      }
    }
  }
}
