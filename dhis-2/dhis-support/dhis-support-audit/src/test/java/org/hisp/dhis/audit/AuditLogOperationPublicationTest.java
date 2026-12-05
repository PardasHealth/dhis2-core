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
package org.hisp.dhis.audit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import org.hisp.dhis.user.UserDetails;
import org.junit.jupiter.api.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class AuditLogOperationPublicationTest {
  private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
  private final JdbcAuditRepository repository = new JdbcAuditRepository(jdbc, new ObjectMapper());
  private final List<AuditLogOperationEvent> events = new ArrayList<>();
  private final ApplicationEventPublisher publisher =
      value -> events.add((AuditLogOperationEvent) value);

  @BeforeEach
  void setup() {
    repository.setApplicationEventPublisher(publisher);
  }

  @AfterEach
  void cleanup() {
    SecurityContextHolder.clearContext();
    if (TransactionSynchronizationManager.isSynchronizationActive())
      TransactionSynchronizationManager.clearSynchronization();
    TransactionSynchronizationManager.setActualTransactionActive(false);
    if (jdbc.getDataSource() != null)
      TransactionSynchronizationManager.unbindResourceIfPossible(jdbc.getDataSource());
  }

  @Test
  void invalidReadPublishesFailureWithoutQueryPayload() {
    assertThrows(IllegalArgumentException.class, () -> repository.query(null));
    assertEquals(1, events.size());
    assertEquals(AuditLogOperationEvent.Operation.QUERY, events.get(0).getOperation());
    assertEquals(AuditLogOperationEvent.Outcome.FAILURE, events.get(0).getOutcome());
    assertEquals(-1, events.get(0).getAffectedRows());
  }

  @Test
  void invalidCountPublishesFailure() {
    assertThrows(IllegalArgumentException.class, () -> repository.count(null));
    assertEquals(AuditLogOperationEvent.Operation.COUNT, events.get(0).getOperation());
  }

  @Test
  void invalidDeletionRetainsOriginalGuardAndPublishesFailure() {
    assertThrows(
        IllegalArgumentException.class, () -> repository.delete(AuditQuery.builder().build()));
    assertEquals(1, events.size());
    assertEquals(AuditLogOperationEvent.Operation.DELETE_QUERY, events.get(0).getOperation());
    assertEquals(AuditLogOperationEvent.Outcome.FAILURE, events.get(0).getOutcome());
    verifyNoInteractions(jdbc);
  }

  @Test
  void autocommitDeletionPublishesOneResultWithActorSnapshot() {
    var principal = mock(UserDetails.class);
    when(principal.getUsername()).thenReturn("actor");
    when(principal.getUid()).thenReturn("Actor123456");
    SecurityContextHolder.getContext()
        .setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    Audit audit = Audit.builder().build();
    audit.setId(7L);
    when(jdbc.update("DELETE FROM audit WHERE auditId=?", 7L)).thenReturn(1);
    repository.delete(audit);
    assertEquals(1, events.size());
    assertEquals("actor", events.get(0).getActor());
    assertEquals("Actor123456", events.get(0).getSubjectUid());
    assertEquals(AuditLogOperationEvent.Outcome.SUCCESS, events.get(0).getOutcome());
    assertEquals(1, events.get(0).getAffectedRows());
    verify(principal, never()).getPassword();
  }

  @Test
  void failedSqlIsPublishedOnceAndOriginalExceptionEscapes() {
    Audit audit = Audit.builder().build();
    audit.setId(7L);
    var failure = new IllegalStateException("fixture-private-sql");
    when(jdbc.update("DELETE FROM audit WHERE auditId=?", 7L)).thenThrow(failure);
    assertSame(failure, assertThrows(IllegalStateException.class, () -> repository.delete(audit)));
    assertEquals(1, events.size());
    assertEquals(AuditLogOperationEvent.Outcome.FAILURE, events.get(0).getOutcome());
  }

  @Test
  void deliveryFailureIsNotReclassifiedAsSqlFailure() {
    Audit audit = Audit.builder().build();
    audit.setId(7L);
    when(jdbc.update("DELETE FROM audit WHERE auditId=?", 7L)).thenReturn(1);
    var delivery = new IllegalStateException("fixture-delivery");
    repository.setApplicationEventPublisher(
        value -> {
          events.add((AuditLogOperationEvent) value);
          throw delivery;
        });
    assertSame(delivery, assertThrows(IllegalStateException.class, () -> repository.delete(audit)));
    assertEquals(1, events.size());
    assertEquals(AuditLogOperationEvent.Outcome.SUCCESS, events.get(0).getOutcome());
  }

  @Test
  void transactionalDeletionWaitsForCompletionAndRetainsActor() throws Exception {
    var source = mock(javax.sql.DataSource.class);
    when(jdbc.getDataSource()).thenReturn(source);
    var connection = mock(Connection.class);
    when(connection.getAutoCommit()).thenReturn(false);
    TransactionSynchronizationManager.bindResource(source, new ConnectionHolder(connection));
    TransactionSynchronizationManager.initSynchronization();
    TransactionSynchronizationManager.setActualTransactionActive(true);
    Audit audit = Audit.builder().build();
    audit.setId(7L);
    when(jdbc.update("DELETE FROM audit WHERE auditId=?", 7L)).thenReturn(1);
    repository.delete(audit);
    assertTrue(events.isEmpty());
    TransactionSynchronizationManager.getSynchronizations()
        .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
    assertEquals(1, events.size());
    assertEquals(AuditLogOperationEvent.Outcome.ROLLED_BACK, events.get(0).getOutcome());
  }

  @Test
  void unavailableTransactionBindingDoesNotInventCommitOutcome() {
    TransactionSynchronizationManager.initSynchronization();
    TransactionSynchronizationManager.setActualTransactionActive(true);
    Audit audit = Audit.builder().build();
    audit.setId(7L);
    when(jdbc.update("DELETE FROM audit WHERE auditId=?", 7L)).thenReturn(1);
    repository.delete(audit);
    assertEquals(AuditLogOperationEvent.Outcome.UNKNOWN, events.get(0).getOutcome());
  }

  @Test
  void standaloneRepositoryWithoutPublisherRetainsBehavior() {
    repository.setApplicationEventPublisher(null);
    assertThrows(IllegalArgumentException.class, () -> repository.query(null));
    assertTrue(events.isEmpty());
  }
}
