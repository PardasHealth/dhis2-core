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

class JobStartStoreTest {
  private final EntityManager em = mock(EntityManager.class);
  private final Session session = mock(Session.class);
  private final SessionFactoryImplementor factory = mock(SessionFactoryImplementor.class);
  private final StatelessSession stateless = mock(StatelessSession.class);
  private final Transaction transaction = mock(Transaction.class);
  private final NativeQuery query = mock(NativeQuery.class, RETURNS_SELF);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private HibernateJobConfigurationStore store;

  @BeforeEach
  void setup() {
    when(em.unwrap(Session.class)).thenReturn(session);
    when(session.getSessionFactory()).thenReturn(factory);
    when(factory.openStatelessSession()).thenReturn(stateless);
    when(stateless.beginTransaction()).thenReturn(transaction);
    when(stateless.createNativeQuery(anyString())).thenReturn(query);
    when(stateless.isOpen()).thenReturn(true);
    when(transaction.isActive()).thenReturn(true);
    store =
        new HibernateJobConfigurationStore(
            em, mock(JdbcTemplate.class), publisher, mock(AclService.class));
  }

  @Test
  void positiveWritePublishesOnlyAfterCommitAndSessionClose() {
    when(query.executeUpdate()).thenReturn(1);
    assertTrue(store.tryStart(UID.of("JobStart001")));
    var event = org.mockito.ArgumentCaptor.forClass(JobStartEvent.class);
    var order = inOrder(transaction, stateless, publisher);
    order.verify(transaction).commit();
    order.verify(stateless).close();
    order.verify(publisher).publishEvent(event.capture());
    assertEquals("JobStart001", event.getValue().getSubjectUid());
    assertSame(publisher, event.getValue().getSource());
  }

  @Test
  void zeroRowsDoNotPublish() {
    assertFalse(store.tryStart(UID.of("JobStart001")));
    verifyNoInteractions(publisher);
  }

  @Test
  void statementFailureDoesNotPublish() {
    when(query.executeUpdate()).thenThrow(new IllegalStateException("private SQL detail"));
    assertFalse(store.tryStart(UID.of("JobStart001")));
    verify(transaction).rollback();
    verifyNoInteractions(publisher);
  }

  @Test
  void commitFailureDoesNotInventAcceptedStart() {
    when(query.executeUpdate()).thenReturn(1);
    doThrow(new IllegalStateException("private commit detail")).when(transaction).commit();
    assertFalse(store.tryStart(UID.of("JobStart001")));
    verifyNoInteractions(publisher);
  }

  @Test
  void collectorFailureDoesNotChangeCommittedAdmissionResult() {
    when(query.executeUpdate()).thenReturn(1);
    doThrow(new IllegalStateException("private collection detail"))
        .when(publisher)
        .publishEvent(any(JobStartEvent.class));
    assertTrue(store.tryStart(UID.of("JobStart001")));
    verify(transaction).commit();
    verify(transaction, never()).rollback();
  }
}
