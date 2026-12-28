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
import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.hisp.dhis.audit.Audit;
import org.hisp.dhis.audit.AuditAttributes;
import org.hisp.dhis.audit.AuditScope;
import org.hisp.dhis.audit.AuditService;
import org.hisp.dhis.audit.AuditFailureReporter;
import org.hisp.dhis.audit.AuditType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Signed local relay. Only the collector can write its queue, receipts and configuration. */
@Component
public class InfrastructureAudit implements AuditFailureReporter {
  private static final Logger log = LoggerFactory.getLogger(InfrastructureAudit.class);
  private final AuditService service;
  private final JdbcTemplate jdbc;
  private final ObjectMapper mapper;
  private final TransactionTemplate tx;
  private volatile String state = "UNKNOWN";
  private int consecutiveFailures;
  private volatile boolean stopped;
  private volatile boolean stopPolicy;
  private final Object spoolLock = new Object();
  private volatile Path incidentDirectory;
  private final Object incidentLock = new Object();
  private java.util.Map<Change, String> activePolicy;

  public InfrastructureAudit(
      AuditService service, JdbcTemplate jdbc, ObjectMapper mapper, PlatformTransactionManager manager) {
    this.service = service;
    this.jdbc = jdbc;
    this.mapper = mapper;
    this.tx = new TransactionTemplate(manager);
    tx.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  }

  @Scheduled(fixedDelay = 30000)
  public void poll() {
    String file = System.getProperty("dhis.audit.relay");
    if (file == null) return;
    try {
      Properties settings = new Properties();
      try (InputStream input = Files.newInputStream(Path.of(file))) {
        settings.load(input);
      }
      drain(settings, true);
    } catch (Exception failure) {
      log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=RELAY_UNAVAILABLE");
    }
  }

  // FAU_STG.3.1-AC-001, FAU_STG.4.1-AC-001. Provisional quota, not physical free disk.
  static String level(long used, long capacity, int warning, int critical) {
    require(used >= 0 && capacity > 0 && warning > 0 && warning < critical && critical < 100);
    if (used >= capacity) return "FULL";
    if (used >= threshold(capacity, critical)) return "CRITICAL";
    return used >= threshold(capacity, warning) ? "WARNING" : "NORMAL";
  }

  private static long threshold(long capacity, int percent) {
    return capacity / 100 * percent + (capacity % 100 * percent + 99) / 100;
  }

  private boolean available(Properties config) {
    String mode = config.getProperty("fullResponse", "BUFFER");
    require(Set.of("BUFFER", "STOP").contains(mode));
    String next;
    try {
      Long used = jdbc.queryForObject("select pg_total_relation_size('audit'::regclass)", Long.class);
      next = level(used, Long.parseLong(config.getProperty("capacityBytes")),
          Integer.parseInt(config.getProperty("warning", "80")),
          Integer.parseInt(config.getProperty("critical", "95")));
    } catch (RuntimeException failure) {
      next = "UNKNOWN";
    }
    if (next.equals("NORMAL")) consecutiveFailures = 0;
    boolean remind = !next.equals("NORMAL") && consecutiveFailures++ % 20 == 0;
    if (!next.equals(state) || remind) {
      switch (next) {
        case "WARNING" -> log.warn("SECURITY_AUDIT_ALERT severity=WARNING reason=CAPACITY");
        case "NORMAL" -> log.info("SECURITY_AUDIT_CAPACITY state=NORMAL");
        default -> log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason={}", next);
      }
      state = next;
    }
    return !next.equals("FULL") && !next.equals("UNKNOWN");
  }

  public void drain(Properties config) throws Exception {
    drain(config, false);
  }

  private synchronized void drain(Properties config, boolean observeReload) throws Exception {
    Path root = Path.of(config.getProperty("directory"));
    try (var channel = FileChannel.open(root.resolve("lock"), StandardOpenOption.CREATE,
             StandardOpenOption.WRITE);
        var lock = channel.tryLock()) {
      if (lock == null) return;
      incidentDirectory = root;
      boolean writable = available(config);
      Path stop = root.resolve("STOP");
      stopPolicy = "STOP".equals(config.getProperty("fullResponse"));
      stopped = !writable && stopPolicy;
      if (stopped) {
        Files.writeString(stop, "STOP");
      } else {
        Files.deleteIfExists(stop);
      }
      if (observeReload && !state.equals("UNKNOWN")) observePolicy(config, root, writable);
      if (writable) {
        for (Failure reason : Failure.values()) failureRecord(root, reason, true);
        recoverSecurity(root);
        processQueue(root, "buffered", config, true);
      } else {
        failureRecord(root, state.equals("FULL") ? Failure.FULL : Failure.UNAVAILABLE, false);
      }
      processQueue(root, "pending", config, writable);
    }
  }

  // FAU_GEN.1.1-AC-003. Snapshot only effective settings, never source keys or credentials.
  private void observePolicy(Properties config, Path root, boolean writable) {
    var next = java.util.Map.of(
        Change.STORAGE, root.toAbsolutePath().normalize() + ":" + config.getProperty("capacityBytes"),
        Change.THRESHOLDS, config.getProperty("warning", "80") + "/" + config.getProperty("critical", "95"),
        Change.SELECTION, config.getProperty("clockMinimumMillis", "1000"),
        Change.FAILURE_POLICY, config.getProperty("fullResponse", "BUFFER"));
    var previous = activePolicy;
    activePolicy = next;
    if (previous == null || previous.equals(next)) return;
    var correlation = UUID.randomUUID();
    for (var change : Change.values()) {
      if (!next.containsKey(change) || next.get(change).equals(previous.get(change))) continue;
      try {
        writeConfiguration(change, Stage.EFFECTIVE, correlation, "UNKNOWN", writable);
      } catch (IllegalStateException unavailable) {
        failureRecord(root, Failure.SECURITY_WRITE, false);
      }
    }
  }

  // FAU_GEN.1.1-AC-006. One outstanding incident per cause under the relay lock.
  private enum Failure {
    FULL, UNAVAILABLE, WRITE, PROCESSING, INVALID_MESSAGE, SECURITY_WRITE, SOURCE_DENIED, REPLAY
  }

  // FAU_GEN.1.1-AC-006, FAU_GEN.1.2-AC-001. Do not call the failing destination here.
  @Override
  public void report(Cause cause) {
    try {
      Path root = incidentDirectory;
      if (root == null) {
        String file = System.getProperty("dhis.audit.relay");
        if (file == null) return;
        var config = new Properties();
        try (var in = Files.newInputStream(Path.of(file))) {
          config.load(in);
        }
        root = Path.of(config.getProperty("directory"));
      }
      failureRecord(root, Failure.valueOf(cause.name()), false);
    } catch (Exception unavailable) {
      log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=INCIDENT_SPOOL_FAILED");
    }
  }

  private void failureRecord(Path root, Failure reason, boolean recover) {
    Path incident = root.resolve("failure-" + reason);
    Path attempts = root.resolve("retry").resolve("failure-" + reason);
    try {
      AuditAttributes fields;
      String payload;
      // A reporting thread must never wait behind database recovery holding a transaction.
      synchronized (incidentLock) {
        if (!Files.exists(incident, LinkOption.NOFOLLOW_LINKS)) {
          if (recover) return;
          Files.deleteIfExists(attempts);
          Files.writeString(incident, UUID.randomUUID() + " " + Instant.now(),
              StandardOpenOption.CREATE_NEW, StandardOpenOption.SYNC);
        }
        if (Files.exists(attempts) && Files.size(attempts) >= 3) return;
        String[] parts;
        try (var input = Files.newInputStream(incident, LinkOption.NOFOLLOW_LINKS)) {
          parts = new String(input.readNBytes(81), StandardCharsets.US_ASCII).split(" ", -1);
          require(parts.length == 2 && input.read() == -1);
        }
        fields = new AuditAttributes();
        fields.put("recordId", UUID.fromString(parts[0]).toString());
        fields.put("occurredAt", Instant.parse(parts[1]).toString());
        // FAU_GEN.1.1-AC-062. Rejected identities are not trusted actor evidence.
        boolean policy = reason == Failure.SOURCE_DENIED || reason == Failure.REPLAY;
        boolean processing = reason == Failure.INVALID_MESSAGE || reason == Failure.PROCESSING;
        fields.put("eventId", policy ? "AE-062" : "AE-006");
        fields.put("actor", policy ? "UNKNOWN" : "SYSTEM");
        fields.put("operation", policy ? "SOURCE_POLICY" : processing ? "AUDIT_PROCESSING" : "AUDIT_STORAGE");
        fields.put("target", policy ? "AUDIT_RELAY" : processing ? "AUDIT_CONSUMER" : "AUDIT_DATABASE");
        fields.put("outcome", policy ? "DENIED" : "FAILED");
        fields.put("failureCategory", reason.name());
        payload = mapper.writeValueAsString(fields);
        if (!Files.exists(attempts)) {
          log.error("SECURITY_AUDIT_RECORD {}", payload);
          Files.createFile(attempts);
        }
      }
      if (!recover) return;
      try {
        persist(fields, payload);
      } catch (RuntimeException unavailable) {
        Files.writeString(attempts, "x", StandardOpenOption.APPEND, StandardOpenOption.SYNC);
        log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=INCIDENT_DELIVERY_FAILED");
        if (Files.size(attempts) >= 3) {
          log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=INCIDENT_HELD");
        }
        return;
      }
      synchronized (incidentLock) {
        Files.delete(incident);
        Files.deleteIfExists(attempts);
      }
    } catch (Exception unavailable) {
      // Never enter ordinary event failure handling from this path.
      log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=INCIDENT_SPOOL_FAILED");
    }
  }

  private void processQueue(Path root, String queue, Properties config, boolean writable)
      throws Exception {
    try (var entries = Files.newDirectoryStream(root.resolve(queue), "*.event")) {
      int remaining = 32;
      for (Path file : entries) {
        if (remaining-- == 0) break;
        process(root, file, config, writable);
      }
    }
  }

  private void process(Path root, Path file, Properties config, boolean writable) throws Exception {
    AuditAttributes fields;
    String name = file.getFileName().toString();
    try {
      require(Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS));
      try (var in = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
        byte[] bytes = in.readNBytes(1025);
        require(bytes.length <= 1024);
        fields = verify(new String(bytes, StandardCharsets.UTF_8), config);
      }
      require(name.equals(fields.get("recordId") + ".event"));
    } catch (Exception invalid) {
      log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=INVALID_ENVELOPE");
      failureRecord(root, Failure.SOURCE_DENIED, false);
      Files.move(file, root.resolve("rejected").resolve(UUID.randomUUID().toString()));
      return;
    }
    Path logged = root.resolve("logged").resolve(name);
    boolean previouslyLogged = Files.exists(logged, LinkOption.NOFOLLOW_LINKS);
    if (previouslyLogged) fields.remove("routine");
    if (Boolean.TRUE.equals(fields.get("routine"))) {
      Files.move(file, root.resolve("ignored").resolve(UUID.randomUUID().toString()));
      return;
    }
    Path done = root.resolve("done").resolve(name);
    if (Files.exists(done) || Files.exists(root.resolve("held").resolve(name))
        || (file.getParent().equals(root.resolve("pending"))
            && Files.exists(root.resolve("buffered").resolve(name)))) {
      log.warn("SECURITY_AUDIT_ALERT reason=REPLAY_REJECTED");
      failureRecord(root, Failure.REPLAY, false);
      Files.move(file, root.resolve("rejected").resolve(UUID.randomUUID().toString()));
      return;
    }
    // FAU_GEN.2.1-AC-001. Rebinding a source must not rewrite an observed identity.
    String payload;
    if (previouslyLogged) {
      try (var input = Files.newInputStream(logged, LinkOption.NOFOLLOW_LINKS)) {
        byte[] bytes = input.readNBytes(129);
        require(bytes.length <= 128);
        String[] receipt = new String(bytes, StandardCharsets.US_ASCII).split(" ", -1);
        require(receipt.length == 2);
        fields.put("observedAt", Instant.parse(receipt[0]).toString());
        payload = mapper.writeValueAsString(fields);
        require(receipt[1].equals(payloadHash(payload)));
      } catch (Exception mismatch) {
        log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=RECEIPT_MISMATCH");
        Files.move(file, root.resolve("held").resolve(name));
        return;
      }
    } else {
      payload = mapper.writeValueAsString(fields);
      if (!log.isInfoEnabled()) throw new IllegalStateException("Audit logger unavailable");
      log.info("SECURITY_AUDIT_RECORD {}", payload);
      Files.writeString(logged, fields.get("observedAt") + " " + payloadHash(payload),
          StandardOpenOption.CREATE_NEW, StandardOpenOption.SYNC);
    }
    if (!writable) {
      Files.move(file, root.resolve("buffered").resolve(name));
      return;
    }
    Path retry = root.resolve("retry").resolve(name);
    try {
      persist(fields, payload);
    } catch (RuntimeException failure) {
      log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=WRITE_FAILED");
      failureRecord(root, Failure.WRITE, false);
      Files.writeString(retry, "x", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
      if (Files.size(retry) >= 3) {
        Files.move(file, root.resolve("held").resolve(name));
        log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=RETRY_LIMIT");
      }
      return;
    }
    Files.move(file, done);
    Files.deleteIfExists(retry);
  }

  private static String payloadHash(String payload) throws java.security.NoSuchAlgorithmException {
    return HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(payload.getBytes(StandardCharsets.UTF_8)));
  }

  public enum Change {
    ENABLEMENT, SELECTION, DESTINATION, STORAGE, RETENTION, THRESHOLDS, FAILURE_POLICY
  }

  public enum Stage {
    REQUESTED, PERSISTED, EFFECTIVE, FAILED
  }

  /** Call at the actual change boundary. Never accept an actor or configuration value as input. */
  public void recordConfiguration(Change change, Stage stage, UUID correlation) {
    if (stopped && stage == Stage.REQUESTED) {
      log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=CONFIG_CHANGE_BLOCKED");
      throw new IllegalStateException("Audit storage unavailable");
    }
    var auth = org.springframework.security.core.context.SecurityContextHolder.getContext()
        .getAuthentication();
    String actor = "UNKNOWN";
    if (auth != null && auth.isAuthenticated()
        && auth.getPrincipal() instanceof org.hisp.dhis.user.UserDetails user
        && user.getUid() != null && !user.getUid().isBlank()) {
      actor = label(user.getUid());
    }
    writeConfiguration(change, stage, correlation, actor, true);
  }

  private void writeConfiguration(Change change, Stage stage, UUID correlation, String actor,
      boolean writable) {
    var fields = new AuditAttributes();
    fields.put("actor", actor);
    fields.put("source", "DHIS2");
    fields.put("eventId", "AE-003");
    fields.put("operation", change.name());
    fields.put("outcome", stage.name());
    fields.put("recordId", UUID.randomUUID().toString());
    fields.put("correlationId", correlation.toString());
    fields.put("occurredAt", Instant.now().toString());
    try {
      String payload = mapper.writeValueAsString(fields);
      if (!log.isInfoEnabled()) throw new IllegalStateException();
      log.info("SECURITY_AUDIT_RECORD {}", payload);
      Audit audit = infrastructureRecord(fields, payload);
      try {
        if (!writable || deferWrites()) throw new IllegalStateException();
        persistRecord(audit);
      } catch (RuntimeException failure) {
        if (!buffer(audit) || stopPolicy) throw failure;
      }
    } catch (Exception failure) {
      log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=CONFIG_AUDIT_FAILED");
      throw new IllegalStateException("Audit configuration record not confirmed");
    }
  }

  private void persist(AuditAttributes fields, String payload) {
    persistRecord(infrastructureRecord(fields, payload));
  }

  private Audit infrastructureRecord(AuditAttributes fields, String payload) {
    return Audit.builder().auditType(AuditType.SECURITY).auditScope(AuditScope.API)
        .klass(InfrastructureAudit.class.getName()).uid((String) fields.get("recordId"))
        .code((String) fields.get("eventId")).createdBy((String) fields.get("actor"))
        .attributes(fields).data(payload)
        .createdAt(LocalDateTime.ofInstant(Instant.parse((String) fields.get("occurredAt")),
            ZoneOffset.UTC)).build();
  }

  private void persistRecord(Audit audit) {
    tx.executeWithoutResult(status -> {
      jdbc.queryForList("select pg_advisory_xact_lock(hashtextextended(?, 0))", audit.getUid());
      Boolean exists = jdbc.queryForObject(
          "select exists(select 1 from audit where klass=? and uid=?)", Boolean.class,
          audit.getKlass(), audit.getUid());
      if (Boolean.FALSE.equals(exists)) service.addAudit(audit);
    });
  }

  // FAU_STG.4.1-AC-001. Only application-owned canonical records enter this private queue.
  boolean deferWrites() {
    return incidentDirectory != null && ("FULL".equals(state) || "UNKNOWN".equals(state));
  }

  boolean stopWrites() {
    return stopPolicy;
  }

  private record Pending(String uid, String code, String klass, String actor, String created,
      AuditScope scope, AuditAttributes attributes, String data) {
    Audit restore() {
      return Audit.builder().auditType(AuditType.SECURITY).auditScope(scope).klass(klass)
          .uid(uid).code(code).createdBy(actor).createdAt(LocalDateTime.parse(created))
          .attributes(attributes).data(data).build();
    }
  }

  boolean buffer(Audit audit) {
    Path root = incidentDirectory;
    if (root == null) return false;
    try {
      require(audit.getAuditType() == AuditType.SECURITY && audit.getUid() != null
          && audit.getKlass() != null && audit.getData() != null && audit.getData().length() <= 65536);
      var pending = new Pending(audit.getUid(), audit.getCode(), audit.getKlass(),
          audit.getCreatedBy(), audit.getCreatedAt().toString(), audit.getAuditScope(),
          audit.getAttributes(), audit.getData());
      byte[] data = mapper.writeValueAsBytes(pending);
      require(data.length <= 65536);
      synchronized (spoolLock) {
        Path queue = Files.createDirectories(root.resolve("security"));
        try (var entries = Files.list(queue)) {
          require(entries.limit(1024).count() < 1024);
        }
        Path tmp = Files.createTempFile(queue, "pending-", ".tmp");
        Files.write(tmp, data, StandardOpenOption.SYNC, StandardOpenOption.WRITE);
        Files.move(tmp, queue.resolve(UUID.randomUUID() + ".json"),
            java.nio.file.StandardCopyOption.ATOMIC_MOVE);
      }
      return true;
    } catch (Exception failure) {
      log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=SECURITY_BUFFER_FAILED");
      return false;
    }
  }

  private void recoverSecurity(Path root) throws Exception {
    Path queue = root.resolve("security");
    if (!Files.isDirectory(queue, LinkOption.NOFOLLOW_LINKS)) return;
    try (var entries = Files.newDirectoryStream(queue, "*.json")) {
      int budget = 32;
      for (Path file : entries) {
        Path attempts = root.resolve("retry").resolve(file.getFileName());
        if (Files.exists(attempts) && Files.size(attempts) >= 3) continue;
        if (budget-- == 0) break;
        try (var input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
          byte[] bytes = input.readNBytes(65537);
          require(bytes.length <= 65536);
          persistRecord(mapper.readValue(bytes, Pending.class).restore());
          Files.delete(file);
          Files.deleteIfExists(attempts);
        } catch (Exception failure) {
          Files.writeString(attempts, "1", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
          log.error("SECURITY_AUDIT_ALERT severity=CRITICAL reason=SECURITY_RECOVERY_FAILED");
        }
      }
    }
  }

  private static void require(boolean valid) {
    if (!valid) throw new IllegalArgumentException("Invalid audit envelope or policy");
  }

  private static String label(String value) {
    require(value != null && value.matches("[a-zA-Z0-9_.-]{1,80}"));
    return value;
  }

  /** Takes ownership of the decoded temporary key, including on validation failure. */
  static Mac initializeMacAndClear(byte[] key) throws java.security.GeneralSecurityException {
    try {
      require(key.length == 32);
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(key, "HmacSHA256"));
      return mac;
    } finally {
      Arrays.fill(key, (byte) 0);
    }
  }

  // FAU_GEN.1.1-AC-003, FAU_GEN.1.1-AC-059, FAU_GEN.1.1-AC-061.
  static AuditAttributes verify(String line, Properties config) throws Exception {
    String[] f = line.split("\\|", -1);
    require(f.length == 11 && f[0].equals("v1"));
    require(UUID.fromString(f[2]).toString().equals(f[2]));
    require(UUID.fromString(f[3]).toString().equals(f[3]));
    String prefix = "source." + label(f[1]) + ".";
    Mac mac = initializeMacAndClear(HexFormat.of().parseHex(config.getProperty(prefix + "key", "")));
    require(MessageDigest.isEqual(HexFormat.of().parseHex(f[10]),
        mac.doFinal(line.substring(0, line.lastIndexOf('|')).getBytes(StandardCharsets.UTF_8))));
    String code = config.getProperty(prefix + "event");
    String operation = f[5];
    String outcome = f[6];
    require(Set.of("NONE", "IO", "DENIED", "TIMEOUT", "OTHER").contains(f[7]));
    require(outcome.equals("FAILED") == !f[7].equals("NONE"));
    var fields = new AuditAttributes();
    fields.put("recordId", UUID.fromString(f[2]).toString());
    fields.put("correlationId", UUID.fromString(f[3]).toString());
    long timestamp = Long.parseLong(f[4]);
    require(timestamp > 0 && timestamp <= 253402300799999L);
    fields.put("occurredAt", Instant.ofEpochMilli(timestamp).toString());
    fields.put("observedAt", Instant.now().toString());
    fields.put("source", f[1]);
    fields.put("host", label(config.getProperty(prefix + "host")));
    fields.put("actor", label(config.getProperty(prefix + "actor", "UNKNOWN")));
    fields.put("service", label(config.getProperty(prefix + "service")));
    fields.put("target", label(config.getProperty(prefix + "target")));
    fields.put("eventId", code);
    fields.put("operation", operation);
    fields.put("outcome", outcome);
    fields.put("failureCategory", f[7]);
    if (!"AE-061".equals(code)) require(f[8].equals("-") && f[9].equals("-"));
    switch (code) {
      case "AE-003" -> {
        require(Set.of("ENABLEMENT", "SELECTION", "DESTINATION", "STORAGE", "RETENTION",
            "THRESHOLDS", "FAILURE_POLICY").contains(operation));
        require(Set.of("REQUESTED", "PERSISTED", "EFFECTIVE", "FAILED").contains(outcome));
      }
      case "AE-059" -> {
        require(Set.of("BACKUP", "RESTORE").contains(operation));
        require(Set.of("STARTED", "COMPLETED", "FAILED").contains(outcome));
      }
      case "AE-061" -> {
        for (String identity : java.util.List.of("loginUid", "effectiveUid")) {
          String uid = config.getProperty(prefix + identity);
          if (uid != null) {
            require(uid.matches("[0-9]{1,10}"));
            fields.put(identity, uid);
          }
        }
        require(Set.of("MANUAL", "SYNC_CONFIG", "CORRECTION", "SYNC_FAILURE", "DENIED").contains(operation));
        require(Set.of("COMPLETED", "FAILED").contains(outcome));
        if (Set.of("DENIED", "SYNC_FAILURE").contains(operation)) require(outcome.equals("FAILED"));
        if (!f[8].equals("-") || !f[9].equals("-")) {
          long before = Long.parseLong(f[8]);
          long after = Long.parseLong(f[9]);
          require(before >= 0 && before <= 253402300799999L);
          require(after >= 0 && after <= 253402300799999L);
          long delta = Math.subtractExact(Math.max(before, after), Math.min(before, after));
          fields.put("previousTime", Instant.ofEpochMilli(before).toString());
          fields.put("newTime", Instant.ofEpochMilli(after).toString());
          fields.put("adjustmentMillis", delta);
          long minimum = Long.parseLong(config.getProperty("clockMinimumMillis", "1000"));
          require(minimum > 0);
          if (operation.equals("CORRECTION") && outcome.equals("COMPLETED") && delta < minimum) {
            fields.put("routine", true);
          }
        } else require(!operation.equals("CORRECTION"));
      }
      default -> throw new IllegalArgumentException("Unauthorized source");
    }
    return fields;
  }
}
