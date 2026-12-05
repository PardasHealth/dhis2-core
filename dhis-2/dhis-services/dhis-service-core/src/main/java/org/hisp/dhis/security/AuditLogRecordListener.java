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

/** Canonical AE-004/005 collection for central audit-table repository operations. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogRecordListener implements ApplicationListener<AuditLogOperationEvent> {
  private final ApplicationContext applicationContext;
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper objectMapper;

  @Override
  public boolean supportsAsyncExecution() {
    return false;
  }

  @Override
  public void onApplicationEvent(AuditLogOperationEvent event) {
    if (event.getSource() != applicationContext) return;
    boolean logEnabled = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
    boolean databaseEnabled = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
    if (!logEnabled && !databaseEnabled) return;
    String eventId = event.getOperation().isDeletion() ? "AE-005" : "AE-004";
    String recordId = UUID.randomUUID().toString();
    Instant occurredAt = Instant.ofEpochMilli(event.getTimestamp());
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("eventId", eventId);
    fields.put("recordId", recordId);
    fields.put("occurredAt", occurredAt.toString());
    fields.put("actor", event.getActor());
    fields.put("target", "AUDIT_DATABASE");
    fields.put("operation", event.getOperation().name());
    fields.put("outcome", event.getOutcome().name());
    fields.put(
        "actorSource",
        event.getActor().isEmpty() && event.getSubjectUid() == null
            ? "UNKNOWN"
            : "PRINCIPAL_SNAPSHOT");
    if (event.getAffectedRows() >= 0) {
      if (event.getOutcome() == AuditLogOperationEvent.Outcome.ROLLED_BACK) {
        fields.put("attemptedRows", event.getAffectedRows());
        fields.put("affectedRows", 0);
      } else if (event.getOutcome() == AuditLogOperationEvent.Outcome.UNKNOWN) {
        fields.put("attemptedRows", event.getAffectedRows());
      } else fields.put("affectedRows", event.getAffectedRows());
    }
    if (event.getSubjectUid() != null && !event.getSubjectUid().isBlank())
      fields.put("subjectUid", event.getSubjectUid());
    String payload;
    try {
      payload = objectMapper.writeValueAsString(fields);
    } catch (JsonProcessingException e) {
      log.error("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId={} action=FAIL_EVENT", eventId);
      throw new IllegalStateException("Unable to serialize audit management record");
    }
    if (logEnabled) log.info("SECURITY_AUDIT_RECORD {}", payload);
    if (databaseEnabled) {
      AuditAttributes attributes = new AuditAttributes();
      attributes.put("eventId", eventId);
      attributes.put("recordId", recordId);
      attributes.put("operation", event.getOperation().name());
      attributes.put("outcome", event.getOutcome().name());
      Audit audit =
          Audit.builder()
              .auditScope(AuditScope.API)
              .auditType(AuditType.SECURITY)
              .createdAt(LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
              .createdBy(event.getActor().replace(String.valueOf((char) 0), "\\u0000"))
              .klass(AuditLogRecordListener.class.getName())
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
        throw new IllegalStateException("Unable to persist audit management record");
      }
    }
  }
}
