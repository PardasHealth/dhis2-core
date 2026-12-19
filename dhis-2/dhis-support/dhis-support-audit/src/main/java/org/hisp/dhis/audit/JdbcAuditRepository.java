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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.hisp.dhis.audit.AuditIntegrityGuard.StoredRecord;
import org.hisp.dhis.user.UserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * @author Morten Olav Hansen <mortenoh@gmail.com>
 */
@Repository
public class JdbcAuditRepository implements AuditRepository, ApplicationEventPublisherAware {
  private ApplicationEventPublisher eventPublisher;

  @Override
  public void setApplicationEventPublisher(ApplicationEventPublisher publisher) {
    this.eventPublisher = publisher;
  }

  private final JdbcTemplate jdbcTemplate;
  private final NamedParameterJdbcTemplate namedJdbcTemplate;

  private final SimpleJdbcInsert auditInsert;
  private final AuditIntegrityGuard integrityGuard;

  private ObjectMapper jsonMapper;

  public JdbcAuditRepository(JdbcTemplate jdbcTemplate, ObjectMapper jsonMapper) {
    this(jdbcTemplate, jsonMapper, new AuditIntegrityGuard(false, null));
  }

  @Autowired
  public JdbcAuditRepository(
      JdbcTemplate jdbcTemplate, ObjectMapper jsonMapper, AuditIntegrityGuard integrityGuard) {
    this.integrityGuard = integrityGuard;
    this.jdbcTemplate = jdbcTemplate;
    this.namedJdbcTemplate = new NamedParameterJdbcTemplate(jdbcTemplate);
    this.jsonMapper = jsonMapper;

    String[] columns =
        integrityGuard.isEnabled()
            ? new String[] {
              "auditId",
              "auditType",
              "auditScope",
              "createdAt",
              "createdBy",
              "klass",
              "uid",
              "code",
              "data",
              "attributes",
              "integrityTag"
            }
            : new String[] {
              "auditType",
              "auditScope",
              "createdAt",
              "createdBy",
              "klass",
              "uid",
              "code",
              "data",
              "attributes"
            };
    this.auditInsert =
        new SimpleJdbcInsert(jdbcTemplate).withTableName("audit").usingColumns(columns);
    if (integrityGuard.isEnabled()) {
      if (!"UTF8".equals(jdbcTemplate.queryForObject("SHOW server_encoding", String.class))) {
        throw new IllegalStateException("Audit integrity requires PostgreSQL UTF8 storage");
      }
    } else {
      auditInsert.usingGeneratedKeyColumns("auditid");
    }
  }

  @Override
  public long save(Audit audit) {
    MapSqlParameterSource parameterSource = buildParameterSource(audit);
    if (integrityGuard.isEnabled()) {
      auditInsert.execute(parameterSource);
      return ((Number) parameterSource.getValue("auditId")).longValue();
    }
    return auditInsert.executeAndReturnKey(parameterSource).longValue();
  }

  @Override
  public void save(List<Audit> audits) {
    List<MapSqlParameterSource> parameterSources = new ArrayList<>();
    audits.forEach(audit -> parameterSources.add(buildParameterSource(audit)));
    auditInsert.executeBatch(parameterSources.toArray(new MapSqlParameterSource[0]));
  }

  @Override
  public void delete(Audit audit) {
    observeDeletion(
        AuditLogOperationEvent.Operation.DELETE_ID,
        () -> jdbcTemplate.update("DELETE FROM audit WHERE auditId=?", audit.getId()));
  }

  @Override
  public void delete(AuditQuery query) {
    observeDeletion(AuditLogOperationEvent.Operation.DELETE_QUERY, () -> deleteMatching(query));
  }

  // FAU_GEN.1.1-AC-005. Validate the same identity and time bounds that reach DELETE.
  private int deleteMatching(AuditQuery query) {
    if (query == null) throw new IllegalArgumentException("Missing audit deletion query");
    if (query.getReviewPage() != null) throw new IllegalArgumentException("Read-only audit query");
    var range = query.getRange();
    Set<String> uids = deletionIdentifiers(query.getUid());
    Set<String> codes = deletionIdentifiers(query.getCode());
    if (range == null
        || range.getFrom() == null
        || range.getTo() == null
        || !range.getFrom().isBefore(range.getTo())
        || (uids.isEmpty() && codes.isEmpty())) {
      throw new IllegalArgumentException(
          "Audit deletion requires a bounded time range and a UID or code filter");
    }
    AuditQuery bounded =
        AuditQuery.builder()
            .range(range)
            .uid(uids)
            .code(codes)
            .auditType(query.getAuditType())
            .auditScope(query.getAuditScope())
            .klass(query.getKlass())
            .auditAttributes(query.getAuditAttributes())
            .build();
    MapSqlParameterSource params = new MapSqlParameterSource();
    return namedJdbcTemplate.update("DELETE FROM audit" + buildQuery(bounded, params), params);
  }

  private static Set<String> deletionIdentifiers(Set<String> identifiers) {
    if (identifiers == null) throw new IllegalArgumentException("Missing audit deletion filters");
    var snapshot = new java.util.HashSet<>(identifiers);
    if (snapshot.stream().anyMatch(id -> id == null || id.isBlank())) {
      throw new IllegalArgumentException("Audit deletion requires nonblank identifiers");
    }
    return snapshot;
  }

  @Override
  public int count(AuditQuery query) {
    return observeRead(
        AuditLogOperationEvent.Operation.COUNT, () -> countRecords(query), value -> value);
  }

  private int countRecords(AuditQuery query) {
    MapSqlParameterSource params = new MapSqlParameterSource();
    String where = buildQuery(query, params);
    if (integrityGuard.isEnabled()) {
      // A count must not silently bypass integrity checks on its matching records.
      int[] count = {0};
      namedJdbcTemplate.query(
          "SELECT * FROM audit" + where,
          params,
          (RowCallbackHandler)
              rs -> {
                verifyStoredRecord(rs);
                count[0] = Math.incrementExact(count[0]);
              });
      return count[0];
    }
    return namedJdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM audit" + where, params, Integer.class);
  }

  @Override
  public List<Audit> query(AuditQuery query) {
    return observeRead(
        AuditLogOperationEvent.Operation.QUERY, () -> queryRecords(query), List::size);
  }

  private List<Audit> queryRecords(AuditQuery query) {
    MapSqlParameterSource params = new MapSqlParameterSource();
    String sql = "SELECT * FROM audit" + buildQuery(query, params);
    if (query.getReviewPage() != null) {
      params.addValue("pageSize", query.getReviewPage().limit());
      sql += " ORDER BY auditId DESC LIMIT :pageSize";
    }
    return namedJdbcTemplate.query(sql, params, this::mapAuditRow);
  }

  private record Caller(String actor, String uid) {}

  private Caller caller() {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null
        && authentication.isAuthenticated()
        && !(authentication instanceof AnonymousAuthenticationToken)
        && authentication.getPrincipal() instanceof UserDetails details) {
      return new Caller(
          details.getUsername() == null ? "" : details.getUsername(), details.getUid());
    }
    return new Caller("", null);
  }

  private <T> T observeRead(
      AuditLogOperationEvent.Operation operation, Supplier<T> action, ToIntFunction<T> affected) {
    if (eventPublisher == null) return action.get();
    Caller caller = caller();
    T result;
    int rows;
    try {
      result = action.get();
      rows = affected.applyAsInt(result);
    } catch (RuntimeException e) {
      publish(operation, AuditLogOperationEvent.Outcome.FAILURE, -1, caller);
      throw e;
    }
    // Publication failure must not be reclassified as a failed SQL operation.
    publish(operation, AuditLogOperationEvent.Outcome.SUCCESS, rows, caller);
    return result;
  }

  private void observeDeletion(AuditLogOperationEvent.Operation operation, IntSupplier action) {
    if (eventPublisher == null) {
      action.getAsInt();
      return;
    }
    Caller caller = caller();
    int rows;
    try {
      rows = action.getAsInt();
    } catch (RuntimeException e) {
      deletionResult(operation, false, -1, caller);
      throw e;
    }
    deletionResult(operation, true, rows, caller);
  }

  private void deletionResult(
      AuditLogOperationEvent.Operation operation, boolean succeeded, int rows, Caller caller) {
    Completion completion = completion();
    if (completion == Completion.DEFERRED) {
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
              AuditLogOperationEvent.Outcome outcome =
                  !succeeded
                      ? AuditLogOperationEvent.Outcome.FAILURE
                      : status == TransactionSynchronization.STATUS_COMMITTED
                          ? AuditLogOperationEvent.Outcome.SUCCESS
                          : status == TransactionSynchronization.STATUS_ROLLED_BACK
                              ? AuditLogOperationEvent.Outcome.ROLLED_BACK
                              : AuditLogOperationEvent.Outcome.UNKNOWN;
              publish(operation, outcome, rows, caller);
            }
          });
    } else {
      publish(
          operation,
          !succeeded
              ? AuditLogOperationEvent.Outcome.FAILURE
              : completion == Completion.UNKNOWN
                  ? AuditLogOperationEvent.Outcome.UNKNOWN
                  : AuditLogOperationEvent.Outcome.SUCCESS,
          rows,
          caller);
    }
  }

  private enum Completion {
    IMMEDIATE,
    DEFERRED,
    UNKNOWN
  }

  private Completion completion() {
    if (!TransactionSynchronizationManager.isSynchronizationActive()
        || !TransactionSynchronizationManager.isActualTransactionActive())
      return Completion.IMMEDIATE;
    var source = jdbcTemplate.getDataSource();
    if (source == null) return Completion.UNKNOWN;
    Object resource = TransactionSynchronizationManager.getResource(source);
    if (!(resource instanceof ConnectionHolder holder)) return Completion.UNKNOWN;
    try {
      // A caller transaction on another datasource does not roll back an autocommit delete here.
      return holder.getConnection().getAutoCommit() ? Completion.IMMEDIATE : Completion.DEFERRED;
    } catch (SQLException e) {
      return Completion.UNKNOWN;
    }
  }

  private void publish(
      AuditLogOperationEvent.Operation operation,
      AuditLogOperationEvent.Outcome outcome,
      int rows,
      Caller caller) {
    eventPublisher.publishEvent(
        new AuditLogOperationEvent(
            eventPublisher, operation, outcome, rows, caller.actor(), caller.uid()));
  }

  private String buildQuery(AuditQuery query, MapSqlParameterSource params) {
    if (query == null) {
      throw new IllegalArgumentException("Audit query cannot be null");
    }
    List<String> conditions = new ArrayList<>();
    var page = query.getReviewPage();
    if (page != null) {
      if (page.beforeId() != null) {
        conditions.add("auditId < :beforeId");
        params.addValue("beforeId", page.beforeId());
      }
      if (page.recorder() != null) {
        conditions.add("createdBy = :recorder");
        params.addValue("recorder", page.recorder());
      }
    }
    if (!query.getAuditType().isEmpty()) {
      conditions.add("auditType IN (:auditTypes)");
      params.addValue("auditTypes", query.getAuditType().stream().map(Enum::name).toList());
    }
    if (!query.getAuditScope().isEmpty()) {
      conditions.add("auditScope IN (:auditScopes)");
      params.addValue("auditScopes", query.getAuditScope().stream().map(Enum::name).toList());
    }
    if (!query.getKlass().isEmpty()) {
      conditions.add("klass IN (:klasses)");
      params.addValue("klasses", query.getKlass());
    }
    List<String> identityConditions = new ArrayList<>();
    if (!query.getUid().isEmpty()) {
      identityConditions.add("uid IN (:uids)");
      params.addValue("uids", query.getUid());
    }
    if (!query.getCode().isEmpty()) {
      identityConditions.add("code IN (:codes)");
      params.addValue("codes", query.getCode());
    }
    if (!identityConditions.isEmpty()) {
      conditions.add("(" + String.join(" OR ", identityConditions) + ")");
    }
    int index = 0;
    for (var entry : query.getAuditAttributes().entrySet()) {
      String keyParam = "attrKey" + index;
      String valueParam = "attrValue" + index;
      conditions.add("attributes ->> CAST(:" + keyParam + " AS text) = :" + valueParam);
      params.addValue(keyParam, entry.getKey());
      params.addValue(valueParam, String.valueOf(entry.getValue()));
      index++;
    }
    if (query.getRange() != null) {
      AuditQuery.Range range = query.getRange();
      if (range.getFrom() != null) {
        conditions.add("createdAt >= :fromDate");
        params.addValue("fromDate", range.getFrom());
      }
      if (range.getTo() != null) {
        conditions.add("createdAt < :toDate");
        params.addValue("toDate", range.getTo());
      }
    }
    return conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
  }

  private MapSqlParameterSource buildParameterSource(Audit audit) {
    MapSqlParameterSource parameters = new MapSqlParameterSource();
    LocalDateTime createdAt = audit.getCreatedAt();
    if (integrityGuard.isEnabled() && createdAt != null) {
      // PostgreSQL timestamp storage has microsecond precision. Sign exactly what is stored.
      createdAt = createdAt.truncatedTo(ChronoUnit.MICROS);
    }
    parameters.addValue(
        "auditType", audit.getAuditType() == null ? null : audit.getAuditType().name());
    parameters.addValue(
        "auditScope", audit.getAuditScope() == null ? null : audit.getAuditScope().name());
    parameters.addValue("createdAt", createdAt);
    parameters.addValue("createdBy", audit.getCreatedBy());
    parameters.addValue("klass", audit.getKlass());
    parameters.addValue("uid", audit.getUid());
    parameters.addValue("code", audit.getCode());
    parameters.addValue("data", compress(audit.getData()));

    try {
      String attributes = jsonMapper.writeValueAsString(audit.getAttributes());
      if (integrityGuard.isEnabled()) {
        // JSONB normalizes whitespace/key ordering and numeric notation. Authenticate its
        // actual stored representation without parsing numbers through floating point.
        attributes =
            jdbcTemplate.queryForObject("SELECT CAST(? AS jsonb)::text", String.class, attributes);
      }
      parameters.addValue("attributes", attributes);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Unable to serialize audit attributes", e);
    }

    if (integrityGuard.isEnabled()) {
      Long id =
          jdbcTemplate.queryForObject(
              "SELECT nextval(pg_get_serial_sequence('audit', 'auditid'))", Long.class);
      if (id == null)
        throw new IllegalStateException("Audit integrity requires an audit ID sequence");
      parameters.addValue("auditId", id);
      // Build from the parameter snapshot, never re-read mutable fields from the caller.
      StoredRecord stored =
          new StoredRecord(
              id,
              (String) parameters.getValue("auditType"),
              (String) parameters.getValue("auditScope"),
              (LocalDateTime) parameters.getValue("createdAt"),
              (String) parameters.getValue("createdBy"),
              (String) parameters.getValue("klass"),
              (String) parameters.getValue("uid"),
              (String) parameters.getValue("code"),
              (String) parameters.getValue("attributes"),
              (byte[]) parameters.getValue("data"));
      parameters.addValue("integrityTag", integrityGuard.sign(stored));
    }
    return parameters;
  }

  private StoredRecord verifyStoredRecord(ResultSet rs) throws SQLException {
    Timestamp createdAt = rs.getTimestamp("createdAt");
    StoredRecord stored =
        new StoredRecord(
            rs.getLong("auditId"),
            rs.getString("auditType"),
            rs.getString("auditScope"),
            createdAt == null ? null : createdAt.toLocalDateTime(),
            rs.getString("createdBy"),
            rs.getString("klass"),
            rs.getString("uid"),
            rs.getString("code"),
            rs.getString("attributes"),
            rs.getBytes("data"));
    if (integrityGuard.isEnabled()) integrityGuard.verify(stored, rs.getString("integrityTag"));
    return stored;
  }

  private Audit mapAuditRow(ResultSet rs, int rowNum) throws SQLException {
    // Verify the stored bytes before enum conversion, decompression or payload deserialization.
    StoredRecord stored = verifyStoredRecord(rs);
    Audit.AuditBuilder auditBuilder =
        Audit.builder()
            .id(stored.id())
            .auditType(AuditType.valueOf(stored.auditType()))
            .auditScope(AuditScope.valueOf(stored.auditScope()))
            .createdAt(stored.createdAt())
            .createdBy(stored.createdBy())
            .klass(stored.klass())
            .uid(stored.uid())
            .code(stored.code())
            .data(decompress(stored.data()));
    try {
      auditBuilder.attributes(jsonMapper.readValue(stored.attributes(), AuditAttributes.class));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Unable to deserialize audit attributes", e);
    }
    return auditBuilder.build();
  }

  private static byte[] compress(String data) {
    if (StringUtils.isEmpty(data)) {
      return new byte[] {};
    }

    byte[] encoded = data.getBytes(StandardCharsets.UTF_8);
    ClearingAuditOutputStream output = null;
    try {
      output = new ClearingAuditOutputStream(data.length());
      try (GZIPOutputStream gzip = new GZIPOutputStream(output)) {
        gzip.write(encoded);
        gzip.finish();
      }
      return output.toByteArray();
    } catch (IOException e) {
      throw new IllegalStateException("Unable to compress audit data", e);
    } finally {
      Arrays.fill(encoded, (byte) 0);
      if (output != null) output.clearOwnedBuffer();
    }
  }

  private static final class ClearingAuditOutputStream extends ByteArrayOutputStream {
    private ClearingAuditOutputStream(int size) {
      super(size);
    }

    private void clearOwnedBuffer() {
      Arrays.fill(buf, (byte) 0);
    }
  }

  private static String decompress(byte[] data) {
    if (data == null || data.length == 0) {
      return "{}";
    }

    try (ByteArrayInputStream input = new ByteArrayInputStream(data);
        GZIPInputStream gzip = new GZIPInputStream(input)) {
      byte[] decoded = IOUtils.toByteArray(gzip);
      try {
        return new String(decoded, StandardCharsets.UTF_8);
      } finally {
        Arrays.fill(decoded, (byte) 0);
      }
    } catch (IOException e) {
      throw new IllegalStateException("Unable to decompress audit data", e);
    }
  }
}
