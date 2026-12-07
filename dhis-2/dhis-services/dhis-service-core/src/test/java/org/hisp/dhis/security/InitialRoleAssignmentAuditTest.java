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

import jakarta.persistence.EntityManagerFactory;
import java.util.*;
import org.hibernate.event.spi.*;
import org.hibernate.persister.entity.EntityPersister;
import org.hisp.dhis.user.*;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;

class InitialRoleAssignmentAuditTest {
  private final ApplicationContext context = mock(ApplicationContext.class);
  private final EntityManagerFactory emf = mock(EntityManagerFactory.class);
  private final PreInsertEvent event = mock(PreInsertEvent.class);
  private final EntityPersister persister = mock(EntityPersister.class);
  private final User owner = spy(new User());
  private final UserRole role = spy(new UserRole());

  @BeforeEach
  void setup() {
    owner.setUid("MemberUid01");
    role.setUid("RoleUid0001");
    when(event.getEntity()).thenReturn(owner);
    when(event.getPersister()).thenReturn(persister);
    when(persister.getPropertyNames()).thenReturn(new String[] {"password", "userRoles", "secret"});
    when(event.getState())
        .thenReturn(new Object[] {"private-hash", Set.of(role), "private-secret"});
    CurrentUserUtil.injectUserInSecurityContext(UserDetails.empty().uid("ActorUid001").build());
  }

  @AfterEach
  void cleanup() {
    CurrentUserUtil.clearSecurityContext();
  }

  @Test
  void insertCapturesOnlyCopiedRoleUidsAndNeverVetoes() {
    assertFalse(listener().onPreInsert(event));
    var change = change();
    assertEquals(
        RoleAssignmentMutationEvent.StateScope.PRE_ENTITY_INSERT_ROLE_SET, change.getStateScope());
    assertEquals("MemberUid01", change.getSubjectUid());
    assertEquals("ActorUid001", change.getActorUid());
    assertEquals(List.of("RoleUid0001"), change.getAddedRoleUids());
    assertTrue(change.getRemovedRoleUids().isEmpty());
    role.setUid("OtherUid001");
    assertEquals(List.of("RoleUid0001"), change.getAddedRoleUids());
    verify(owner, never()).getUserRoles();
    verify(owner, never()).getPassword();
    verify(owner, never()).getSecret();
    verify(role, never()).getName();
    verify(role, never()).getAuthorities();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {
        "WRONG_ENTITY",
        "NO_UID",
        "NO_PROPERTY",
        "NO_STATE",
        "SHORT_STATE",
        "NO_ROLES",
        "EMPTY_ROLES",
        "BAD_ROLE",
        "BAD_ROLE_UID"
      })
  void missingOrUnrelatedEvidenceDoesNotInventAssignments(String missing) {
    switch (missing) {
      case "WRONG_ENTITY" -> when(event.getEntity()).thenReturn(new UserGroup());
      case "NO_UID" -> owner.setUid(null);
      case "NO_PROPERTY" ->
          when(persister.getPropertyNames()).thenReturn(new String[] {"password"});
      case "NO_STATE" -> when(event.getState()).thenReturn(null);
      case "SHORT_STATE" -> when(event.getState()).thenReturn(new Object[0]);
      case "NO_ROLES" -> when(event.getState()).thenReturn(new Object[] {"private-hash", null});
      case "EMPTY_ROLES" ->
          when(event.getState()).thenReturn(new Object[] {"private-hash", Set.of()});
      case "BAD_ROLE" ->
          when(event.getState()).thenReturn(new Object[] {"private-hash", Set.of("private-role")});
      case "BAD_ROLE_UID" -> role.setUid(null);
    }
    assertFalse(listener().onPreInsert(event));
    verifyNoInteractions(context);
  }

  @Test
  void missingCallerIsUnresolved() {
    CurrentUserUtil.clearSecurityContext();
    assertFalse(listener().onPreInsert(event));
    assertNull(change().getActorUid());
  }

  @Test
  void publisherFailureCannotVetoTheUserInsert() {
    doThrow(new IllegalStateException("private-provider"))
        .when(context)
        .publishEvent(any(RoleAssignmentMutationEvent.class));
    assertFalse(listener().onPreInsert(event));
  }

  @Test
  void registersOnceOnPreInsertWithoutChangingOtherListenerGroups() {
    var factory = mock(org.hibernate.internal.SessionFactoryImpl.class);
    var services = mock(org.hibernate.service.spi.ServiceRegistryImplementor.class);
    var registry = mock(org.hibernate.event.service.spi.EventListenerRegistry.class);
    @SuppressWarnings("unchecked")
    org.hibernate.event.service.spi.EventListenerGroup<PreInsertEventListener> group =
        mock(org.hibernate.event.service.spi.EventListenerGroup.class);
    when(emf.unwrap(org.hibernate.internal.SessionFactoryImpl.class)).thenReturn(factory);
    when(factory.getServiceRegistry()).thenReturn(services);
    when(services.getService(org.hibernate.event.service.spi.EventListenerRegistry.class))
        .thenReturn(registry);
    when(registry.getEventListenerGroup(EventType.PRE_INSERT)).thenReturn(group);
    var listener = listener();
    when(group.listeners()).thenReturn(List.of(), List.of(listener));
    listener.register();
    listener.register();
    verify(group).appendListener(listener);
  }

  private InitialRoleAssignmentAuditListener listener() {
    return new InitialRoleAssignmentAuditListener(emf, context);
  }

  private RoleAssignmentMutationEvent change() {
    var captor = ArgumentCaptor.forClass(RoleAssignmentMutationEvent.class);
    verify(context).publishEvent(captor.capture());
    return captor.getValue();
  }
}
