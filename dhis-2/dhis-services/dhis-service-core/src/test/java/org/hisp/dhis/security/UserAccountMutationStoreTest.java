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
import org.hisp.dhis.cache.QueryCacheManager;
import org.hisp.dhis.schema.SchemaService;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.user.CurrentUserUtil;
import org.hisp.dhis.user.User;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.hibernate.HibernateUserStore;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;

class UserAccountMutationStoreTest {
  private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
  private final EntityManager em = mock(EntityManager.class);
  private final Session session = mock(Session.class);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final AclService acl = mock(AclService.class);
  private final UserDetails actor = mock(UserDetails.class);
  private HibernateUserStore store;

  @BeforeEach
  void setup() {
    when(em.unwrap(Session.class)).thenReturn(session);
    when(actor.getUid()).thenReturn("ActorUid001");
    CurrentUserUtil.injectUserInSecurityContext(actor);
    store =
        new HibernateUserStore(
            em, jdbc, publisher, acl, mock(SchemaService.class), mock(QueryCacheManager.class));
  }

  @AfterEach
  void cleanup() {
    CurrentUserUtil.clearSecurityContext();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(ints = {0, 1, 2})
  void everySaveOverloadStagesOneSafeEvent(int overload) {
    var token = spy(new User());
    token.setUid("AccountUid1");
    if (overload == 0) store.save(token);
    else if (overload == 1) store.save(token, false);
    else store.save(token, actor, true);
    var event = ArgumentCaptor.forClass(UserAccountMutationEvent.class);
    verify(publisher).publishEvent(event.capture());
    assertSame(publisher, event.getValue().getSource());
    assertEquals("AccountUid1", event.getValue().getSubjectUid());
    assertEquals("ActorUid001", event.getValue().getActorUid());
    assertEquals(
        UserAccountMutationEvent.Operation.NEW_ENTITY_SAVE, event.getValue().getOperation());
    verify(token, never()).getPassword();
    verify(token, never()).getCode();
    verify(token, never()).getSecret();
    verify(session).saveOrUpdate(token);
  }

  @Test
  void anExistingEntitySaveIsNotReportedAsCreation() {
    var token = new User();
    token.setId(42);
    store.save(token);
    verifyNoInteractions(publisher);
  }

  @Test
  void rejectedCreationDoesNotStageARecord() {
    when(acl.isClassShareable(User.class)).thenReturn(true);
    assertThrows(
        org.springframework.security.access.AccessDeniedException.class,
        () -> store.save(new User()));
    verifyNoInteractions(publisher);
    verify(session, never()).saveOrUpdate(any());
  }

  @Test
  void deletionStagesOnlyAfterStoreAcceptsIt() {
    var token = spy(new User());
    token.setUid("AccountUid1");
    store.delete(token);
    var events = ArgumentCaptor.forClass(org.springframework.context.ApplicationEvent.class);
    verify(publisher, times(2)).publishEvent(events.capture());
    var event = (UserAccountMutationEvent) events.getAllValues().get(1);
    assertEquals(UserAccountMutationEvent.Operation.DELETE_REQUEST, event.getOperation());
    assertEquals("AccountUid1", event.getSubjectUid());
    verify(token, never()).getPassword();
    verify(token, never()).getCode();
    verify(token, never()).getSecret();
    verify(session).delete(token);
  }

  @Test
  void failedHibernateSaveDoesNotStageARecord() {
    doThrow(new IllegalStateException("fixture-private-store")).when(session).saveOrUpdate(any());
    assertThrows(IllegalStateException.class, () -> store.save(new User()));
    verifyNoInteractions(publisher);
  }

  @Test
  void failedHibernateDeletionDoesNotStageAMutationRecord() {
    doThrow(new IllegalStateException("fixture-private-store")).when(session).delete(any());
    assertThrows(IllegalStateException.class, () -> store.delete(new User()));
    verify(publisher, never()).publishEvent(any(UserAccountMutationEvent.class));
  }

  @Test
  void rejectedDeletionDoesNotStageARecord() {
    when(acl.isClassShareable(User.class)).thenReturn(true);
    assertThrows(
        org.springframework.security.access.AccessDeniedException.class,
        () -> store.delete(new User()));
    verifyNoInteractions(publisher);
    verify(session, never()).delete(any());
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {"CURRENT", "EXPLICIT", "MERGE", "NO_ACL"})
  void updateEntryPointsPublishOnlySafeMetadata(String path) {
    var account = spy(new User());
    account.setUid("AccountUid1");
    account.setId(42);
    switch (path) {
      case "CURRENT" -> store.update(account);
      case "EXPLICIT" -> store.update(account, actor);
      case "MERGE" -> store.merge(account, actor);
      case "NO_ACL" -> store.updateNoAcl(account);
      default -> fail("Unexpected fixture path");
    }
    var capture = ArgumentCaptor.forClass(UserAccountMutationEvent.class);
    verify(publisher).publishEvent(capture.capture());
    assertEquals(
        UserAccountMutationEvent.Operation.UPDATE_REQUEST, capture.getValue().getOperation());
    assertEquals("AccountUid1", capture.getValue().getSubjectUid());
    assertEquals("ActorUid001", capture.getValue().getActorUid());
    verify(account, never()).getPassword();
    verify(account, never()).getSecret();
    if ("MERGE".equals(path)) verify(session).merge(account);
    else verify(session).update(account);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void rejectedUpdateOrMergeDoesNotPublish(boolean merge) {
    when(acl.isClassShareable(User.class)).thenReturn(true);
    assertThrows(
        org.springframework.security.access.AccessDeniedException.class,
        () -> {
          if (merge) store.merge(new User(), actor);
          else store.update(new User(), actor);
        });
    verifyNoInteractions(publisher);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void immediateUpdateOrMergeFailureDoesNotPublish(boolean merge) {
    if (merge)
      doThrow(new IllegalStateException("fixture-private-store"))
          .when(session)
          .merge(any(User.class));
    else
      doThrow(new IllegalStateException("fixture-private-store"))
          .when(session)
          .update(any(User.class));
    assertThrows(
        IllegalStateException.class,
        () -> {
          if (merge) store.merge(new User(), actor);
          else store.update(new User(), actor);
        });
    verifyNoInteractions(publisher);
  }

  @Test
  void noAclFailureDoesNotPublish() {
    doThrow(new IllegalStateException("fixture-private-store"))
        .when(session)
        .update(any(User.class));
    assertThrows(IllegalStateException.class, () -> store.updateNoAcl(new User()));
    verifyNoInteractions(publisher);
  }

  @Test
  void noAclEntryPointRetainsItsExistingBypass() {
    when(acl.isClassShareable(User.class)).thenReturn(true);
    store.updateNoAcl(new User());
    verify(acl, never())
        .canUpdate(any(UserDetails.class), any(org.hisp.dhis.common.IdentifiableObject.class));
    verify(publisher).publishEvent(any(UserAccountMutationEvent.class));
  }

  @Test
  void otherMetadataNoAclUpdatesAreNotUserAccountEvents() {
    var other =
        new org.hisp.dhis.common.hibernate.HibernateIdentifiableObjectStore<
            org.hisp.dhis.organisationunit.OrganisationUnit>(
            em,
            mock(JdbcTemplate.class),
            publisher,
            org.hisp.dhis.organisationunit.OrganisationUnit.class,
            acl,
            true);
    var orgUnit = new org.hisp.dhis.organisationunit.OrganisationUnit();
    other.updateNoAcl(orgUnit);
    verify(session).update(orgUnit);
    verifyNoInteractions(publisher);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(ints = {0, 1, 2})
  void onlyPositiveAccountCopySqlResultsPublishUidMetadata(int rows) {
    sqlLookups();
    when(jdbc.update(anyString(), any(Object[].class))).thenReturn(rows);
    assertEquals(rows, copyAccount());
    if (rows == 0) verifyNoInteractions(publisher);
    else {
      var events = ArgumentCaptor.forClass(UserAccountMutationEvent.class);
      verify(publisher).publishEvent(events.capture());
      var event = events.getValue();
      assertEquals("SourceUid01", event.getSourceSubjectUid());
      assertEquals("TargetUid01", event.getSubjectUid());
      assertEquals("ActorUid001", event.getActorUid());
      assertEquals(rows, event.getAffectedRows());
      assertEquals(UserAccountMutationEvent.Operation.SQL_COPY_INSERT, event.getOperation());
      assertSame(publisher, event.getSource());
    }
  }

  @Test
  void failedAccountCopySqlDoesNotPublishACreation() {
    sqlLookups();
    when(jdbc.update(anyString(), any(Object[].class)))
        .thenThrow(new IllegalStateException("private-sql"));
    assertThrows(IllegalStateException.class, this::copyAccount);
    verifyNoInteractions(publisher);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void prerequisiteLookupFailureDoesNotPublishACreation(boolean sequence) {
    sqlLookups();
    if (sequence)
      when(jdbc.queryForObject(anyString(), eq(Long.class)))
          .thenThrow(new IllegalStateException("private-sequence"));
    else
      when(jdbc.queryForObject(anyString(), eq(Long.class), eq("ActorUid001")))
          .thenThrow(new IllegalStateException("private-actor-lookup"));
    assertThrows(IllegalStateException.class, this::copyAccount);
    verifyNoInteractions(publisher);
  }

  private void sqlLookups() {
    when(jdbc.queryForObject(anyString(), eq(Long.class))).thenReturn(41L);
    when(jdbc.queryForObject(anyString(), eq(Long.class), eq("ActorUid001"))).thenReturn(1L);
  }

  private int copyAccount() {
    return store.insertUserCopy(
        org.hisp.dhis.common.UID.of("SourceUid01"),
        org.hisp.dhis.common.UID.of("TargetUid01"),
        java.util.UUID.randomUUID(),
        "private-replica-name",
        "private-encoded-password",
        org.hisp.dhis.common.UID.of("ActorUid001"));
  }
}
