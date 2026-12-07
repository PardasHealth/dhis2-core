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

import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.hibernate.StatelessSession;
import org.hibernate.Transaction;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.query.NativeQuery;
import org.hisp.dhis.common.UID;
import org.hisp.dhis.scheduling.HibernateJobConfigurationStore;
import org.hisp.dhis.security.acl.AclService;
import org.junit.jupiter.api.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;

class JobFinishStoreTest {
  private final EntityManager em = mock(EntityManager.class);
  private final Session session = mock(Session.class);
  private final SessionFactoryImplementor factory = mock(SessionFactoryImplementor.class);
  private final StatelessSession stateless =
      mock(
          StatelessSession.class,
          withSettings()
              .extraInterfaces(org.hibernate.engine.spi.SharedSessionContractImplementor.class));
  private final Transaction transaction = mock(Transaction.class);
  private final NativeQuery query =
      mock(org.hibernate.query.spi.NativeQueryImplementor.class, RETURNS_SELF);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private HibernateJobConfigurationStore store;

  @BeforeEach
  void setup() {
    when(em.unwrap(Session.class)).thenReturn(session);
    when(session.getSessionFactory()).thenReturn(factory);
    when(factory.openStatelessSession()).thenReturn(stateless);
    when(((org.hibernate.engine.spi.SharedSessionContractImplementor) stateless).getFactory())
        .thenReturn(factory);
    var metamodel = mock(org.hibernate.metamodel.spi.MetamodelImplementor.class);
    when(factory.getMetamodel()).thenReturn(metamodel);
    when(metamodel.entityPersisters()).thenReturn(java.util.Map.of());
    when(factory.unwrap(SessionFactoryImplementor.class)).thenReturn(factory);
    var jdbcServices = mock(org.hibernate.engine.jdbc.spi.JdbcServices.class);
    when(factory.getJdbcServices()).thenReturn(jdbcServices);
    when(jdbcServices.getDialect()).thenReturn(new org.hibernate.dialect.PostgreSQL95Dialect());
    when(stateless.beginTransaction()).thenReturn(transaction);
    when(stateless.createNativeQuery(anyString())).thenReturn(query);
    when(query.getSynchronizedQuerySpaces())
        .thenReturn(java.util.List.of("qualified.jobconfiguration"));
    when(stateless.isOpen()).thenReturn(true);
    when(transaction.isActive()).thenReturn(true);
    store =
        new HibernateJobConfigurationStore(
            em, mock(JdbcTemplate.class), publisher, mock(AclService.class));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void positiveWritePublishesOnlyAfterCommitAndSessionClose(boolean h2) {
    if (h2)
      when(factory.getJdbcServices().getDialect())
          .thenReturn(new org.hibernate.dialect.H2Dialect());
    when(query.getResultList()).thenReturn(java.util.List.of("STOPPED"));
    assertTrue(
        store.tryFinish(UID.of("JobStart001"), org.hisp.dhis.scheduling.JobStatus.COMPLETED));
    var event = org.mockito.ArgumentCaptor.forClass(JobFinishEvent.class);
    var order = inOrder(transaction, stateless, publisher);
    order.verify(transaction).commit();
    order.verify(stateless).close();
    order.verify(publisher).publishEvent(event.capture());
    assertEquals("JobStart001", event.getValue().getSubjectUid());
    assertSame(publisher, event.getValue().getSource());
    assertEquals(
        org.hisp.dhis.scheduling.JobStatus.COMPLETED, event.getValue().getRequestedStatus());
    assertEquals(org.hisp.dhis.scheduling.JobStatus.STOPPED, event.getValue().getDatabaseStatus());
    var sql = org.mockito.ArgumentCaptor.forClass(String.class);
    verify(stateless).createNativeQuery(sql.capture());
    verify(query).getSynchronizedQuerySpaces();
    assertTrue(sql.getValue().contains(h2 ? "FINAL TABLE" : "RETURNING lastexecutedstatus"));
  }

  @Test
  void zeroRowsDoNotPublish() {
    assertFalse(
        store.tryFinish(UID.of("JobStart001"), org.hisp.dhis.scheduling.JobStatus.COMPLETED));
    verifyNoInteractions(publisher);
  }

  @Test
  void statementFailureDoesNotPublish() {
    when(query.getResultList()).thenThrow(new IllegalStateException("private SQL detail"));
    assertFalse(
        store.tryFinish(UID.of("JobStart001"), org.hisp.dhis.scheduling.JobStatus.COMPLETED));
    verify(transaction).rollback();
    verifyNoInteractions(publisher);
  }

  @Test
  void commitFailureDoesNotInventAcceptedFinish() {
    when(query.getResultList()).thenReturn(java.util.List.of("STOPPED"));
    doThrow(new IllegalStateException("private commit detail")).when(transaction).commit();
    assertFalse(
        store.tryFinish(UID.of("JobStart001"), org.hisp.dhis.scheduling.JobStatus.COMPLETED));
    verifyNoInteractions(publisher);
  }

  @Test
  void collectorFailureDoesNotChangeCommittedFinishResult() {
    when(query.getResultList()).thenReturn(java.util.List.of("STOPPED"));
    doThrow(new IllegalStateException("private collection detail"))
        .when(publisher)
        .publishEvent(any(JobFinishEvent.class));
    assertTrue(
        store.tryFinish(UID.of("JobStart001"), org.hisp.dhis.scheduling.JobStatus.COMPLETED));
    verify(transaction).commit();
    verify(transaction, never()).rollback();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"private-unexpected-status", ""})
  void unexpectedReturnedTextIsNotCopiedIntoTheEvent(String returned) {
    when(query.getResultList()).thenReturn(java.util.List.of(returned));
    assertTrue(store.tryFinish(UID.of("JobStart001"), org.hisp.dhis.scheduling.JobStatus.FAILED));
    var event = org.mockito.ArgumentCaptor.forClass(JobFinishEvent.class);
    verify(publisher).publishEvent(event.capture());
    assertNull(event.getValue().getDatabaseStatus());
  }
}
