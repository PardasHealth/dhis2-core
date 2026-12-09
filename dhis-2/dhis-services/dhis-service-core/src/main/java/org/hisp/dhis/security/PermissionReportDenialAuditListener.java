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
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** AE-024 permission-report denial observations; the denial is not an accepted mutation. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionReportDenialAuditListener
    implements ApplicationListener<PermissionReportDenialEvent> {
  private final ApplicationContext applicationContext;
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper objectMapper;

  @Override
  public boolean supportsAsyncExecution() {
    return false;
  }

  @Override
  public void onApplicationEvent(PermissionReportDenialEvent event) {
    if (event.getSource() != applicationContext) return;
    try {
      record(event);
    } catch (RuntimeException e) {
      log.error(
          "PERMISSION_REPORT_DENIAL_AUDIT_FAILURE eventId=AE-024 action=RECORD_NOT_CONFIRMED");
    }
  }

  private void record(PermissionReportDenialEvent event) {
    boolean logEnabled = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
    boolean databaseEnabled = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
    if (!logEnabled && !databaseEnabled) return;
    String recordId = UUID.randomUUID().toString();
    Instant occurredAt = Instant.ofEpochMilli(event.getTimestamp());
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("eventId", "AE-024");
    fields.put("recordId", recordId);
    fields.put("occurredAt", occurredAt.toString());
    fields.put("actor", "SYSTEM");
    fields.put("initiatorVerified", false);
    fields.put("operation", "ACCESS_DENIED");
    fields.put("outcome", "DENIED");
    fields.put("denialKind", event.getKind().name());
    fields.put("observationScope", "PERMISSION_ERROR_REPORT");
    fields.put("completionScope", "DENIAL_OBSERVATION");
    fields.put(
        "transactionObserved", TransactionSynchronizationManager.isActualTransactionActive());
    fields.put(
        "transactionReadOnly", TransactionSynchronizationManager.isCurrentTransactionReadOnly());
    boolean knownActor = event.getActorUid() != null && !event.getActorUid().isBlank();
    fields.put(
        "actorSource", knownActor ? "NATIVE_THREAD_UID_SNAPSHOT" : "UNRESOLVED_NATIVE_THREAD");
    if (knownActor) fields.put("actorUid", event.getActorUid());
    fields.put("permissionErrorCode", event.getKind().getPermissionErrorCode());
    boolean knownEvaluation = event.getEvaluatedUid() != null && !event.getEvaluatedUid().isBlank();
    fields.put(
        "evaluationSource",
        knownEvaluation
            ? "NATIVE_PERMISSION_CHECK_ARGUMENT"
            : "UNRESOLVED_PERMISSION_CHECK_ARGUMENT");
    if (knownEvaluation) fields.put("evaluatedUid", event.getEvaluatedUid());
    String payload;
    try {
      payload = objectMapper.writeValueAsString(fields);
    } catch (JsonProcessingException e) {
      log.error("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId=AE-024 action=RECORD_NOT_CONFIRMED");
      return;
    }
    if (logEnabled) log.info("SECURITY_AUDIT_RECORD {}", payload);
    if (databaseEnabled) {
      AuditAttributes attributes = new AuditAttributes();
      attributes.put("eventId", "AE-024");
      attributes.put("recordId", recordId);
      attributes.put("outcome", "DENIED");
      attributes.put("operation", "ACCESS_DENIED");
      attributes.put("denialKind", event.getKind().name());
      attributes.put("permissionErrorCode", event.getKind().getPermissionErrorCode());
      attributes.put("observationScope", "PERMISSION_ERROR_REPORT");
      Audit audit =
          Audit.builder()
              .auditScope(AuditScope.API)
              .auditType(AuditType.SECURITY)
              .createdAt(LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
              .createdBy("SYSTEM")
              .klass(PermissionReportDenialAuditListener.class.getName())
              .uid(recordId)
              .code("AE-024")
              .attributes(attributes)
              .data(payload)
              .build();
      try {
        persistence.persist(audit);
      } catch (RuntimeException e) {
        log.error(
            "SECURITY_AUDIT_STORAGE_FAILURE eventId=AE-024 recordId={} action=RECORD_NOT_CONFIRMED",
            recordId);
      }
    }
  }
}
