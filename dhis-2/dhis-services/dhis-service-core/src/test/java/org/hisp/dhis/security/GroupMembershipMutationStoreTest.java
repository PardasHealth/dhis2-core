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
import org.hisp.dhis.common.UID;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.user.hibernate.HibernateUserGroupStore;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;

class GroupMembershipMutationStoreTest {
  private final EntityManager em = mock(EntityManager.class);
  private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final Session session = mock(Session.class);
  private final UID group = UID.of("GroupUid001"),
      member = UID.of("MemberUid01"),
      actor = UID.of("ActorUid001");
  private final org.hibernate.engine.spi.SessionFactoryImplementor factory =
      mock(org.hibernate.engine.spi.SessionFactoryImplementor.class);
  private final org.hibernate.engine.jdbc.spi.JdbcServices services =
      mock(org.hibernate.engine.jdbc.spi.JdbcServices.class);
  private HibernateUserGroupStore store;

  @BeforeEach
  void setup() {
    when(em.unwrap(Session.class)).thenReturn(session);
    when(factory.unwrap(org.hibernate.engine.spi.SessionFactoryImplementor.class))
        .thenReturn(factory);
    when(factory.getJdbcServices()).thenReturn(services);
    when(services.getDialect()).thenReturn(new org.hibernate.dialect.PostgreSQL95Dialect());
    when(session.getSessionFactory()).thenReturn(factory);
    when(factory.getCache()).thenReturn(mock(org.hibernate.cache.spi.CacheImplementor.class));
    when(jdbc.queryForObject(anyString(), eq(Long.class), any())).thenReturn(1L);
    store = spy(new HibernateUserGroupStore(em, jdbc, publisher, mock(AclService.class)));
    doNothing().when(store).updateLastUpdated(any(UID.class), any(UID.class));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "true,0", "false,0", "true,1", "false,1", "true,2", "false,2"
  })
  void onlyPositiveSqlChangesPublishOneSafePair(boolean add, int rows) {
    when(jdbc.update(anyString(), eq(group.getValue()), eq(member.getValue()))).thenReturn(rows);
    assertEquals(rows > 0, change(add));
    if (rows == 0) {
      verifyNoInteractions(publisher);
      verify(store, never()).updateLastUpdated(any(), any());
    } else {
      var event = event();
      assertEquals(rows, event.getAffectedRows());
      assertEquals(
          add
              ? GroupMembershipMutationEvent.Operation.ADD_MEMBER
              : GroupMembershipMutationEvent.Operation.REMOVE_MEMBER,
          event.getOperation());
      verify(store).updateLastUpdated(group, actor);
    }
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void sqlFailureDoesNotPublishAChange(boolean add) {
    when(jdbc.update(anyString(), eq(group.getValue()), eq(member.getValue())))
        .thenThrow(new IllegalStateException("fixture-private-sql"));
    assertThrows(IllegalStateException.class, () -> change(add));
    verifyNoInteractions(publisher);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void cacheFailureStillHasTheAlreadyObservedSqlChange(boolean add) {
    when(jdbc.update(anyString(), eq(group.getValue()), eq(member.getValue()))).thenReturn(1);
    when(session.getSessionFactory()).thenThrow(new IllegalStateException("fixture-private-cache"));
    assertThrows(IllegalStateException.class, () -> change(add));
    assertEquals(1, event().getAffectedRows());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void timestampFailureStillHasTheAlreadyObservedSqlChange(boolean add) {
    when(jdbc.update(anyString(), eq(group.getValue()), eq(member.getValue()))).thenReturn(1);
    doThrow(new IllegalStateException("fixture-private-timestamp"))
        .when(store)
        .updateLastUpdated(group, actor);
    assertThrows(IllegalStateException.class, () -> change(add));
    assertEquals(1, event().getAffectedRows());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "0,false", "1,false", "2,false", "0,true", "1,true", "2,true"
  })
  void bulkDeletionPublishesOnlyReturnedPairRows(int count, boolean h2) {
    if (h2) when(services.getDialect()).thenReturn(new org.hibernate.dialect.H2Dialect());
    var deleted = java.util.List.of("GroupUid001", "GroupUid002").subList(0, count);
    when(jdbc.queryForList(anyString(), eq(String.class), eq(member.getValue())))
        .thenReturn(deleted);
    store.removeAllMemberships(member);
    if (count == 0) verifyNoInteractions(publisher);
    else {
      var events = ArgumentCaptor.forClass(GroupMembershipMutationEvent.class);
      verify(publisher, times(count)).publishEvent(events.capture());
      assertEquals(
          deleted,
          events.getAllValues().stream().map(GroupMembershipMutationEvent::getGroupUid).toList());
      for (var event : events.getAllValues()) {
        assertEquals(member.getValue(), event.getSubjectUid());
        assertNull(event.getActorUid());
        assertEquals(
            GroupMembershipMutationEvent.Operation.REMOVE_ALL_MEMBERSHIPS, event.getOperation());
        assertEquals(1, event.getAffectedRows());
      }
    }
    verify(store, never()).updateLastUpdated(any(), any());
  }

  @Test
  void bulkSqlFailureDoesNotPublishCandidateMemberships() {
    when(jdbc.queryForList(anyString(), eq(String.class), eq(member.getValue())))
        .thenThrow(new IllegalStateException("fixture-private-sql"));
    assertThrows(IllegalStateException.class, () -> store.removeAllMemberships(member));
    verifyNoInteractions(publisher);
  }

  private boolean change(boolean add) {
    return add ? store.addMember(group, member, actor) : store.removeMember(group, member, actor);
  }

  private GroupMembershipMutationEvent event() {
    var capture = ArgumentCaptor.forClass(GroupMembershipMutationEvent.class);
    verify(publisher).publishEvent(capture.capture());
    var event = capture.getValue();
    assertSame(publisher, event.getSource());
    assertEquals(member.getValue(), event.getSubjectUid());
    assertEquals(group.getValue(), event.getGroupUid());
    assertEquals(actor.getValue(), event.getActorUid());
    return event;
  }
}
