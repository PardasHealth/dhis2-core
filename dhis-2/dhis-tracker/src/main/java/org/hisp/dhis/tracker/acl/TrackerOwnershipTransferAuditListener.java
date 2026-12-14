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
package org.hisp.dhis.tracker.acl;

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
import org.hisp.dhis.security.SecurityAuditPersistence;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Canonical explicit ownership-transfer requests with separate enclosing completion. */
@Slf4j
@Component
@RequiredArgsConstructor
public class TrackerOwnershipTransferAuditListener
    implements ApplicationListener<TrackerOwnershipTransferEvent> {
  private final ApplicationContext applicationContext;
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper objectMapper;

  @Override
  public boolean supportsAsyncExecution() {
    // Register the completion callback while the publishing transaction is still active.
    return false;
  }

  @Override
  public void onApplicationEvent(TrackerOwnershipTransferEvent event) {
    if (event.getSource() != applicationContext) return;
    boolean logEnabled = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
    boolean databaseEnabled = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
    if (!logEnabled && !databaseEnabled) return;
    boolean observed =
        TransactionSynchronizationManager.isSynchronizationActive()
            && TransactionSynchronizationManager.isActualTransactionActive();
    if (observed) {
      boolean readOnly = TransactionSynchronizationManager.isCurrentTransactionReadOnly();
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            private volatile boolean savepointRollbackObserved;

            @Override
            public void savepointRollback(Object savepoint) {
              // A savepoint rollback can undo this projected update even when the enclosing
              // transaction
              // commits.
              savepointRollbackObserved = true;
            }

            @Override
            public void afterCompletion(int status) {
              String outcome =
                  status == STATUS_COMMITTED
                      ? savepointRollbackObserved
                          ? "SAVEPOINT_ROLLBACK_OBSERVED"
                          : readOnly ? "COMMITTED_READ_ONLY_CONTEXT" : "COMMITTED"
                      : status == STATUS_ROLLED_BACK ? "ROLLED_BACK" : "COMPLETION_UNKNOWN";
              recordSafely(event, outcome, true, readOnly, logEnabled, databaseEnabled);
            }
          });
    } else {
      recordSafely(event, "TRANSACTION_UNVERIFIED", false, false, logEnabled, databaseEnabled);
    }
  }

  private void recordSafely(
      TrackerOwnershipTransferEvent event,
      String outcome,
      boolean observed,
      boolean readOnly,
      boolean logEnabled,
      boolean databaseEnabled) {
    try {
      record(event, outcome, observed, readOnly, logEnabled, databaseEnabled);
    } catch (RuntimeException e) {
      log.error(
          "OWNERSHIP_TRANSFER_AUDIT_OBSERVER_FAILURE eventId={} action=RECORD_NOT_CONFIRMED",
          event.isTemporary() ? "AE-035" : "AE-036");
    }
  }

  private void record(
      TrackerOwnershipTransferEvent event,
      String outcome,
      boolean observed,
      boolean readOnly,
      boolean logEnabled,
      boolean databaseEnabled) {
    // FAU_GEN.1.1-AC-035, FAU_GEN.1.2-AC-002 and FAU_GEN.2.1-AC-002.
    String eventId = event.isTemporary() ? "AE-035" : "AE-036";
    String recordId = UUID.randomUUID().toString();
    Instant occurredAt = Instant.now();
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("eventId", eventId);
    fields.put("recordId", recordId);
    fields.put("occurredAt", occurredAt.toString());
    fields.put("stagedAt", Instant.ofEpochMilli(event.getTimestamp()).toString());
    fields.put("actor", "SYSTEM");
    fields.put("initiatorVerified", false);
    String operation =
        event.isTemporary() ? "TEMPORARY_OWNERSHIP_GRANT" : "OWNERSHIP_TRANSFER_REQUEST";
    String stateScope = "EXPLICIT_MANAGER_UPDATE_RETURNED";
    fields.put("operation", operation);
    fields.put("stateScope", stateScope);
    fields.put("trackedEntityUid", event.getTrackedEntityUid());
    fields.put("programUid", event.getProgramUid());
    if (!event.isTemporary()) {
      fields.put("previousOrgUnitUid", event.getPreviousOrgUnitUid());
      fields.put("requestedOrgUnitUid", event.getRequestedOrgUnitUid());
    }
    boolean knownActor = event.getActorUid() != null && !event.getActorUid().isBlank();
    fields.put(
        "actorSource", knownActor ? "NATIVE_THREAD_UID_SNAPSHOT" : "UNRESOLVED_NATIVE_THREAD");
    if (knownActor) fields.put("actorUid", event.getActorUid());
    fields.put("outcome", outcome);
    fields.put("completionScope", observed ? "ENCLOSING_SPRING_TRANSACTION" : "UNVERIFIED");
    fields.put("transactionObserved", observed);
    fields.put("transactionReadOnly", readOnly);
    String payload;
    try {
      payload = objectMapper.writeValueAsString(fields);
    } catch (JsonProcessingException e) {
      log.error(
          "SECURITY_AUDIT_SERIALIZATION_FAILURE eventId={} action=RECORD_NOT_CONFIRMED", eventId);
      return;
    }
    if (logEnabled) log.info("SECURITY_AUDIT_RECORD {}", payload);
    if (databaseEnabled) {
      AuditAttributes attributes = new AuditAttributes();
      attributes.put("eventId", eventId);
      attributes.put("recordId", recordId);
      attributes.put("outcome", outcome);
      attributes.put("operation", operation);
      attributes.put("stateScope", stateScope);
      attributes.put("trackedEntityUid", event.getTrackedEntityUid());
      Audit audit =
          Audit.builder()
              .auditScope(AuditScope.TRACKER)
              .auditType(AuditType.SECURITY)
              .createdAt(LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
              .createdBy("SYSTEM")
              .klass(TrackerOwnershipTransferAuditListener.class.getName())
              .uid(recordId)
              .code(eventId)
              .attributes(attributes)
              .data(payload)
              .build();
      try {
        persistence.persist(audit);
      } catch (RuntimeException e) {
        log.error(
            "SECURITY_AUDIT_STORAGE_FAILURE eventId={} recordId={} action=RECORD_NOT_CONFIRMED",
            eventId,
            recordId);
        return;
      }
    }
  }
}
