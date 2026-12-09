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
package org.hisp.dhis.tracker.acl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Date;
import java.util.List;
import org.hisp.dhis.cache.CacheProvider;
import org.hisp.dhis.common.IdentifiableObjectManager;
import org.hisp.dhis.common.IdentifiableObjectStore;
import org.hisp.dhis.common.UID;
import org.hisp.dhis.feedback.BadRequestException;
import org.hisp.dhis.feedback.ForbiddenException;
import org.hisp.dhis.feedback.NotFoundException;
import org.hisp.dhis.organisationunit.OrganisationUnit;
import org.hisp.dhis.organisationunit.OrganisationUnitService;
import org.hisp.dhis.program.Program;
import org.hisp.dhis.program.ProgramService;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.tracker.model.TrackedEntity;
import org.hisp.dhis.tracker.model.TrackedEntityProgramOwner;
import org.hisp.dhis.user.CurrentUserUtil;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

class TrackerOwnershipTransferPublicationTest {
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private final TrackedEntityProgramOwnerService owners =
      mock(TrackedEntityProgramOwnerService.class);
  private final ProgramOwnershipHistoryService history = mock(ProgramOwnershipHistoryService.class);
  private final TrackerProgramService programs = mock(TrackerProgramService.class);
  private final ProgramService programService = mock(ProgramService.class);
  private final OrganisationUnitService units = mock(OrganisationUnitService.class);
  private final IdentifiableObjectManager objects = mock(IdentifiableObjectManager.class);
  private final UserDetails caller = mock(UserDetails.class);
  private final TrackedEntity entity = mock(TrackedEntity.class);
  private final TrackedEntity managed = mock(TrackedEntity.class);
  private final Program program = mock(Program.class);
  private final OrganisationUnit previous = mock(OrganisationUnit.class);
  private final OrganisationUnit requested = mock(OrganisationUnit.class);
  private final TrackedEntityProgramOwner owner = mock(TrackedEntityProgramOwner.class);
  private final UID programUid = UID.of("ProgramUid1");
  private final UID orgUnitUid = UID.of("NewOrgUid01");
  private DefaultTrackerOwnershipManager subject;
  private MockedStatic<CurrentUserUtil> currentUser;

  @BeforeEach
  void setup() throws Exception {
    subject =
        spy(
            new DefaultTrackerOwnershipManager(
                mock(UserService.class),
                owners,
                mock(CacheProvider.class),
                mock(HibernateProgramTempOwnershipAuditStore.class),
                mock(HibernateProgramTempOwnerStore.class),
                mock(IdentifiableObjectStore.class),
                history,
                programService,
                programs,
                units,
                objects,
                mock(AclService.class)));
    ReflectionTestUtils.setField(subject, "auditPublisher", publisher);
    currentUser = mockStatic(CurrentUserUtil.class);
    currentUser.when(CurrentUserUtil::getCurrentUserDetails).thenReturn(caller);
    when(caller.getUid()).thenReturn("ActorUid001");
    when(caller.isInUserEffectiveSearchOrgUnitHierarchy(any())).thenReturn(true);
    when(programs.getTrackerProgramWithDataWriteAccess(programUid)).thenReturn(program);
    when(program.getUid()).thenReturn(programUid.getValue());
    when(units.getOrganisationUnit(orgUnitUid.getValue())).thenReturn(requested);
    when(requested.getStoredPath()).thenReturn("/PrivateOwnerPath");
    when(requested.getUid()).thenReturn(orgUnitUid.getValue());
    when(previous.getUid()).thenReturn("OldOrgUid01");
    when(entity.getUid()).thenReturn("TrackedUid1");
    when(objects.get(TrackedEntity.class, "TrackedUid1")).thenReturn(managed);
    when(programService.hasOrgUnit(program, requested)).thenReturn(true);
    when(owners.getTrackedEntityProgramOwner(entity, program)).thenReturn(owner);
    when(owner.getOrganisationUnit()).thenReturn(previous);
    when(owner.getLastUpdated()).thenReturn(new Date());
    when(owner.getCreatedBy()).thenReturn("PrivatePreviousActor");
    doReturn(true).when(subject).hasAccess(caller, entity, program);
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                caller, "private-credential", List.of()));
  }

  @AfterEach
  void clear() {
    currentUser.close();
    SecurityContextHolder.clearContext();
  }

  @Test
  void snapshotPrecedesMutationAndPublicationFollowsNormalReturn() throws Exception {
    doAnswer(
            invocation -> {
              verifyNoInteractions(publisher);
              when(owner.getOrganisationUnit()).thenReturn(requested);
              SecurityContextHolder.clearContext();
              return null;
            })
        .when(owners)
        .updateTrackedEntityProgramOwner(managed, program, requested);
    transfer();
    var event = captured();
    assertSame(publisher, event.getSource());
    assertEquals("ActorUid001", event.getActorUid());
    assertEquals("TrackedUid1", event.getTrackedEntityUid());
    assertEquals("ProgramUid1", event.getProgramUid());
    assertEquals("OldOrgUid01", event.getPreviousOrgUnitUid());
    assertEquals("NewOrgUid01", event.getRequestedOrgUnitUid());
    var saved = ArgumentCaptor.forClass(ProgramOwnershipHistory.class);
    verify(history).addProgramOwnershipHistory(saved.capture());
    assertEquals("PrivatePreviousActor", saved.getValue().getCreatedBy());
    assertSame(previous, saved.getValue().getOrganisationUnit());
  }

  @ParameterizedTest
  @ValueSource(strings = {"MISSING", "UNSUPPORTED", "UNAUTHENTICATED"})
  void oldHistoryAndValidationCallerCannotInventThreadIdentity(String mode) throws Exception {
    SecurityContextHolder.clearContext();
    if (mode.equals("UNSUPPORTED"))
      SecurityContextHolder.getContext()
          .setAuthentication(
              UsernamePasswordAuthenticationToken.authenticated(
                  "private-name", "private-token", List.of()));
    if (mode.equals("UNAUTHENTICATED"))
      SecurityContextHolder.getContext()
          .setAuthentication(
              UsernamePasswordAuthenticationToken.unauthenticated(caller, "private-token"));
    transfer();
    assertNull(captured().getActorUid());
  }

  @ParameterizedTest
  @ValueSource(strings = {"MISSING_OWNER", "SAME_OWNER", "FORBIDDEN", "MISSING_UNIT"})
  void rejectedBranchesDoNotPublishTransfer(String mode) throws Exception {
    if (mode.equals("MISSING_OWNER"))
      when(owners.getTrackedEntityProgramOwner(entity, program)).thenReturn(null);
    if (mode.equals("SAME_OWNER")) when(owner.getOrganisationUnit()).thenReturn(requested);
    if (mode.equals("FORBIDDEN")) doReturn(false).when(subject).hasAccess(caller, entity, program);
    if (mode.equals("MISSING_UNIT"))
      when(units.getOrganisationUnit(orgUnitUid.getValue())).thenReturn(null);
    Class<? extends Exception> expected =
        mode.equals("FORBIDDEN")
            ? ForbiddenException.class
            : mode.equals("MISSING_UNIT") ? NotFoundException.class : BadRequestException.class;
    assertThrows(expected, this::transfer);
    verifyNoInteractions(publisher, history);
    verify(owners, never()).updateTrackedEntityProgramOwner(any(), any(), any());
  }

  @Test
  void checkedUpdateFailureDoesNotPublishOrReplaceException() throws Exception {
    var failure = new BadRequestException("private-update-failure");
    doThrow(failure).when(owners).updateTrackedEntityProgramOwner(managed, program, requested);
    assertSame(failure, assertThrows(BadRequestException.class, this::transfer));
    verifyNoInteractions(publisher);
  }

  @Test
  void publisherFailurePreservesCompletedUpdate() throws Exception {
    doThrow(new IllegalStateException("private-observer-failure"))
        .when(publisher)
        .publishEvent(any(ApplicationEvent.class));
    assertDoesNotThrow(this::transfer);
    verify(owners).updateTrackedEntityProgramOwner(managed, program, requested);
    captured();
  }

  @Test
  void snapshotFailureDoesNotPreventNativeUpdate() throws Exception {
    when(previous.getUid()).thenThrow(new IllegalStateException("private-snapshot-failure"));
    assertDoesNotThrow(this::transfer);
    verify(owners).updateTrackedEntityProgramOwner(managed, program, requested);
    verifyNoInteractions(publisher);
  }

  private void transfer() throws Exception {
    subject.transferOwnership(entity, programUid, orgUnitUid);
  }

  private TrackerOwnershipTransferEvent captured() {
    var argument = ArgumentCaptor.forClass(TrackerOwnershipTransferEvent.class);
    verify(publisher).publishEvent(argument.capture());
    return argument.getValue();
  }
}
