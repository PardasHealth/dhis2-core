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
import org.hisp.dhis.user.sharing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationContext;

class SharingPermissionUpdateProducerTest {
  private final EntityManagerFactory emf = mock(EntityManagerFactory.class);
  private final ApplicationContext context = mock(ApplicationContext.class);
  private final EntityPersister persister = mock(EntityPersister.class);
  private final UserGroup target = new UserGroup();

  @BeforeEach
  void setup() {
    target.setUid("ShareTarget");
    target.setName("PrivateObjectName");
    when(persister.getPropertyNames()).thenReturn(new String[] {"name", "sharing"});
    when(persister.getEntityName()).thenReturn(UserGroup.class.getName());
    CurrentUserUtil.injectUserInSecurityContext(
        UserDetails.empty().uid("ActorUid001").username("private-actor-name").build());
  }

  @AfterEach
  void cleanup() {
    CurrentUserUtil.clearSecurityContext();
  }

  @ParameterizedTest
  @ValueSource(strings = {"OWNER", "PUBLIC", "USERS", "GROUPS", "ALL", "RECIPIENT_IDS"})
  void capturesOnlyPermissionFlagsAndFreezesCounts(String field) {
    var previous = sharing();
    var requested = sharing();
    if (field.equals("OWNER") || field.equals("ALL")) requested.setOwner("NewOwner001");
    if (field.equals("PUBLIC") || field.equals("ALL")) requested.setPublicAccess("rw------");
    if (field.equals("USERS") || field.equals("ALL")) {
      requested.getUsers().clear();
      requested.addUserAccess(new UserAccess("r-------", "NewUser0001"));
    }
    if (field.equals("GROUPS") || field.equals("ALL"))
      requested.getUserGroups().get("OldGroup001").setAccess("rw------");
    if (field.equals("RECIPIENT_IDS")) {
      requested.getUsers().get("OldUser0001").setId("NewUser0001");
      requested.getUserGroups().get("OldGroup001").setId("NewGroup001");
    }
    assertFalse(producer().onPreUpdate(event(previous, requested)));
    var change = change();
    var delta = change.getDelta();
    assertEquals("ShareTarget", change.getSubjectUid());
    assertEquals(UserGroup.class.getName(), change.getSubjectType());
    assertEquals("ActorUid001", change.getActorUid());
    assertEquals(field.equals("OWNER") || field.equals("ALL"), delta.ownerChanged());
    assertEquals(field.equals("PUBLIC") || field.equals("ALL"), delta.publicAccessChanged());
    assertEquals(
        field.equals("USERS") || field.equals("ALL") || field.equals("RECIPIENT_IDS"),
        delta.usersChanged());
    assertEquals(
        field.equals("GROUPS") || field.equals("ALL") || field.equals("RECIPIENT_IDS"),
        delta.groupsChanged());
    requested.getUsers().clear();
    requested.getUserGroups().clear();
    assertEquals(1, delta.previousUserCount());
    assertEquals(1, delta.newUserCount());
    assertEquals(1, delta.previousGroupCount());
    assertEquals(1, delta.newGroupCount());
  }

  @Test
  void displayNameAndObjectNameChangesAreNotPermissionChanges() {
    var requested = sharing();
    requested.getUsers().get("OldUser0001").setDisplayName("PrivateRecipientName");
    requested.getUserGroups().get("OldGroup001").setDisplayName("PrivateGroupName");
    assertFalse(producer().onPreUpdate(event(sharing(), requested)));
    verifyNoInteractions(context);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "OLD_NULL",
        "NEW_NULL",
        "OLD_SHORT",
        "NEW_TYPE",
        "NULL_USERS",
        "NULL_ENTRY",
        "NULL_KEY"
      })
  void missingOrUnsupportedSnapshotsDoNotInventAnEmptyGrantSet(String condition) {
    var previous = sharing();
    var requested = sharing();
    requested.setOwner("NewOwner001");
    Object[] old = {"private-old-name", previous};
    Object[] state = {"private-new-name", requested};
    switch (condition) {
      case "OLD_NULL" -> old = null;
      case "NEW_NULL" -> state = null;
      case "OLD_SHORT" -> old = new Object[] {"private-old-name"};
      case "NEW_TYPE" -> state[1] = Map.of("private", "payload");
      case "NULL_USERS" -> requested.setUsers(null);
      case "NULL_ENTRY" -> requested.getUsers().put("BrokenUid01", null);
      case "NULL_KEY" ->
          requested.getUserGroups().put(null, new UserGroupAccess("r-------", "OtherUid001"));
      default -> fail("Unknown fixture case");
    }
    assertFalse(
        producer()
            .onPreUpdate(
                new PreUpdateEvent(target, 1L, state, old, persister, mock(EventSource.class))));
    verifyNoInteractions(context);
  }

  @Test
  void nonSharingPropertiesAreIgnored() {
    when(persister.getPropertyNames()).thenReturn(new String[] {"name", "other"});
    assertFalse(producer().onPreUpdate(event(sharing(), sharing())));
    verifyNoInteractions(context);
  }

  @Test
  void absentCallerIsExplicitlyUnresolved() {
    CurrentUserUtil.clearSecurityContext();
    var requested = sharing();
    requested.setOwner("NewOwner001");
    assertFalse(producer().onPreUpdate(event(sharing(), requested)));
    assertNull(change().getActorUid());
  }

  @Test
  void publicationFailureNeverVetoesTheUpdate() {
    var requested = sharing();
    requested.setOwner("NewOwner001");
    doThrow(new IllegalStateException("private-provider-detail"))
        .when(context)
        .publishEvent(any(SharingPermissionUpdateEvent.class));
    assertFalse(producer().onPreUpdate(event(sharing(), requested)));
  }

  @Test
  void registersOnceOnPreUpdate() {
    var factory = mock(org.hibernate.internal.SessionFactoryImpl.class);
    var services = mock(org.hibernate.service.spi.ServiceRegistryImplementor.class);
    var registry = mock(org.hibernate.event.service.spi.EventListenerRegistry.class);
    @SuppressWarnings("unchecked")
    org.hibernate.event.service.spi.EventListenerGroup<PreUpdateEventListener> group =
        mock(org.hibernate.event.service.spi.EventListenerGroup.class);
    when(emf.unwrap(org.hibernate.internal.SessionFactoryImpl.class)).thenReturn(factory);
    when(factory.getServiceRegistry()).thenReturn(services);
    when(services.getService(org.hibernate.event.service.spi.EventListenerRegistry.class))
        .thenReturn(registry);
    when(registry.getEventListenerGroup(EventType.PRE_UPDATE)).thenReturn(group);
    var producer = producer();
    when(group.listeners()).thenReturn(List.of(), List.of(producer));
    producer.register();
    producer.register();
    verify(group).appendListener(producer);
  }

  private Sharing sharing() {
    var sharing = new Sharing();
    sharing.setOwner("OldOwner001");
    sharing.setPublicAccess("r-------");
    sharing.addUserAccess(new UserAccess("r-------", "OldUser0001"));
    sharing.addUserGroupAccess(new UserGroupAccess("r-------", "OldGroup001"));
    return sharing;
  }

  private PreUpdateEvent event(Sharing previous, Sharing requested) {
    return new PreUpdateEvent(
        target,
        1L,
        new Object[] {"private-new-name", requested},
        new Object[] {"private-old-name", previous},
        persister,
        mock(EventSource.class));
  }

  private SharingPermissionUpdateProducer producer() {
    return new SharingPermissionUpdateProducer(emf, context);
  }

  private SharingPermissionUpdateEvent change() {
    var captor = ArgumentCaptor.forClass(SharingPermissionUpdateEvent.class);
    verify(context).publishEvent(captor.capture());
    return captor.getValue();
  }
}
