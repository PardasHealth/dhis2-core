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
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hisp.dhis.appmanager.AppStatus;
import org.hisp.dhis.audit.*;
import org.hisp.dhis.dxf2.importsummary.ImportStatus;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.feedback.Status;
import org.hisp.dhis.user.UserDetails;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ApplicationContextEvent;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OperationalAudit implements ApplicationListener<ApplicationContextEvent> {
  private final ApplicationContext context;
  private final SecurityAuditPersistence persistence;
  private final DhisConfigurationProvider config;
  private final ObjectMapper mapper;

  // FAU_GEN.1.1-AC-057. Never accept remote addresses, credentials or response text.
  public void push(ImportStatus status) {
    write("AE-057", "DATA_VALUE_PUSH", status == null ? "NO_RESPONSE" : status.name());
  }

  public void pull(Status status) {
    write("AE-057", "METADATA_PULL", status == null ? "NO_REPORT" : status.name());
  }

  // FAU_GEN.1.1-AC-058
  public void installation(AppStatus status) {
    write("AE-058", "APP_INSTALL", status == null ? "UNKNOWN" : status.name());
  }

  public void removal(boolean removed) {
    write("AE-058", "APP_REMOVE", removed ? "REMOVED" : "NOT_REMOVED");
  }

  // FAU_GEN.1.1-AC-012
  public void expiredPasswordChanged(String subjectUid) {
    context.publishEvent(new PasswordRestoreEvent(context, subjectUid,
        PasswordRestoreEvent.Operation.EXPIRED_PASSWORD_CHANGE, subjectUid));
  }

  public void selfPasswordChanged(String subjectUid) {
    context.publishEvent(new PasswordRestoreEvent(context, subjectUid,
        PasswordRestoreEvent.Operation.SELF_PASSWORD_CHANGE, subjectUid));
  }

  public void metadataPasswordChanged(String subjectUid) {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    String actor = auth != null && auth.isAuthenticated()
        && !(auth instanceof AnonymousAuthenticationToken)
        && auth.getPrincipal() instanceof UserDetails caller ? caller.getUid() : null;
    context.publishEvent(new PasswordRestoreEvent(context, subjectUid,
        PasswordRestoreEvent.Operation.METADATA_PASSWORD_CHANGE, actor));
  }

  // FAU_GEN.1.1-AC-062. Exclude rejected credentials and validation messages.
  public void passwordPolicyDenied() {
    write("AE-062", "PASSWORD_POLICY", "DENIED");
  }

  // FAU_GEN.1.1-AC-060. Observe the root application context, not a child or the OS.
  @Override
  public boolean supportsAsyncExecution() {
    return false;
  }

  @Override
  public void onApplicationEvent(ApplicationContextEvent event) {
    if (event.getApplicationContext() != context || context.getParent() != null) return;
    if (event instanceof ContextRefreshedEvent) write("AE-060", "CONTEXT_REFRESHED", "OBSERVED");
    if (event instanceof ContextClosedEvent) write("AE-060", "CONTEXT_CLOSING", "OBSERVED");
  }

  private void write(String code, String action, String outcome) {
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
                .auditScope(AuditScope.API)
                .createdBy("SYSTEM")
                .createdAt(LocalDateTime.ofInstant(now, ZoneOffset.UTC))
                .klass(OperationalAudit.class.getName())
                .uid(id)
                .code(code)
                .attributes(fields)
                .data(payload)
                .build());
      }
    } catch (RuntimeException | JsonProcessingException e) {
      log.error("OPERATIONAL_AUDIT_FAILURE action=RECORD_NOT_CONFIRMED");
    }
  }
}
