/*
 * Copyright (c) 2004-2026, University of Oslo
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.hisp.dhis.audit.*;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.hisp.dhis.setting.SecuritySettingMutationEvent;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;

class SecuritySettingMutationAuditTest {
  private final ApplicationContext owner = mock(ApplicationContext.class);
  private final SecurityAuditPersistence persistence = mock(SecurityAuditPersistence.class);
  private final DhisConfigurationProvider config = mock(DhisConfigurationProvider.class);
  private final ObjectMapper mapper = new ObjectMapper();
  private final Capture capture = new Capture();
  private Logger logger;
  private org.apache.logging.log4j.core.config.LoggerConfig original;

  @BeforeEach
  void setup() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(true);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(true);
    logger = (Logger) LogManager.getLogger(SecuritySettingMutationAuditListener.class);
    var configuration = logger.getContext().getConfiguration();
    original = configuration.getLoggers().get(logger.getName());
    var isolated =
        new org.apache.logging.log4j.core.config.LoggerConfig(logger.getName(), Level.INFO, false);
    capture.start();
    isolated.addAppender(capture, null, null);
    configuration.addLogger(logger.getName(), isolated);
    logger.getContext().updateLoggers();
  }

  @AfterEach
  void restore() {
    org.hisp.dhis.user.CurrentUserUtil.clearSecurityContext();
    if (org.springframework.transaction.support.TransactionSynchronizationManager
        .isSynchronizationActive())
      org.springframework.transaction.support.TransactionSynchronizationManager
          .clearSynchronization();
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setActualTransactionActive(false);
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setCurrentTransactionReadOnly(false);
    var configuration = logger.getContext().getConfiguration();
    configuration.removeLogger(logger.getName());
    if (original != null) configuration.addLogger(logger.getName(), original);
    logger.getContext().updateLoggers();
    capture.stop();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(ints = {0, 1, 2})
  void completionIsDeferredAndUsesTheReportedTransactionOutcome(int status) throws Exception {
    transaction(false);
    listener().onApplicationEvent(event(owner));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
    complete(status);
    Audit audit = record();
    var data = mapper.readTree(audit.getData());
    assertEquals(
        switch (status) {
          case 0 -> "COMMITTED";
          case 1 -> "ROLLED_BACK";
          default -> "COMPLETION_UNKNOWN";
        },
        data.get("outcome").asText());
    assertEquals("AE-054", audit.getCode());
    assertEquals("SYSTEM", audit.getCreatedBy());
    assertEquals("minPasswordLength", data.get("settingKey").asText());
    assertFalse(data.get("initiatorVerified").asBoolean());
    assertEquals("ENCLOSING_SPRING_TRANSACTION", data.get("completionScope").asText());
    assertEquals(List.of("SECURITY_AUDIT_RECORD " + audit.getData()), capture.messages);
  }

  @Test
  void absenceOfTransactionOrTargetDoesNotInventVerification() throws Exception {
    listener().onApplicationEvent(new SecuritySettingMutationEvent(owner, "minPasswordLength", 1));
    var data = mapper.readTree(record().getData());
    assertEquals("TRANSACTION_UNVERIFIED", data.get("outcome").asText());
    assertFalse(data.get("transactionObserved").asBoolean());
    assertEquals("ALLOWLISTED_SETTING_KEY", data.get("targetSource").asText());
  }

  @Test
  void readOnlyCompletionIsNotAnOrdinaryCommittedChange() throws Exception {
    transaction(true);
    listener().onApplicationEvent(event(owner));
    complete(0);
    assertEquals(
        "COMMITTED_READ_ONLY_CONTEXT", mapper.readTree(record().getData()).get("outcome").asText());
  }

  @Test
  void savepointRollbackDoesNotBecomeACommittedMutation() throws Exception {
    transaction(false);
    listener().onApplicationEvent(event(owner));
    org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations()
        .forEach(s -> s.savepointRollback(new Object()));
    complete(0);
    assertEquals(
        "SAVEPOINT_ROLLBACK_OBSERVED", mapper.readTree(record().getData()).get("outcome").asText());
  }

  @Test
  void foreignContextCannotDuplicateTheRecord() {
    listener().onApplicationEvent(event(new Object()));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void individualSinkFlagsAreRespected(boolean loggerOnly) {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(loggerOnly);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(!loggerOnly);
    listener().onApplicationEvent(event(owner));
    if (loggerOnly) {
      verifyNoInteractions(persistence);
      assertEquals(1, capture.messages.size());
    } else {
      assertNotNull(record());
      assertTrue(capture.messages.isEmpty());
    }
  }

  @Test
  void disabledSinksStayDisabled() {
    when(config.isEnabled(ConfigurationKey.AUDIT_LOGGER)).thenReturn(false);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(false);
    listener().onApplicationEvent(event(owner));
    verifyNoInteractions(persistence);
    assertTrue(capture.messages.isEmpty());
  }

  @Test
  void asyncMulticasterCannotLoseTheCompletionRegistration() {
    transaction(false);
    var multicaster = new org.springframework.context.event.SimpleApplicationEventMulticaster();
    List<Runnable> queued = new ArrayList<>();
    multicaster.setTaskExecutor(queued::add);
    multicaster.addApplicationListener(listener());
    multicaster.multicastEvent(event(owner));
    assertTrue(queued.isEmpty());
    verifyNoInteractions(persistence);
    complete(0);
    assertNotNull(record());
  }

  @Test
  void storageFailureIsVisibleWithoutPrivateCause() {
    doThrow(new IllegalStateException("fixture-private-store")).when(persistence).persist(any());
    var failure =
        assertThrows(
            IllegalStateException.class, () -> listener().onApplicationEvent(event(owner)));
    assertNull(failure.getCause());
    assertTrue(
        capture.messages.stream().anyMatch(m -> m.contains("SECURITY_AUDIT_STORAGE_FAILURE")));
    assertFalse(capture.messages.stream().anyMatch(m -> m.contains("fixture-private")));
  }

  @Test
  void serializationFailureCannotLeakOrReachPersistence() throws Exception {
    var broken = mock(ObjectMapper.class);
    when(broken.writeValueAsString(any()))
        .thenThrow(
            new com.fasterxml.jackson.core.JsonProcessingException("fixture-private-codec") {});
    var failure =
        assertThrows(
            IllegalStateException.class,
            () ->
                new SecuritySettingMutationAuditListener(owner, persistence, config, broken)
                    .onApplicationEvent(event(owner)));
    assertNull(failure.getCause());
    verifyNoInteractions(persistence);
    assertEquals(
        List.of("SECURITY_AUDIT_SERIALIZATION_FAILURE eventId=AE-054 action=FAIL_EVENT"),
        capture.messages);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {
        "minPasswordLength",
        "maxPasswordLength",
        "keyAccountRecovery",
        "keyLockMultipleFailedLogins",
        "keyCanGrantOwnUserAuthorityGroups"
      })
  void onlyAllowlistedKeyAndCountReachCanonicalRecords(String key) throws Exception {
    listener().onApplicationEvent(new SecuritySettingMutationEvent(owner, key, 1));
    var data = mapper.readTree(record().getData());
    assertEquals(key, data.get("settingKey").asText());
    assertEquals(1, data.get("affectedRows").asInt());
    assertEquals("PUT_REQUEST", data.get("operation").asText());
    assertEquals("SQL_SETTING_PUT_RESULT", data.get("stateScope").asText());
    assertFalse(data.has("value"));
    assertFalse(data.has("password"));
    assertFalse(data.has("settings"));
    assertFalse(data.has("actorUid"));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(ints = {0, -1})
  void nonpositiveSqlRowsCannotBeDeclaredAsAWrite(int rows) {
    assertThrows(
        IllegalArgumentException.class,
        () -> new SecuritySettingMutationEvent(owner, "minPasswordLength", rows));
  }

  @Test
  void arbitraryOrConfidentialKeysCannotBecomeCanonicalSettingTargets() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new SecuritySettingMutationEvent(owner, "private-setting-marker", 1));
    assertThrows(
        IllegalArgumentException.class,
        () -> new SecuritySettingMutationEvent(owner, "keyEmailPassword", 1));
  }

  @Test
  void nativeCallerUidIsCapturedBeforeCompletionClearsTheContext() throws Exception {
    transaction(false);
    org.hisp.dhis.user.CurrentUserUtil.injectUserInSecurityContext(
        org.hisp.dhis.user.UserDetails.empty().uid("ActorUid001").build());
    listener().onApplicationEvent(event(owner));
    org.hisp.dhis.user.CurrentUserUtil.clearSecurityContext();
    complete(0);
    var data = mapper.readTree(record().getData());
    assertEquals("ActorUid001", data.get("actorUid").asText());
    assertEquals("NATIVE_SECURITY_CONTEXT_UID_AT_SETTING_WRITE", data.get("actorSource").asText());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(ints = {0, 1, 2})
  void deletedRowsHaveTheirOwnScopeAndCompletionLabels(int status) throws Exception {
    transaction(false);
    listener()
        .onApplicationEvent(
            new SecuritySettingMutationEvent(
                owner, "minPasswordLength", 1, SecuritySettingMutationEvent.Operation.DELETE));
    verifyNoInteractions(persistence);
    complete(status);
    var audit = record();
    var data = mapper.readTree(audit.getData());
    assertEquals("DELETE", data.get("operation").asText());
    assertEquals("SQL_SETTING_DELETE_RETURNED_ROW", data.get("stateScope").asText());
    assertEquals("SQL_SETTING_DELETE_RETURNED_ROW", audit.getAttributes().get("stateScope"));
    assertEquals(
        status == 0 ? "COMMITTED" : status == 1 ? "ROLLED_BACK" : "COMPLETION_UNKNOWN",
        data.get("outcome").asText());
    assertFalse(data.has("value"));
    assertFalse(data.has("settings"));
  }

  private void transaction(boolean readOnly) {
    org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setActualTransactionActive(true);
    org.springframework.transaction.support.TransactionSynchronizationManager
        .setCurrentTransactionReadOnly(readOnly);
  }

  private void complete(int status) {
    org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations()
        .forEach(s -> s.afterCompletion(status));
  }

  private SecuritySettingMutationAuditListener listener() {
    return new SecuritySettingMutationAuditListener(owner, persistence, config, mapper);
  }

  private SecuritySettingMutationEvent event(Object source) {
    return new SecuritySettingMutationEvent(source, "minPasswordLength", 1);
  }

  private Audit record() {
    var captor = ArgumentCaptor.forClass(Audit.class);
    verify(persistence).persist(captor.capture());
    return captor.getValue();
  }

  private static final class Capture extends AbstractAppender {
    final List<String> messages = new ArrayList<>();

    Capture() {
      super("afta-group-membership-capture", null, null, true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
      messages.add(event.getMessage().getFormattedMessage());
    }
  }
}
