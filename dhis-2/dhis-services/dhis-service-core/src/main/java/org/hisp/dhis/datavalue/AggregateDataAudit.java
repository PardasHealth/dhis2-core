/*
 * Copyright (c) 2004-2025, University of Oslo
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
package org.hisp.dhis.datavalue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hisp.dhis.audit.Audit;
import org.hisp.dhis.audit.AuditAttributes;
import org.hisp.dhis.audit.AuditScope;
import org.hisp.dhis.audit.AuditType;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.SecurityAuditPersistence;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** FAU_GEN.1.1-AC-040. Affected rows can include previously soft-deleted values. */
@Component
@RequiredArgsConstructor
@Slf4j
public class AggregateDataAudit {
  // FAU_GEN.1.1-AC-041, FAU_GEN.1.1-AC-042, FAU_GEN.1.1-AC-043.
  public enum Operation {
    CREATE("AE-038"),
    UPDATE("AE-039"),
    SOFT_DELETE("AE-040"),
    READ("AE-041"),
    STREAM_READ("AE-041"),
    APPROVE("AE-042"),
    ACCEPT("AE-042"),
    UNAPPROVE("AE-043"),
    UNACCEPT("AE-043"),
    IMPORT("AE-044"),
    EXPORT("AE-045");

    private final String code;

    Operation(String code) {
      this.code = code;
    }
  }

  public record Activity(Operation operation, String actor, int affected) {}

  private final DhisConfigurationProvider config;
  private final ObjectMapper mapper;
  private final SecurityAuditPersistence persistence;

  @TransactionalEventListener
  public void onActivity(Activity event) {
    if (event.affected() <= 0) return;
    boolean read = event.operation() == Operation.READ || event.operation() == Operation.STREAM_READ;
    write(event, read ? "OBSERVED" : "COMMITTED", false);
  }

  // FAU_GEN.1.1-AC-044 and FAU_GEN.1.1-AC-045. Pipeline outcomes, not row commits.
  void recordImport(org.hisp.dhis.dxf2.importsummary.ImportStatus status, boolean dryRun) {
    write(new Activity(Operation.IMPORT, actor(), 0), status.name(), dryRun);
  }

  void recordExport() {
    write(new Activity(Operation.EXPORT, actor(), 0), "WRITTEN", false);
  }

  private static String actor() {
    return org.hisp.dhis.user.CurrentUserUtil.hasCurrentUser()
        ? org.hisp.dhis.user.CurrentUserUtil.getCurrentUsername() : "";
  }

  private void write(Activity event, String outcome, boolean dryRun) {
    try {
      boolean logs = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
      boolean database = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
      if (!logs && !database) return;
      var fields = new AuditAttributes();
      String id = UUID.randomUUID().toString();
      Instant now = Instant.now();
      fields.put("recordId", id);
      fields.put("eventId", event.operation().code);
      fields.put("occurredAt", now.toString());
      fields.put("operation", event.operation().name());
      fields.put("target", switch (event.operation()) {
        case CREATE, UPDATE, READ, STREAM_READ, SOFT_DELETE -> "AGGREGATE_DATA_VALUE";
        case IMPORT, EXPORT -> "DATA_VALUE_SET";
        default -> "DATA_APPROVAL";
      });
      fields.put("actor", event.actor());
      fields.put("outcome", outcome);
      if (event.operation() == Operation.IMPORT) fields.put("dryRun", dryRun);
      if (event.affected() > 0 && event.operation() != Operation.STREAM_READ) {
        fields.put(event.operation() == Operation.READ ? "readRows" : "affectedRows", event.affected());
      }
      String payload = mapper.writeValueAsString(fields);
      if (logs) log.info("SECURITY_AUDIT_RECORD {}", payload);
      if (database) {
        persistence.persist(
            Audit.builder()
                .auditType(AuditType.SECURITY)
                .auditScope(AuditScope.AGGREGATE)
                .createdBy(event.actor())
                .createdAt(LocalDateTime.ofInstant(now, ZoneOffset.UTC))
                .klass(AggregateDataAudit.class.getName())
                .uid(id)
                .code(event.operation().code)
                .attributes(fields)
                .data(payload)
                .build());
      }
    } catch (RuntimeException | JsonProcessingException e) {
      log.error("AGGREGATE_AUDIT_FAILURE eventId={} action=RECORD_NOT_CONFIRMED", event.operation().code);
    }
  }
}
