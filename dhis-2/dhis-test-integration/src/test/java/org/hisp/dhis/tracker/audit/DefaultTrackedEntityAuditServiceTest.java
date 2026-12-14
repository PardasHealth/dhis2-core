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
package org.hisp.dhis.tracker.audit;

import static org.awaitility.Awaitility.await;
import static org.hisp.dhis.audit.AuditOperationType.READ;
import static org.hisp.dhis.test.utils.Assertions.assertHasSize;
import static org.hisp.dhis.test.utils.Assertions.assertIsEmpty;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.hisp.dhis.common.UID;
import org.hisp.dhis.feedback.BadRequestException;
import org.hisp.dhis.feedback.ForbiddenException;
import org.hisp.dhis.test.integration.PostgresIntegrationTestBase;
import org.hisp.dhis.trackedentity.TrackedEntityAuditQueryParams;
import org.hisp.dhis.tracker.TestSetup;
import org.hisp.dhis.tracker.TrackerType;
import org.hisp.dhis.tracker.imports.bundle.persister.TrackerPersister.PersistResult;
import org.hisp.dhis.tracker.imports.report.PersistenceReport;
import org.hisp.dhis.tracker.imports.report.Stats;
import org.hisp.dhis.tracker.imports.report.TrackerTypeReport;
import org.hisp.dhis.tracker.export.enrollment.EnrollmentOperationParams;
import org.hisp.dhis.tracker.export.enrollment.EnrollmentService;
import org.hisp.dhis.tracker.model.Enrollment;
import org.hisp.dhis.user.CurrentUserUtil;
import org.hisp.dhis.user.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

@TestInstance(Lifecycle.PER_CLASS)
@Transactional
class DefaultTrackedEntityAuditServiceTest extends PostgresIntegrationTestBase {
  @Autowired private EnrollmentService enrollmentService;
  @Autowired private TrackedEntityAuditService auditService;
  @Autowired private TestSetup testSetup;

  private final UID program = UID.of("BFcipDERJnf");
  private final UID trackedEntity = UID.of("QS6w44flWAf");
  private static final Integer TIMEOUT = 5;
  private TrackedEntityAuditQueryParams params;
  private int countBeforeTest;

  @BeforeAll
  void setUp() throws IOException {
    testSetup.importMetadata();

    User importUser = userService.getUser("tTgjgobT1oS");
    injectSecurityContextUser(importUser);

    testSetup.importTrackerData();

    params = new TrackedEntityAuditQueryParams();
    params.setTrackedEntities(List.of(trackedEntity.getValue()));
    params.setAuditTypes(List.of(READ));
  }

  @BeforeEach
  void beforeEach() {
    countBeforeTest = auditService.getTrackedEntityAuditsCount(params);
  }

  @Test
  void shouldCreateReadAuditWhenGettingEnrollmentAndTrackedEntitySupplied()
      throws ForbiddenException, BadRequestException {
    enrollmentService.findEnrollments(
        EnrollmentOperationParams.builder()
            .program(program)
            .trackedEntities(Set.of(trackedEntity))
            .build());
    await()
        .pollInSameThread() // FAU_SAR.2.1-AC-002 requires the authenticated reviewer context.
        .atMost(TIMEOUT, TimeUnit.SECONDS)
        .until(() -> auditService.getTrackedEntityAuditsCount(params) == countBeforeTest + 1);

    List<TrackedEntityAudit> actualAudits = auditService.getTrackedEntityAudits(params);
    assertHasSize(countBeforeTest + 1, actualAudits);
    TrackedEntityAudit expectedAudit =
        new TrackedEntityAudit(
            trackedEntity.getValue(), CurrentUserUtil.getCurrentUsername(), READ);
    assertAudit(expectedAudit, actualAudits.get(0));
  }

  @Test
  void shouldNotCreateReadAuditWhenGettingEnrollmentAndTrackedEntityNotSupplied()
      throws ForbiddenException, BadRequestException {
    enrollmentService.findEnrollments(EnrollmentOperationParams.builder().program(program).build());

    assertEquals(countBeforeTest, auditService.getTrackedEntityAudits(params).size());
  }

  @Test
  void shouldNotCreateReadAuditWhenNotGettingEnrollmentAndTrackedEntitySupplied()
      throws ForbiddenException, BadRequestException {
    List<Enrollment> enrollments =
        enrollmentService.findEnrollments(
            EnrollmentOperationParams.builder()
                .program(program)
                .trackedEntities(Set.of(trackedEntity))
                .enrollments(Set.of(UID.generate()))
                .build());

    assertIsEmpty(enrollments);
    assertEquals(countBeforeTest, auditService.getTrackedEntityAudits(params).size());
  }

  @Autowired private org.hisp.dhis.audit.AuditRepository accessAuditRepository;

  @Autowired
  private org.hisp.dhis.external.conf.DhisConfigurationProvider accessAuditConfiguration;

  @Autowired private org.springframework.jdbc.core.JdbcTemplate accessAuditJdbc;


  @org.junit.jupiter.api.io.TempDir java.nio.file.Path accessLogDirectory;

  @Autowired private TrackerAccessAudit changeAudit;
  @Autowired private org.springframework.transaction.PlatformTransactionManager transactionManager;

  // FAU_GEN.1.1-AC-030 exercises the attribute batch through a native import.
  // FAU_GEN.1.1-AC-025, FAU_GEN.1.1-AC-026, FAU_GEN.1.1-AC-031, FAU_GEN.1.1-AC-032,
  // FAU_GEN.1.1-AC-033, FAU_GEN.1.1-AC-034.
  // FAU_GEN.1.1-AC-027, FAU_GEN.1.1-AC-028, FAU_GEN.1.1-AC-029.
  @Test
  @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
  void trackerAccessMatchesDatabaseAndLogWithoutPatientData() throws Exception {
    var properties = accessAuditConfiguration.getProperties();
    Object oldLogs = properties.put("audit.logger", "on");
    Object oldDatabase = properties.put("audit.database", "on");
    var log =
        (org.apache.logging.log4j.core.Logger)
            org.apache.logging.log4j.LogManager.getLogger(
                TrackerAccessAudit.class);
    var configuration = log.getContext().getConfiguration();
    var previousLogger = configuration.getLoggers().get(log.getName());
    var file = accessLogDirectory.resolve("access-audit.log");
    var appender =
        org.apache.logging.log4j.core.appender.FileAppender.newBuilder()
            .setName("access-native-canonical")
            .setFileName(file.toString())
            .setAppend(false)
            .setImmediateFlush(true)
            .setConfiguration(configuration)
            .setLayout(
                org.apache.logging.log4j.core.layout.PatternLayout.newBuilder()
                    .withPattern("%m%n")
                    .withCharset(java.nio.charset.StandardCharsets.UTF_8)
                    .build())
            .build();
    appender.start();
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(
            log.getName(), org.apache.logging.log4j.Level.INFO, false);
    isolated.addAppender(appender, null, null);
    configuration.addLogger(log.getName(), isolated);
    log.getContext().updateLoggers();
    try {
      if (accessAuditJdbc.queryForObject("SELECT to_regclass('audit')", String.class) == null)
        accessAuditJdbc.execute(
            new org.springframework.core.io.ClassPathResource(
                    "org/hisp/dhis/db/migration/2.34/V2_34_8__Create_Audit_Table.sql")
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8));

      var entity = new org.hisp.dhis.tracker.model.TrackedEntity();
      entity.setUid("PatientUid1");
      injectSecurityContextUser(userService.getUser("tTgjgobT1oS"));
      String actor = CurrentUserUtil.getCurrentUsername();
      auditService.addTrackedEntityAudit(org.hisp.dhis.audit.AuditOperationType.DELETE, actor, entity);
      auditService.addTrackedEntityAudit(READ, actor, entity);
      auditService.addTrackedEntityAudit(
          org.hisp.dhis.audit.AuditOperationType.SEARCH, actor, java.util.List.of());
      var tx = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
      var expected = new java.util.HashSet<String>();
      for (var type : java.util.List.of(TrackerType.TRACKED_ENTITY, TrackerType.ENROLLMENT, TrackerType.EVENT)) {
        var item = new TrackerTypeReport(type);
        item.getStats().incCreated();
        item.getStats().incUpdated();
        item.getStats().incDeleted();
        var report = PersistenceReport.emptyReport();
        report.getTypeReportMap().put(type, item);
        int first = type == TrackerType.TRACKED_ENTITY ? 25 : type == TrackerType.ENROLLMENT ? 31 : 33;
        expected.add("AE-0" + first + type + "CREATE");
        expected.add("AE-0" + (first + 1) + type + "UPDATE");
        expected.add("AE-0" + (first == 25 ? 27 : first + 1) + type + "DELETE");
        var user = CurrentUserUtil.getCurrentUserDetails();
        var result = new PersistResult(item, List.of(), item.getStats(), new Stats());
        tx.executeWithoutResult(status -> {
          changeAudit.recordWrites(result, user);
          changeAudit.recordDeletions(report, user);
          status.setRollbackOnly();
        });
        tx.executeWithoutResult(status -> {
          changeAudit.recordWrites(result, user);
          changeAudit.recordDeletions(report, user);
          item.getStats().ignored();
          changeAudit.recordWrites(result, user);
          changeAudit.recordDeletions(report, user);
        });
      }
      testSetup.importTrackerData("tracker/one_te.json");
      testSetup.importTrackerData("tracker/one_te_with_one_attribute.json");
      var lines = java.nio.file.Files.readAllLines(file);
      assertEquals(15, lines.size());
      var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
      for (int i = 0; i < lines.size(); i++) {
        String payload = lines.get(i).substring("SECURITY_AUDIT_RECORD ".length());
        var data = mapper.readTree(payload);
        String code = data.get("eventId").asText();
        if (i < 3) {
          assertEquals("AE-0" + (27 + i), code);
        } else if (i >= 12) {
          assertEquals(List.of("AE-025", "AE-026", "AE-030").get(i - 12), code);
          assertEquals("COMMITTED", data.get("outcome").asText());
          org.junit.jupiter.api.Assertions.assertFalse(payload.contains("IOR1AXXl24H"));
          org.junit.jupiter.api.Assertions.assertFalse(payload.contains("original value"));
        } else {
          assertEquals("COMMITTED", data.get("outcome").asText());
          assertEquals(1, data.get("batchSize").asInt());
          org.junit.jupiter.api.Assertions.assertTrue(expected.remove(
              code + data.get("target").asText() + data.get("operation").asText()));
        }
        org.junit.jupiter.api.Assertions.assertFalse(payload.contains(entity.getUid()));
        var rows = accessAuditRepository.query(
            org.hisp.dhis.audit.AuditQuery.builder()
                .uid(Set.of(data.get("recordId").asText()))
                .build());
        assertEquals(1, rows.size());
        assertEquals(code, rows.get(0).getCode());
        assertEquals(payload, rows.get(0).getData());
        assertEquals(actor, rows.get(0).getCreatedBy());
      }
    } finally {
      if (oldLogs == null) properties.remove("audit.logger");
      else properties.put("audit.logger", oldLogs);
      if (oldDatabase == null) properties.remove("audit.database");
      else properties.put("audit.database", oldDatabase);
      configuration.removeLogger(log.getName());
      if (previousLogger != null) configuration.addLogger(log.getName(), previousLogger);
      log.getContext().updateLoggers();
      appender.stop();
    }
  }

  private void assertAudit(TrackedEntityAudit expected, TrackedEntityAudit actual) {
    assertEquals(expected.getTrackedEntity(), actual.getTrackedEntity());
    assertEquals(expected.getAuditType(), actual.getAuditType());
    assertEquals(expected.getAccessedBy(), actual.getAccessedBy());
  }
}
