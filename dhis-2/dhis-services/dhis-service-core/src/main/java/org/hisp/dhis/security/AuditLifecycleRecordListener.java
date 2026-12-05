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
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hisp.dhis.artemis.audit.AuditContextLifecycleEvent;
import org.hisp.dhis.audit.Audit;
import org.hisp.dhis.audit.AuditAttributes;
import org.hisp.dhis.audit.AuditScope;
import org.hisp.dhis.audit.AuditType;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/** Canonical AE-001/002 collection for the existing audit-context lifecycle boundaries. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLifecycleRecordListener
    implements ApplicationListener<AuditContextLifecycleEvent> {
  private final ApplicationContext applicationContext;
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper objectMapper;

  @Override
  public boolean supportsAsyncExecution() {
    // Lifecycle records must finish before the context can dismantle their resources.
    return false;
  }

  @Override
  public void onApplicationEvent(AuditContextLifecycleEvent event) {
    if (event.getSource() != applicationContext) return;
    boolean logEnabled = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
    boolean databaseEnabled = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
    if (!logEnabled && !databaseEnabled) return;
    String eventId = event.isStarting() ? "AE-001" : "AE-002";
    String recordId = UUID.randomUUID().toString();
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("eventId", eventId);
    fields.put("recordId", recordId);
    fields.put("contextInstanceId", event.getContextInstanceId().toString());
    fields.put("occurredAt", event.getOccurredAt().toString());
    fields.put("actor", "SYSTEM");
    fields.put("facility", "APPLICATION_AUDIT_CONTEXT");
    fields.put("boundary", event.getBoundary());
    fields.put("outcome", event.getOutcome());
    String payload;
    try {
      payload = objectMapper.writeValueAsString(fields);
    } catch (JsonProcessingException e) {
      log.error("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId={} action=FAIL_EVENT", eventId);
      throw new IllegalStateException("Unable to serialize audit lifecycle record");
    }
    if (logEnabled) log.info("SECURITY_AUDIT_RECORD {}", payload);
    if (databaseEnabled) {
      AuditAttributes attributes = new AuditAttributes();
      attributes.put("eventId", eventId);
      attributes.put("recordId", recordId);
      attributes.put("contextInstanceId", event.getContextInstanceId().toString());
      attributes.put("outcome", event.getOutcome());
      Audit audit =
          Audit.builder()
              .auditScope(AuditScope.API)
              .auditType(AuditType.SECURITY)
              .createdAt(LocalDateTime.ofInstant(event.getOccurredAt(), ZoneOffset.UTC))
              .createdBy("SYSTEM")
              .klass(AuditLifecycleRecordListener.class.getName())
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
        throw new IllegalStateException("Unable to persist audit lifecycle record");
      }
    }
  }
}
