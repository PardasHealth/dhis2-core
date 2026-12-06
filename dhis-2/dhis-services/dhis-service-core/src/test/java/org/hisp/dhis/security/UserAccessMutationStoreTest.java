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
import org.hisp.dhis.common.*;
import org.hisp.dhis.common.hibernate.HibernateIdentifiableObjectStore;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.user.*;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;

class UserAccessMutationStoreTest {
  private final EntityManager em = mock(EntityManager.class);
  private final Session session = mock(Session.class);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final AclService acl = mock(AclService.class);
  private final UserDetails caller = mock(UserDetails.class);

  @BeforeEach
  void setup() {
    when(em.unwrap(Session.class)).thenReturn(session);
    when(caller.getUid()).thenReturn("ActorUid001");
    CurrentUserUtil.injectUserInSecurityContext(caller);
  }

  @AfterEach
  void cleanup() {
    CurrentUserUtil.clearSecurityContext();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "ROLE,CREATE",
    "GROUP,CREATE",
    "ROLE,CREATE_EXPLICIT",
    "GROUP,CREATE_EXPLICIT",
    "ROLE,SAVE_EXISTING",
    "GROUP,SAVE_EXISTING",
    "ROLE,UPDATE",
    "GROUP,UPDATE",
    "ROLE,UPDATE_EXPLICIT",
    "GROUP,UPDATE_EXPLICIT",
    "ROLE,MERGE",
    "GROUP,MERGE",
    "ROLE,NO_ACL",
    "GROUP,NO_ACL",
    "ROLE,DELETE",
    "GROUP,DELETE"
  })
  void acceptedEntryPointsPublishOnlyKindUidAndOperation(String kind, String path) {
    var object = object(kind);
    if (!path.startsWith("CREATE")) object.setId(42);
    invoke(store(kind), object, path);
    var event = ArgumentCaptor.forClass(UserAccessMutationEvent.class);
    verify(publisher).publishEvent(event.capture());
    assertSame(publisher, event.getValue().getSource());
    assertEquals("AccessUid01", event.getValue().getSubjectUid());
    assertEquals("ActorUid001", event.getValue().getActorUid());
    assertEquals(
        "ROLE".equals(kind)
            ? UserAccessMutationEvent.SubjectKind.USER_ROLE
            : UserAccessMutationEvent.SubjectKind.USER_GROUP,
        event.getValue().getSubjectKind());
    assertEquals(
        path.startsWith("CREATE")
            ? UserAccessMutationEvent.Operation.NEW_ENTITY_SAVE
            : "DELETE".equals(path)
                ? UserAccessMutationEvent.Operation.DELETE_REQUEST
                : UserAccessMutationEvent.Operation.UPDATE_REQUEST,
        event.getValue().getOperation());
    if (object instanceof UserRole role) verify(role, never()).getAuthorities();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "ROLE,CREATE",
    "GROUP,CREATE",
    "ROLE,UPDATE",
    "GROUP,UPDATE",
    "ROLE,MERGE",
    "GROUP,MERGE",
    "ROLE,DELETE",
    "GROUP,DELETE"
  })
  void deniedOperationsDoNotStageRecords(String kind, String path) {
    when(acl.isClassShareable(klass(kind))).thenReturn(true);
    assertThrows(
        org.springframework.security.access.AccessDeniedException.class,
        () -> invoke(store(kind), object(kind), path));
    verifyNoInteractions(publisher);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "ROLE,CREATE",
    "GROUP,CREATE",
    "ROLE,UPDATE",
    "GROUP,UPDATE",
    "ROLE,MERGE",
    "GROUP,MERGE",
    "ROLE,DELETE",
    "GROUP,DELETE"
  })
  void immediateHibernateFailuresDoNotStageMutationRecords(String kind, String path) {
    switch (path) {
      case "CREATE" ->
          doThrow(new IllegalStateException("fixture-private-store"))
              .when(session)
              .saveOrUpdate(any());
      case "UPDATE" ->
          doThrow(new IllegalStateException("fixture-private-store")).when(session).update(any());
      case "MERGE" ->
          doThrow(new IllegalStateException("fixture-private-store"))
              .when(session)
              .merge(any(IdentifiableObject.class));
      case "DELETE" ->
          doThrow(new IllegalStateException("fixture-private-store")).when(session).delete(any());
      default -> fail("Unexpected fixture path");
    }
    assertThrows(IllegalStateException.class, () -> invoke(store(kind), object(kind), path));
    verify(publisher, never()).publishEvent(any(UserAccessMutationEvent.class));
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(strings = {"ROLE", "GROUP"})
  void noAclPathKeepsItsExistingBypass(String kind) {
    when(acl.isClassShareable(klass(kind))).thenReturn(true);
    store(kind).updateNoAcl(object(kind));
    verify(acl, never()).canUpdate(any(UserDetails.class), any(IdentifiableObject.class));
    verify(publisher).publishEvent(any(UserAccessMutationEvent.class));
  }

  @Test
  void unrelatedMetadataDoesNotBecomeRoleOrGroupHistory() {
    var generic =
        new HibernateIdentifiableObjectStore<org.hisp.dhis.organisationunit.OrganisationUnit>(
            em,
            mock(JdbcTemplate.class),
            publisher,
            org.hisp.dhis.organisationunit.OrganisationUnit.class,
            acl,
            true);
    var orgUnit = new org.hisp.dhis.organisationunit.OrganisationUnit();
    generic.save(orgUnit);
    generic.update(orgUnit);
    generic.merge(orgUnit, caller);
    generic.updateNoAcl(orgUnit);
    verifyNoInteractions(publisher);
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private HibernateIdentifiableObjectStore<IdentifiableObject> store(String kind) {
    return new HibernateIdentifiableObjectStore(
        em, mock(JdbcTemplate.class), publisher, klass(kind), acl, true);
  }

  private Class<? extends IdentifiableObject> klass(String kind) {
    return "ROLE".equals(kind) ? UserRole.class : UserGroup.class;
  }

  private IdentifiableObject object(String kind) {
    IdentifiableObject object = "ROLE".equals(kind) ? spy(new UserRole()) : spy(new UserGroup());
    object.setUid("AccessUid01");
    return object;
  }

  private void invoke(
      HibernateIdentifiableObjectStore<IdentifiableObject> store,
      IdentifiableObject object,
      String path) {
    switch (path) {
      case "CREATE" -> store.save(object);
      case "CREATE_EXPLICIT" -> store.save(object, caller, true);
      case "SAVE_EXISTING" -> store.save(object);
      case "UPDATE" -> store.update(object);
      case "UPDATE_EXPLICIT" -> store.update(object, caller);
      case "MERGE" -> store.merge(object, caller);
      case "NO_ACL" -> store.updateNoAcl(object);
      case "DELETE" -> store.delete(object);
      default -> fail("Unexpected fixture path");
    }
  }
}
