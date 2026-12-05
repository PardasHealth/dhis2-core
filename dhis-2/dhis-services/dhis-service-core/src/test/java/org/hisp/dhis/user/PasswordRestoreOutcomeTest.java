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
package org.hisp.dhis.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Date;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PasswordRestoreOutcomeTest {
  @ParameterizedTest
  @EnumSource(RestoreType.class)
  void emptyPasswordCannotConsumeAnOtherwiseValidRestoreProof(RestoreType type) {
    var user = user();
    var service = service(user);
    Date expiry = user.getRestoreExpiry();
    assertFalse(service.restore(user, "fixture-proof", "", type));
    assertEquals("fixture-hashed-proof", user.getRestoreToken());
    assertEquals("fixture-id-proof", user.getIdToken());
    assertSame(expiry, user.getRestoreExpiry());
    assertTrue(user.isInvitation());
    assertEquals("fixture-existing-password-hash", user.getPassword());
    verify(service, never()).encodeAndSetPassword(any(), any());
    verify(service, never()).updateUser(any(), any(UserDetails.class));
  }

  @ParameterizedTest
  @EnumSource(RestoreType.class)
  void nonemptyRestoreRetainsExistingDelegationAndProofConsumption(RestoreType type) {
    var user = user();
    var service = service(user);
    assertTrue(service.restore(user, "fixture-proof", "fixture-new-password", type));
    verify(service).encodeAndSetPassword(user, "fixture-new-password");
    verify(service).updateUser(eq(user), any(UserDetails.class));
    assertNull(user.getRestoreToken());
    assertNull(user.getIdToken());
    assertNull(user.getRestoreExpiry());
    assertFalse(user.isInvitation());
  }

  @Test
  void nullInputsRetainTheExistingRejection() {
    var user = user();
    var service = service(user);
    assertFalse(
        service.restore(
            null, "fixture-proof", "fixture-new-password", RestoreType.RECOVER_PASSWORD));
    assertFalse(service.restore(user, null, "fixture-new-password", RestoreType.RECOVER_PASSWORD));
    assertFalse(service.restore(user, "fixture-proof", null, RestoreType.RECOVER_PASSWORD));
    assertEquals("fixture-hashed-proof", user.getRestoreToken());
  }

  @Test
  void externalAuthenticationRetainsItsExistingEmptyInputDelegation() {
    var user = user();
    user.setExternalAuth(true);
    var service = service(user);
    assertTrue(service.restore(user, "fixture-proof", "", RestoreType.INVITE));
    verify(service).encodeAndSetPassword(user, "");
    verify(service).updateUser(eq(user), any(UserDetails.class));
  }

  @Test
  void acceptedInternalRestorePublishesSafeMetadataBeforeMutation() {
    var user = user();
    user.setUid("RestoreUsr1");
    var service = service(user);
    var events = new java.util.ArrayList<org.hisp.dhis.security.PasswordRestoreEvent>();
    org.springframework.context.ApplicationEventPublisher publisher =
        value -> {
          assertEquals("fixture-hashed-proof", user.getRestoreToken());
          events.add((org.hisp.dhis.security.PasswordRestoreEvent) value);
        };
    service.setApplicationEventPublisher(publisher);
    assertTrue(
        service.restore(
            user, "fixture-proof", "fixture-new-password", RestoreType.RECOVER_PASSWORD));
    assertEquals(1, events.size());
    assertSame(publisher, events.get(0).getSource());
    assertEquals("RestoreUsr1", events.get(0).getSubjectUid());
    assertEquals(RestoreType.RECOVER_PASSWORD, events.get(0).getRestoreType());
  }

  @Test
  void rejectedOrExternalRestoresDoNotPublishInternalPasswordSignals() {
    var events = new java.util.ArrayList<Object>();
    var user = user();
    var service = service(user);
    service.setApplicationEventPublisher(events::add);
    assertFalse(service.restore(user, "fixture-proof", "", RestoreType.RECOVER_PASSWORD));
    doReturn(false).when(service).canRestore(eq(user), eq("fixture-proof"), any(RestoreType.class));
    assertFalse(
        service.restore(
            user, "fixture-proof", "fixture-new-password", RestoreType.RECOVER_PASSWORD));
    doReturn(true).when(service).canRestore(eq(user), eq("fixture-proof"), any(RestoreType.class));
    user.setExternalAuth(true);
    assertTrue(service.restore(user, "fixture-proof", "fixture-new-password", RestoreType.INVITE));
    assertTrue(events.isEmpty());
  }

  @Test
  void storeFailureStillHasAStagedSignalForTransactionCompletion() {
    var user = user();
    var service = service(user);
    var events = new java.util.ArrayList<Object>();
    service.setApplicationEventPublisher(events::add);
    doThrow(new IllegalStateException("fixture-private-store"))
        .when(service)
        .updateUser(any(), any(UserDetails.class));
    assertThrows(
        IllegalStateException.class,
        () ->
            service.restore(
                user, "fixture-proof", "fixture-new-password", RestoreType.RECOVER_PASSWORD));
    assertEquals(1, events.size());
  }

  private User user() {
    var user = new User();
    user.setUsername("fixture-account");
    user.setPassword("fixture-existing-password-hash");
    user.setRestoreToken("fixture-hashed-proof");
    user.setIdToken("fixture-id-proof");
    user.setRestoreExpiry(new Date(System.currentTimeMillis() + 60_000));
    user.setInvitation(true);
    return user;
  }

  private DefaultUserService service(User user) {
    var service = mock(DefaultUserService.class, CALLS_REAL_METHODS);
    // Isolate restore's outcome/consumption boundary; native proof/encoding is checked in
    // PostgreSQL.
    doReturn(true).when(service).canRestore(eq(user), eq("fixture-proof"), any(RestoreType.class));
    doNothing().when(service).encodeAndSetPassword(any(), any());
    doNothing().when(service).updateUser(any(), any(UserDetails.class));
    return service;
  }
}
