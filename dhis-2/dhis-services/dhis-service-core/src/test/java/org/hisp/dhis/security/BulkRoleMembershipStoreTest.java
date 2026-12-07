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
import java.util.*;
import org.hibernate.Session;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hisp.dhis.common.UID;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.user.hibernate.HibernateUserRoleStore;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;

class BulkRoleMembershipStoreTest {
  private final EntityManager em = mock(EntityManager.class);
  private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final Session session = mock(Session.class);
  private final SessionFactoryImplementor factory = mock(SessionFactoryImplementor.class);
  private final org.hibernate.engine.jdbc.spi.JdbcServices services =
      mock(org.hibernate.engine.jdbc.spi.JdbcServices.class);
  private HibernateUserRoleStore store;

  @BeforeEach
  void setup() {
    when(em.unwrap(Session.class)).thenReturn(session);
    when(session.getSessionFactory()).thenReturn(factory);
    when(factory.unwrap(SessionFactoryImplementor.class)).thenReturn(factory);
    when(factory.getJdbcServices()).thenReturn(services);
    when(services.getDialect()).thenReturn(new org.hibernate.dialect.PostgreSQL95Dialect());
    store = new HibernateUserRoleStore(em, jdbc, publisher, mock(AclService.class));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "0,false", "1,false", "2,false", "0,true", "1,true", "2,true"
  })
  void onlyReturnedRowsGenerateRoleRemovalEvents(int count, boolean h2) {
    if (h2) when(services.getDialect()).thenReturn(new org.hibernate.dialect.H2Dialect());
    var removed = List.of("RoleUid0001", "RoleUid0002").subList(0, count);
    when(jdbc.queryForList(anyString(), eq(String.class), eq("MemberUid01"))).thenReturn(removed);
    store.removeAllMemberships(UID.of("MemberUid01"));
    if (count == 0) verifyNoInteractions(publisher);
    else {
      var events = ArgumentCaptor.forClass(RoleAssignmentMutationEvent.class);
      verify(publisher, times(count)).publishEvent(events.capture());
      assertEquals(
          removed,
          events.getAllValues().stream().map(event -> event.getRemovedRoleUids().get(0)).toList());
      for (var event : events.getAllValues()) {
        assertEquals("MemberUid01", event.getSubjectUid());
        assertNull(event.getActorUid());
        assertEquals(1, event.getAffectedRows());
        assertEquals(
            RoleAssignmentMutationEvent.StateScope.SQL_BULK_DELETE_RETURNED_ROW,
            event.getStateScope());
      }
    }
  }

  @Test
  void unavailableRoleLookupStillRepresentsTheKnownDeletedRow() {
    when(jdbc.queryForList(anyString(), eq(String.class), eq("MemberUid01")))
        .thenReturn(Collections.singletonList(null));
    store.removeAllMemberships(UID.of("MemberUid01"));
    var events = ArgumentCaptor.forClass(RoleAssignmentMutationEvent.class);
    verify(publisher).publishEvent(events.capture());
    assertTrue(events.getValue().getRemovedRoleUids().isEmpty());
    assertEquals(1, events.getValue().getAffectedRows());
  }

  @Test
  void sqlFailureDoesNotPublishCandidateMemberships() {
    when(jdbc.queryForList(anyString(), eq(String.class), eq("MemberUid01")))
        .thenThrow(new IllegalStateException("private-sql"));
    assertThrows(
        IllegalStateException.class, () -> store.removeAllMemberships(UID.of("MemberUid01")));
    verifyNoInteractions(publisher);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "0,false", "1,false", "2,false", "0,true", "1,true", "2,true"
  })
  void roleCopiesPublishOnlyReturnedRowsWithSourceAndTarget(int count, boolean h2) {
    if (h2) when(services.getDialect()).thenReturn(new org.hibernate.dialect.H2Dialect());
    var copied = List.of("RoleUid0001", "RoleUid0002").subList(0, count);
    when(jdbc.queryForList(
            anyString(), eq(String.class), eq("TargetUid01"), eq("SourceUid01"), eq("TargetUid01")))
        .thenReturn(copied);
    store.copyRoleMemberships(UID.of("SourceUid01"), UID.of("TargetUid01"));
    if (count == 0) verifyNoInteractions(publisher);
    else {
      var events = ArgumentCaptor.forClass(RoleAssignmentMutationEvent.class);
      verify(publisher, times(count)).publishEvent(events.capture());
      assertEquals(
          copied,
          events.getAllValues().stream().map(event -> event.getAddedRoleUids().get(0)).toList());
      for (var event : events.getAllValues()) {
        assertEquals("SourceUid01", event.getSourceSubjectUid());
        assertEquals("TargetUid01", event.getSubjectUid());
        assertNull(event.getActorUid());
        assertTrue(event.getRemovedRoleUids().isEmpty());
        assertEquals(1, event.getAffectedRows());
        assertEquals(
            RoleAssignmentMutationEvent.StateScope.SQL_COPY_RETURNED_ROW, event.getStateScope());
      }
    }
  }

  @Test
  void copiedRowIsNotLostWhenRoleLookupIsUnavailable() {
    when(jdbc.queryForList(
            anyString(), eq(String.class), eq("TargetUid01"), eq("SourceUid01"), eq("TargetUid01")))
        .thenReturn(Collections.singletonList(null));
    store.copyRoleMemberships(UID.of("SourceUid01"), UID.of("TargetUid01"));
    var events = ArgumentCaptor.forClass(RoleAssignmentMutationEvent.class);
    verify(publisher).publishEvent(events.capture());
    assertTrue(events.getValue().getAddedRoleUids().isEmpty());
    assertEquals(1, events.getValue().getAffectedRows());
  }

  @Test
  void failedCopySqlDoesNotPublishCandidateRoles() {
    when(jdbc.queryForList(
            anyString(), eq(String.class), eq("TargetUid01"), eq("SourceUid01"), eq("TargetUid01")))
        .thenThrow(new IllegalStateException("private-sql"));
    assertThrows(
        IllegalStateException.class,
        () -> store.copyRoleMemberships(UID.of("SourceUid01"), UID.of("TargetUid01")));
    verifyNoInteractions(publisher);
  }
}
