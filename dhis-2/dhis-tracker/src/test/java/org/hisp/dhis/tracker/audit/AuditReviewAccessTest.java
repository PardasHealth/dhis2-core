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
package org.hisp.dhis.tracker.audit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.hisp.dhis.common.IdentifiableObjectManager;
import org.hisp.dhis.common.Pager;
import org.hisp.dhis.trackedentity.TrackedEntityAuditQueryParams;
import org.hisp.dhis.tracker.acl.ErrorMessage;
import org.hisp.dhis.tracker.acl.TrackerAccessManager;
import org.hisp.dhis.tracker.model.TrackedEntity;
import org.hisp.dhis.user.CurrentUserUtil;
import org.hisp.dhis.user.UserDetails;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

// FAU_SAR.2.1-AC-002 and FAU_SAR.1.1-AC-002.
class AuditReviewAccessTest {
  private final TrackedEntityAuditStore store = mock(TrackedEntityAuditStore.class);
  private final IdentifiableObjectManager manager = mock(IdentifiableObjectManager.class);
  private final TrackerAccessManager access = mock(TrackerAccessManager.class);
  private final UserDetails user = mock(UserDetails.class);
  private final DefaultTrackedEntityAuditService service =
      new DefaultTrackedEntityAuditService(store, manager, access, null, mock(TrackerAccessAudit.class));

  @Test
  void deniedAndMissingEntitiesCannotExposeTotalsOrRecords() {
    try (var current = mockStatic(CurrentUserUtil.class)) {
      current.when(CurrentUserUtil::getCurrentUserDetails).thenReturn(user);
      var denied = mock(TrackedEntity.class);
      when(manager.get(TrackedEntity.class, "denied")).thenReturn(denied);
      when(access.canRead(user, denied)).thenReturn(List.of(mock(ErrorMessage.class)));
      var params = new TrackedEntityAuditQueryParams().setTrackedEntities(List.of("denied", "gone"));
      assertEquals(0, service.getTrackedEntityAuditsCount(params));
      assertTrue(service.getTrackedEntityAudits(params).isEmpty());
      verifyNoInteractions(store);
    }
  }

  @Test
  void bothQueriesRestrictBeforePagingWithoutChangingOriginalFilters() {
    try (var current = mockStatic(CurrentUserUtil.class)) {
      current.when(CurrentUserUtil::getCurrentUserDetails).thenReturn(user);
      var params =
          new TrackedEntityAuditQueryParams().setUsers(List.of("viewer")).setPager(new Pager(1, 1));
      when(store.getMatchingTrackedEntityUids(params)).thenReturn(List.of("gone", "visible"));
      var visible = mock(TrackedEntity.class);
      when(manager.get(TrackedEntity.class, "visible")).thenReturn(visible);
      when(access.canRead(user, visible)).thenReturn(List.of());
      when(store.getTrackedEntityAuditCount(any())).thenReturn(1);
      assertEquals(1, service.getTrackedEntityAuditsCount(params));
      service.getTrackedEntityAudits(params);
      var query = ArgumentCaptor.forClass(TrackedEntityAuditQueryParams.class);
      verify(store).getTrackedEntityAuditCount(query.capture());
      verify(store).getTrackedEntityAudit(query.capture());
      for (var actual : query.getAllValues()) {
        assertEquals(List.of("visible"), actual.getTrackedEntities());
        assertEquals(params.getUsers(), actual.getUsers());
        assertSame(params.getPager(), actual.getPager());
      }
      assertFalse(params.hasTrackedEntities());
    }
  }

  @Test
  void superUserRetainsUnfilteredHistoryIncludingDeletedEntities() {
    try (var current = mockStatic(CurrentUserUtil.class)) {
      current.when(CurrentUserUtil::getCurrentUserDetails).thenReturn(user);
      when(user.isSuper()).thenReturn(true);
      var params = new TrackedEntityAuditQueryParams();
      service.getTrackedEntityAuditsCount(params);
      service.getTrackedEntityAudits(params);
      verify(store).getTrackedEntityAuditCount(params);
      verify(store).getTrackedEntityAudit(params);
      verifyNoInteractions(manager, access);
    }
  }
}
