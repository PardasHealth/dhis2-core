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
package org.hisp.dhis.audit;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** FAU_SAR.1.1-AC-001, FAU_SAR.1.2-AC-001, FAU_SAR.2.1-AC-001, FAU_SAR.3.1-AC-001. */
@Service
@RequiredArgsConstructor
public class SecurityAuditReview {
  private static final Set<String> EVENTS = IntStream.rangeClosed(1, 62)
      .mapToObj(i -> String.format(Locale.ROOT, "AE-%03d", i)).collect(Collectors.toUnmodifiableSet());

  private final AuditService service;
  private final ObjectMapper mapper;

  public record Entry(
      @JsonProperty long id, @JsonProperty String event, @JsonProperty Instant time,
      @JsonProperty String recorder, @JsonProperty String actorUid, @JsonProperty String subjectUid,
      @JsonProperty String operation, @JsonProperty String outcome, @JsonProperty String recordId) {}

  public List<Entry> read(String event, String recorder, Instant from, Instant until,
      Long beforeId, int limit) {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken
        || auth.getAuthorities().stream().noneMatch(a -> "ALL".equals(a.getAuthority()))) {
      throw new AccessDeniedException("Security audit review requires administrator authority");
    }
    if ((event != null && !EVENTS.contains(event))
        || (until != null && (from == null || !from.isBefore(until)))) {
      throw new IllegalArgumentException("Invalid audit review filter");
    }
    var query = AuditQuery.builder()
        .auditType(Set.of(AuditType.SECURITY))
        .code(event == null ? EVENTS : Set.of(event))
        .reviewPage(new AuditQuery.ReviewPage(beforeId, limit, recorder));
    if (from != null) {
      query.range(AuditQuery.range(utc(from), until == null ? null : utc(until)));
    }
    return service.getAudits(query.build()).stream().map(this::project).toList();
  }

  private static LocalDateTime utc(Instant time) {
    if (time.isBefore(Instant.EPOCH) || time.isAfter(Instant.ofEpochMilli(253402300799999L))) {
      throw new IllegalArgumentException("Invalid review date");
    }
    return LocalDateTime.ofInstant(time, ZoneOffset.UTC);
  }

  private Entry project(Audit row) {
    JsonNode fields = mapper.getNodeFactory().missingNode();
    if (row.getData() != null) {
      try {
        fields = mapper.readTree(row.getData());
      } catch (JsonProcessingException ignored) {
        // Retain the verified row header without exposing malformed historical payloads.
      }
    }
    return new Entry(row.getId(), row.getCode(), row.getCreatedAt().toInstant(ZoneOffset.UTC),
        row.getCreatedBy(), text(fields, "actorUid"), text(fields, "subjectUid"),
        text(fields, "operation"), text(fields, "outcome"), row.getUid());
  }

  private static String text(JsonNode fields, String key) {
    var value = fields.path(key);
    return value.isTextual() ? value.textValue() : null;
  }
}
