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
import org.hibernate.collection.internal.PersistentSet;
import org.hibernate.engine.spi.CollectionEntry;
import org.hibernate.engine.spi.PersistenceContext;
import org.hibernate.event.spi.*;
import org.hisp.dhis.user.*;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;

class RoleAssignmentCollectionAuditTest {
  private final ApplicationContext context = mock(ApplicationContext.class);
  private final EntityManagerFactory emf = mock(EntityManagerFactory.class);
  private final PreCollectionUpdateEvent event = mock(PreCollectionUpdateEvent.class);
  private final PersistentSet collection = mock(PersistentSet.class);
  private final EventSource session = mock(EventSource.class);
  private final PersistenceContext persistenceContext = mock(PersistenceContext.class);
  private final CollectionEntry entry = mock(CollectionEntry.class);
  private final User owner = spy(new User());
  private final UserRole first = role("RoleUid0001");
  private final UserRole second = role("RoleUid0002");

  @BeforeEach
  void setup() {
    owner.setUid("MemberUid01");
    when(event.getCollection()).thenReturn(collection);
    when(collection.getRole()).thenReturn(User.class.getName() + ".userRoles");
    when(event.getAffectedOwnerOrNull()).thenReturn(owner);
    when(event.getSession()).thenReturn(session);
    when(session.getPersistenceContext()).thenReturn(persistenceContext);
    when(persistenceContext.getCollectionEntry(collection)).thenReturn(entry);
    CurrentUserUtil.injectUserInSecurityContext(UserDetails.empty().uid("ActorUid001").build());
  }

  @AfterEach
  void cleanup() {
    CurrentUserUtil.clearSecurityContext();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"ADD", "REMOVE", "REPLACE"})
  void capturesPairDeltaEvenWhenCollectionSizesMatch(String operation) {
    var previous = "ADD".equals(operation) ? Map.of() : Map.of(first, first);
    var current = "REMOVE".equals(operation) ? Set.of() : Set.of(second);
    when(entry.getSnapshot()).thenReturn(new HashMap<>(previous));
    when(collection.iterator()).thenAnswer(i -> current.iterator());
    listener().onPreUpdateCollection(event);
    var captor = ArgumentCaptor.forClass(RoleAssignmentMutationEvent.class);
    verify(context).publishEvent(captor.capture());
    var change = captor.getValue();
    assertEquals("MemberUid01", change.getSubjectUid());
    assertEquals("ActorUid001", change.getActorUid());
    assertEquals(
        "REMOVE".equals(operation) ? List.of() : List.of("RoleUid0002"), change.getAddedRoleUids());
    assertEquals(
        "ADD".equals(operation) ? List.of() : List.of("RoleUid0001"), change.getRemovedRoleUids());
    verify(owner, never()).getPassword();
    verify(owner, never()).getUsername();
    verify(first, never()).getName();
    verify(first, never()).getAuthorities();
  }

  @Test
  void unchangedIdentityIsNotAChange() {
    when(entry.getSnapshot()).thenReturn(new HashMap<>(Map.of(first, first)));
    when(collection.iterator()).thenAnswer(i -> Set.of(first).iterator());
    listener().onPreUpdateCollection(event);
    verifyNoInteractions(context);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {
        "WRONG_ROLE",
        "NO_OWNER",
        "NO_ENTRY",
        "NO_SNAPSHOT",
        "BAD_SNAPSHOT",
        "BAD_MEMBER",
        "NO_UID"
      })
  void missingEvidenceDoesNotInventEmptyMemberships(String missing) {
    when(entry.getSnapshot()).thenReturn(new HashMap<>(Map.of(first, first)));
    when(collection.iterator()).thenAnswer(i -> Set.of(second).iterator());
    switch (missing) {
      case "WRONG_ROLE" -> when(collection.getRole()).thenReturn(User.class.getName() + ".groups");
      case "NO_OWNER" -> when(event.getAffectedOwnerOrNull()).thenReturn(null);
      case "NO_ENTRY" -> when(persistenceContext.getCollectionEntry(collection)).thenReturn(null);
      case "NO_SNAPSHOT" -> when(entry.getSnapshot()).thenReturn(null);
      case "BAD_SNAPSHOT" -> when(entry.getSnapshot()).thenReturn(new ArrayList<>());
      case "BAD_MEMBER" ->
          when(collection.iterator()).thenAnswer(i -> Set.of("private-name").iterator());
      case "NO_UID" -> second.setUid(null);
    }
    listener().onPreUpdateCollection(event);
    verifyNoInteractions(context);
  }

  @Test
  void missingSecurityContextIsUnresolved() {
    CurrentUserUtil.clearSecurityContext();
    when(entry.getSnapshot()).thenReturn(new HashMap<>());
    when(collection.iterator()).thenAnswer(i -> Set.of(first).iterator());
    listener().onPreUpdateCollection(event);
    var captor = ArgumentCaptor.forClass(RoleAssignmentMutationEvent.class);
    verify(context).publishEvent(captor.capture());
    assertNull(captor.getValue().getActorUid());
  }

  @Test
  void observerFailureDoesNotChangeTheMutationContract() {
    when(event.getCollection()).thenThrow(new IllegalStateException("private-provider"));
    assertDoesNotThrow(() -> listener().onPreUpdateCollection(event));
    verifyNoInteractions(context);
  }

  @Test
  void registersOneListenerOnTheActualPreCollectionGroup() {
    var factory = mock(org.hibernate.internal.SessionFactoryImpl.class);
    var services = mock(org.hibernate.service.spi.ServiceRegistryImplementor.class);
    var registry = mock(org.hibernate.event.service.spi.EventListenerRegistry.class);
    @SuppressWarnings("unchecked")
    org.hibernate.event.service.spi.EventListenerGroup<PreCollectionUpdateEventListener> group =
        mock(org.hibernate.event.service.spi.EventListenerGroup.class);
    when(emf.unwrap(org.hibernate.internal.SessionFactoryImpl.class)).thenReturn(factory);
    when(factory.getServiceRegistry()).thenReturn(services);
    when(services.getService(org.hibernate.event.service.spi.EventListenerRegistry.class))
        .thenReturn(registry);
    when(registry.getEventListenerGroup(EventType.PRE_COLLECTION_UPDATE)).thenReturn(group);
    var listener = listener();
    when(group.listeners()).thenReturn(List.of(), List.of(listener));
    listener.register();
    listener.register();
    verify(group).appendListener(listener);
  }

  private RoleAssignmentCollectionAuditListener listener() {
    return new RoleAssignmentCollectionAuditListener(emf, context);
  }

  private UserRole role(String uid) {
    var role = spy(new UserRole());
    role.setUid(uid);
    return role;
  }
}
