/*
 * Copyright (c) 2004-2022, University of Oslo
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
import java.util.List;
import java.util.Set;
import org.hisp.dhis.cache.Cache;
import org.hisp.dhis.cache.CacheProvider;
import org.hisp.dhis.common.DefaultIdentifiableObjectManager;
import org.hisp.dhis.schema.Schema;
import org.hisp.dhis.schema.SchemaService;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.UserGroup;
import org.hisp.dhis.user.UserGroupStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

class SqlSharingRemovalPublicationTest {
  private final UserGroupStore store = mock(UserGroupStore.class);
  private final SchemaService schemas = mock(SchemaService.class);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);

  @AfterEach
  void clear() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void returnedRowsFreezeCallerAndExcludeTheRemovedRecipient() {
    var caller = mock(UserDetails.class);
    when(caller.getUid()).thenReturn("ActorUid001");
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(caller, "unused", List.of()));
    doAnswer(
            invocation -> {
              SecurityContextHolder.clearContext();
              return null;
            })
        .when(publisher)
        .publishEvent(any(ApplicationEvent.class));
    var manager = manager();
    when(store.removeUserGroupFromSharingAndReturnAffected("PrivateRecipient", "usergroup"))
        .thenReturn(List.of("TargetOne01", "TargetTwo02"));
    manager.removeUserGroupFromSharing("PrivateRecipient");
    var events = ArgumentCaptor.forClass(SharingPermissionUpdateEvent.class);
    verify(publisher, times(2)).publishEvent(events.capture());
    assertEquals(
        List.of("TargetOne01", "TargetTwo02"),
        events.getAllValues().stream().map(SharingPermissionUpdateEvent::getSubjectUid).toList());
    for (var event : events.getAllValues()) {
      assertTrue(event.isSqlGroupGrantRemoval());
      assertNull(event.getDelta());
      assertEquals("ActorUid001", event.getActorUid());
      assertEquals(UserGroup.class.getName(), event.getSubjectType());
      assertSame(publisher, event.getSource());
    }
  }

  @Test
  void noReturnedRowsPublishNothing() {
    var manager = manager();
    when(store.removeUserGroupFromSharingAndReturnAffected("AbsentGroup", "usergroup"))
        .thenReturn(List.of());
    manager.removeUserGroupFromSharing("AbsentGroup");
    verifyNoInteractions(publisher);
  }

  @Test
  void publicationFailureDoesNotUndoSqlOrSuppressLaterTargets() {
    var manager = manager();
    when(store.removeUserGroupFromSharingAndReturnAffected("PrivateRecipient", "usergroup"))
        .thenReturn(List.of("TargetOne01", "TargetTwo02"));
    doThrow(new IllegalStateException("private-observer-detail"))
        .doNothing()
        .when(publisher)
        .publishEvent(any(ApplicationEvent.class));
    assertDoesNotThrow(() -> manager.removeUserGroupFromSharing("PrivateRecipient"));
    verify(publisher, times(2)).publishEvent(any(ApplicationEvent.class));
  }

  @Test
  void sqlFailurePropagatesWithoutInventedTargets() {
    var manager = manager();
    when(store.removeUserGroupFromSharingAndReturnAffected("PrivateRecipient", "usergroup"))
        .thenThrow(new IllegalStateException("database failure"));
    assertThrows(
        IllegalStateException.class, () -> manager.removeUserGroupFromSharing("PrivateRecipient"));
    verifyNoInteractions(publisher);
  }

  @Test
  void nonShareableSchemaIsNotMutatedOrPublished() {
    var manager = manager();
    var skipped = mock(Schema.class);
    when(schemas.getSchemas()).thenReturn(List.of(skipped));
    manager.removeUserGroupFromSharing("PrivateRecipient");
    verify(store, never()).removeUserGroupFromSharingAndReturnAffected(any(), any());
    verifyNoInteractions(publisher);
  }

  private DefaultIdentifiableObjectManager manager() {
    var schema = mock(Schema.class);
    when(schema.isShareable()).thenReturn(true);
    when(schema.isPersisted()).thenReturn(true);
    when(schema.getTableName()).thenReturn("usergroup");
    doReturn(UserGroup.class).when(schema).getKlass();
    when(schemas.getSchemas()).thenReturn(List.of(schema));
    when(store.getClazz()).thenReturn(UserGroup.class);
    var caches = mock(CacheProvider.class);
    when(caches.createDefaultObjectCache()).thenReturn(mock(Cache.class));
    return new DefaultIdentifiableObjectManager(
        Set.of(store), Set.of(), mock(EntityManager.class), schemas, caches, publisher);
  }
}
