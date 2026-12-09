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
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Canonical AE-023 permission-field update requests with separate enclosing completion. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SharingPermissionAuditListener
    implements ApplicationListener<SharingPermissionUpdateEvent> {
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
  public void onApplicationEvent(SharingPermissionUpdateEvent event) {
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
      SharingPermissionUpdateEvent event,
      String outcome,
      boolean observed,
      boolean readOnly,
      boolean logEnabled,
      boolean databaseEnabled) {
    try {
      record(event, outcome, observed, readOnly, logEnabled, databaseEnabled);
    } catch (RuntimeException e) {
      log.error(
          "SHARING_PERMISSION_AUDIT_OBSERVER_FAILURE eventId=AE-023 action=RECORD_NOT_CONFIRMED");
    }
  }

  private void record(
      SharingPermissionUpdateEvent event,
      String outcome,
      boolean observed,
      boolean readOnly,
      boolean logEnabled,
      boolean databaseEnabled) {
    String eventId = "AE-023";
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
    String operation =
        event.isSqlGroupGrantRemoval()
            ? "SQL_GROUP_GRANT_REMOVAL"
            : "SHARING_PERMISSION_UPDATE_REQUEST";
    String stateScope =
        event.isSqlGroupGrantRemoval()
            ? "SQL_UPDATE_RETURNED_UID"
            : "PRE_ENTITY_UPDATE_PERMISSION_FIELDS";
    fields.put("operation", operation);
    fields.put("stateScope", stateScope);
    if (event.getSubjectType() != null) fields.put("subjectType", event.getSubjectType());
    if (event.isSqlGroupGrantRemoval()) {
      fields.put("removedGroupGrantCount", 1);
    } else {
      var delta = event.getDelta();
      fields.put("ownerChanged", delta.ownerChanged());
      fields.put("publicAccessChanged", delta.publicAccessChanged());
      fields.put("userAccessChanged", delta.usersChanged());
      fields.put("userGroupAccessChanged", delta.groupsChanged());
      fields.put("previousUserGrantCount", delta.previousUserCount());
      fields.put("newUserGrantCount", delta.newUserCount());
      fields.put("previousGroupGrantCount", delta.previousGroupCount());
      fields.put("newGroupGrantCount", delta.newGroupCount());
    }
    boolean knownActor = event.getActorUid() != null && !event.getActorUid().isBlank();
    fields.put(
        "actorSource", knownActor ? "NATIVE_THREAD_UID_SNAPSHOT" : "UNRESOLVED_NATIVE_THREAD");
    if (knownActor) fields.put("actorUid", event.getActorUid());
    fields.put(
        "targetSource",
        knownTarget ? "SHAREABLE_OBJECT_METADATA_UID" : "UNRESOLVED_SHAREABLE_OBJECT_METADATA_UID");
    if (knownTarget) fields.put("subjectUid", event.getSubjectUid());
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
      if (knownTarget) attributes.put("subjectUid", event.getSubjectUid());
      Audit audit =
          Audit.builder()
              .auditScope(AuditScope.API)
              .auditType(AuditType.SECURITY)
              .createdAt(LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
              .createdBy("SYSTEM")
              .klass(SharingPermissionAuditListener.class.getName())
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
