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
package org.hisp.dhis.tracker.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hisp.dhis.audit.*;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.security.SecurityAuditPersistence;
import org.springframework.stereotype.Component;

/** FAU_GEN.1.1-AC-027, FAU_GEN.1.1-AC-028, FAU_GEN.1.1-AC-029. */
@Slf4j
@Component
@RequiredArgsConstructor
class TrackerAccessAudit {
  private final DhisConfigurationProvider config;
  private final ObjectMapper mapper;
  private final SecurityAuditPersistence persistence;

  void record(AuditOperationType type, String username, int batchSize) {
    if (type == null) return;
    String eventId =
        switch (type) {
          case DELETE -> "AE-027";
          case READ -> "AE-028";
          case SEARCH -> "AE-029";
          default -> null;
        };
    if (eventId == null) return;

    try {
      boolean logs = config.isEnabled(ConfigurationKey.AUDIT_LOGGER);
      boolean database = config.isEnabled(ConfigurationKey.AUDIT_DATABASE);
      if (!logs && !database) return;

      String id = UUID.randomUUID().toString();
      Instant now = Instant.now();
      AuditAttributes fields = new AuditAttributes();
      fields.put("eventId", eventId);
      fields.put("recordId", id);
      fields.put("occurredAt", now.toString());
      fields.put("actor", username);
      fields.put("actorSource", "TRACKER_CALLER_USERNAME");
      fields.put("operation", type.name());
      fields.put("target", "TRACKED_ENTITY");
      fields.put("batchSize", batchSize);
      // The delete hook runs before mutation. Never assert a successful delete or export.
      fields.put("outcome", type == AuditOperationType.DELETE ? "REQUESTED" : "OBSERVED");
      String payload = mapper.writeValueAsString(fields);
      if (logs) log.info("SECURITY_AUDIT_RECORD {}", payload);
      if (database) {
        persistence.persist(
            Audit.builder()
                .auditType(AuditType.SECURITY)
                .auditScope(AuditScope.TRACKER)
                .createdBy(username)
                .createdAt(LocalDateTime.ofInstant(now, ZoneOffset.UTC))
                .klass(TrackerAccessAudit.class.getName())
                .uid(id)
                .code(eventId)
                .attributes(fields)
                .data(payload)
                .build());
      }
    } catch (JsonProcessingException | RuntimeException e) {
      log.error("TRACKER_ACCESS_AUDIT_FAILURE eventId={} action=RECORD_NOT_CONFIRMED", eventId);
    }
  }
}
