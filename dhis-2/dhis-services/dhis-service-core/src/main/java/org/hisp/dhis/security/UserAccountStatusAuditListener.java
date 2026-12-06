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

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.PostCommitUpdateEventListener;
import org.hibernate.event.spi.PostUpdateEvent;
import org.hibernate.internal.SessionFactoryImpl;
import org.hibernate.persister.entity.EntityPersister;
import org.hisp.dhis.audit.*;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.user.User;
import org.hisp.dhis.user.UserDetails;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** AE-019 observations from Hibernate update-action snapshots, with no profile serialization. */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserAccountStatusAuditListener implements PostCommitUpdateEventListener {
  private final EntityManagerFactory entityManagerFactory;
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper objectMapper;

  @PostConstruct
  public void register() {
    var factory = entityManagerFactory.unwrap(SessionFactoryImpl.class);
    var registry = factory.getServiceRegistry().getService(EventListenerRegistry.class);
    var group = registry.getEventListenerGroup(EventType.POST_COMMIT_UPDATE);
    for (var existing : group.listeners()) {
      if (existing instanceof UserAccountStatusAuditListener) return;
    }
    group.appendListener(this);
  }

  @Override
  public boolean requiresPostCommitHanding(EntityPersister persister) {
    Class<?> mapped = persister.getMappedClass();
    return mapped != null && User.class.isAssignableFrom(mapped);
  }

  @Override
  public void onPostUpdate(PostUpdateEvent event) {
    observe(event, "COMMITTED");
  }

  @Override
  public void onPostUpdateCommitFailed(PostUpdateEvent event) {
    observe(event, "COMMIT_NOT_CONFIRMED");
  }

  private void observe(PostUpdateEvent event, String outcome) {
    // Completion is irreversible here. An observer must not turn a committed account update
    // into an apparent application failure or leak provider/codec details through Hibernate.
    try {
      if (!(event.getEntity() instanceof User user)) return;
      boolean logEnabled = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
      boolean databaseEnabled = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
      if (!logEnabled && !databaseEnabled) return;
      String[] properties = event.getPersister().getPropertyNames();
      int disabledIndex = Arrays.asList(properties).indexOf("disabled");
      int[] dirty = event.getDirtyProperties();
      if (disabledIndex < 0 || dirty == null) {
        snapshotUnavailable();
        return;
      }
      if (Arrays.stream(dirty).noneMatch(i -> i == disabledIndex)) return;
      Object[] oldState = event.getOldState();
      Object[] state = event.getState();
      if (oldState == null
          || state == null
          || oldState.length <= disabledIndex
          || state.length <= disabledIndex
          || !(oldState[disabledIndex] instanceof Boolean previous)
          || !(state[disabledIndex] instanceof Boolean requested)) {
        snapshotUnavailable();
        return;
      }
      if (previous.equals(requested)) return;
      record(user.getUid(), actorUid(), previous, requested, outcome, logEnabled, databaseEnabled);
    } catch (RuntimeException e) {
      log.error("ACCOUNT_STATUS_AUDIT_OBSERVER_FAILURE eventId=AE-019 action=RECORD_NOT_CONFIRMED");
    }
  }

  private void snapshotUnavailable() {
    log.warn("ACCOUNT_STATUS_AUDIT_SNAPSHOT_UNAVAILABLE eventId=AE-019 action=CHANGE_NOT_INFERRED");
  }

  private String actorUid() {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) return null;
    return authentication.getPrincipal() instanceof UserDetails caller ? caller.getUid() : null;
  }

  private void record(
      String subjectUid,
      String actorUid,
      boolean previous,
      boolean requested,
      String outcome,
      boolean logEnabled,
      boolean databaseEnabled) {
    String recordId = UUID.randomUUID().toString();
    Instant occurredAt = Instant.now();
    boolean knownTarget = subjectUid != null && !subjectUid.isBlank();
    boolean knownActor = actorUid != null && !actorUid.isBlank();
    String operation = requested ? "DISABLE_UPDATE" : "ENABLE_UPDATE";
    var fields = new LinkedHashMap<String, Object>();
    fields.put("eventId", "AE-019");
    fields.put("recordId", recordId);
    fields.put("occurredAt", occurredAt.toString());
    fields.put("actor", "SYSTEM");
    fields.put("initiatorVerified", false);
    fields.put(
        "actorSource", knownActor ? "NATIVE_THREAD_UID_SNAPSHOT" : "UNRESOLVED_NATIVE_THREAD");
    if (knownActor) fields.put("actorUid", actorUid);
    fields.put(
        "targetSource", knownTarget ? "ACCOUNT_METADATA_UID" : "UNRESOLVED_ACCOUNT_METADATA_UID");
    if (knownTarget) fields.put("subjectUid", subjectUid);
    fields.put("operation", operation);
    fields.put("previousDisabled", previous);
    fields.put("newDisabled", requested);
    fields.put("outcome", outcome);
    fields.put("completionScope", "HIBERNATE_UPDATE_COMPLETION");
    fields.put("stateScope", "HIBERNATE_ACTION_SNAPSHOTS");
    String payload;
    try {
      payload = objectMapper.writeValueAsString(fields);
    } catch (Exception e) {
      log.error("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId=AE-019 action=RECORD_NOT_CONFIRMED");
      return;
    }
    if (logEnabled) log.info("SECURITY_AUDIT_RECORD {}", payload);
    if (databaseEnabled) {
      var attributes = new AuditAttributes();
      attributes.put("eventId", "AE-019");
      attributes.put("recordId", recordId);
      attributes.put("operation", operation);
      attributes.put("outcome", outcome);
      if (knownTarget) attributes.put("subjectUid", subjectUid);
      var audit =
          Audit.builder()
              .auditScope(AuditScope.API)
              .auditType(AuditType.SECURITY)
              .createdAt(LocalDateTime.ofInstant(occurredAt, ZoneOffset.UTC))
              .createdBy("SYSTEM")
              .klass(UserAccountStatusAuditListener.class.getName())
              .uid(recordId)
              .code("AE-019")
              .attributes(attributes)
              .data(payload)
              .build();
      try {
        persistence.persist(audit);
      } catch (RuntimeException e) {
        log.error(
            "SECURITY_AUDIT_STORAGE_FAILURE eventId=AE-019 recordId={} action=RECORD_NOT_CONFIRMED",
            recordId);
      }
    }
  }
}
