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
import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.*;
import org.hibernate.internal.SessionFactoryImpl;
import org.hibernate.persister.entity.EntityPersister;
import org.hisp.dhis.audit.*;
import org.hisp.dhis.common.IdentifiableObject;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.user.UserDetails;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.hisp.dhis.dataelement.DataElement;
import org.hisp.dhis.organisationunit.OrganisationUnit;
import org.hisp.dhis.dataset.DataSet;
import org.hisp.dhis.program.Program;
import org.hisp.dhis.program.ProgramStage;
import org.hisp.dhis.indicator.Indicator;
import org.hisp.dhis.dashboard.Dashboard;
import org.hisp.dhis.validation.ValidationRule;

@Slf4j
@Component
@RequiredArgsConstructor
public class MetadataChangeAudit implements PostCommitInsertEventListener,
    PostCommitUpdateEventListener, PostCommitDeleteEventListener {
  private final EntityManagerFactory factory;
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper mapper;

  // FAU_GEN.1.1-AC-046, FAU_GEN.1.1-AC-047, FAU_GEN.1.1-AC-048, FAU_GEN.1.1-AC-049,
  // FAU_GEN.1.1-AC-050, FAU_GEN.1.1-AC-051, FAU_GEN.1.1-AC-052.
  // FAU_GEN.1.2-AC-001, FAU_GEN.2.1-AC-001.
  private static final Map<Class<?>, String> CODES = Map.of(
      DataElement.class, "AE-046",
      OrganisationUnit.class, "AE-047",
      DataSet.class, "AE-048",
      Program.class, "AE-049",
      ProgramStage.class, "AE-049",
      Indicator.class, "AE-050",
      Dashboard.class, "AE-051",
      ValidationRule.class, "AE-052");

  @PostConstruct
  public void register() {
    var registry = factory.unwrap(SessionFactoryImpl.class).getServiceRegistry()
        .getService(EventListenerRegistry.class);
    append(registry, EventType.POST_COMMIT_INSERT, this);
    append(registry, EventType.POST_COMMIT_UPDATE, this);
    append(registry, EventType.POST_COMMIT_DELETE, this);
  }

  private <T> void append(EventListenerRegistry registry, EventType<T> type, T listener) {
    var group = registry.getEventListenerGroup(type);
    for (var existing : group.listeners()) {
      if (existing instanceof MetadataChangeAudit) return;
    }
    group.appendListener(listener);
  }

  @Override
  public boolean requiresPostCommitHanding(EntityPersister persister) {
    Class<?> type = persister.getMappedClass();
    return type != null && CODES.containsKey(type);
  }

  @Override
  public void onPostInsert(PostInsertEvent event) {
    record(event.getPersister(), event.getEntity(), "CREATE", "COMMITTED");
  }

  @Override
  public void onPostInsertCommitFailed(PostInsertEvent event) {
    record(event.getPersister(), event.getEntity(), "CREATE", "COMMIT_NOT_CONFIRMED");
  }

  @Override
  public void onPostUpdate(PostUpdateEvent event) {
    record(event.getPersister(), event.getEntity(), "UPDATE", "COMMITTED");
  }

  @Override
  public void onPostUpdateCommitFailed(PostUpdateEvent event) {
    record(event.getPersister(), event.getEntity(), "UPDATE", "COMMIT_NOT_CONFIRMED");
  }

  @Override
  public void onPostDelete(PostDeleteEvent event) {
    record(event.getPersister(), event.getEntity(), "DELETE", "COMMITTED");
  }

  @Override
  public void onPostDeleteCommitFailed(PostDeleteEvent event) {
    record(event.getPersister(), event.getEntity(), "DELETE", "COMMIT_NOT_CONFIRMED");
  }

  private void record(EntityPersister persister, Object entity, String action, String outcome) {
    try {
      Class<?> type = persister.getMappedClass();
      if (type == null || !(entity instanceof IdentifiableObject target)) return;
      String code = CODES.get(type);
      if (code == null || !type.isInstance(entity)) return;
      if ((type == Program.class || type == ProgramStage.class || type == ValidationRule.class)
          && !action.equals("UPDATE")) return;

      write(code, type.getSimpleName(), target.getUid(), action, outcome);
    } catch (RuntimeException e) {
      log.error("METADATA_AUDIT_FAILURE action=RECORD_NOT_CONFIRMED");
    }
  }

  // FAU_GEN.1.1-AC-053. The import summary precedes final transaction completion.
  public void importReported(org.hisp.dhis.feedback.Status status) {
    write("AE-053", "METADATA", null, "IMPORT", "REPORTED_" + status.name());
  }

  public void exportWritten() {
    write("AE-053", "METADATA", null, "EXPORT", "WRITTEN");
  }

  private void write(String code, String type, String subject, String action, String outcome) {
    try {
      boolean logs = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
      boolean database = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
      if (!logs && !database) return;

      var auth = SecurityContextHolder.getContext().getAuthentication();
      String uid = auth != null && auth.isAuthenticated()
          && !(auth instanceof AnonymousAuthenticationToken)
          && auth.getPrincipal() instanceof UserDetails caller ? caller.getUid() : null;
      var fields = new AuditAttributes();
      String id = UUID.randomUUID().toString();
      Instant now = Instant.now();
      fields.put("recordId", id);
      fields.put("eventId", code);
      fields.put("occurredAt", now.toString());
      fields.put("operation", action);
      fields.put("target", type);
      if (subject != null) fields.put("subjectUid", subject);
      fields.put("outcome", outcome);
      fields.put("actor", "SYSTEM");
      fields.put("initiatorVerified", false);
      if (uid != null && !uid.isBlank()) {
        fields.put("actorUid", uid);
        fields.put("actorSource", "NATIVE_THREAD_UID_SNAPSHOT");
      } else {
        fields.put("actorSource", "UNRESOLVED_NATIVE_THREAD");
      }
      String payload = mapper.writeValueAsString(fields);
      if (logs) log.info("SECURITY_AUDIT_RECORD {}", payload);
      if (database) {
        persistence.persist(
            Audit.builder()
                .auditType(AuditType.SECURITY)
                .auditScope(AuditScope.METADATA)
                .createdBy("SYSTEM")
                .createdAt(LocalDateTime.ofInstant(now, ZoneOffset.UTC))
                .klass(MetadataChangeAudit.class.getName())
                .uid(id)
                .code(code)
                .attributes(fields)
                .data(payload)
                .build());
      }
    } catch (RuntimeException | JsonProcessingException e) {
      log.error("METADATA_AUDIT_FAILURE action=RECORD_NOT_CONFIRMED");
    }
  }
}
