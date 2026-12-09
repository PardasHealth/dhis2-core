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
package org.hisp.dhis.dashboard.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import org.hisp.dhis.common.IdentifiableObjectManager;
import org.hisp.dhis.dashboard.Dashboard;
import org.hisp.dhis.dashboard.DashboardItem;
import org.hisp.dhis.schema.SchemaService;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.sharing.CascadeSharingParameters;
import org.hisp.dhis.user.sharing.Sharing;
import org.hisp.dhis.user.sharing.UserAccess;
import org.hisp.dhis.user.sharing.UserGroupAccess;
import org.hisp.dhis.visualization.Visualization;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CascadeSharingGrantMergeTest {
  private final AclService acl = mock(AclService.class);
  private final SchemaService schemas = mock(SchemaService.class, RETURNS_DEEP_STUBS);
  private final org.hisp.dhis.security.PermissionReportDenialObserver denialObserver =
      mock(org.hisp.dhis.security.PermissionReportDenialObserver.class);
  private final DefaultCascadeSharingService service =
      new DefaultCascadeSharingService(
          mock(IdentifiableObjectManager.class), schemas, acl, denialObserver);
  private final Visualization target = new Visualization();
  private final Dashboard dashboard = new Dashboard();
  private final CascadeSharingParameters params = new CascadeSharingParameters();

  @BeforeEach
  void setup() {
    target.setUid("Target00001");
    target.setSharing(Sharing.builder().publicAccess("--------").build());
    dashboard.setSharing(
        Sharing.builder()
            .publicAccess("--------")
            .build()
            .addUserAccess(new UserAccess("rw------", "GrantUser01"))
            .addUserGroupAccess(new UserGroupAccess("rw------", "GrantGroup1")));
    DashboardItem item = new DashboardItem();
    item.setVisualization(target);
    dashboard.setItems(List.of(item));
    when(acl.canUpdate(params.getUser(), target)).thenReturn(true);
    when(schemas.getSchema(Visualization.class).getPlural()).thenReturn("visualizations");
  }

  @ParameterizedTest
  @CsvSource({"false,false", "true,false", "false,true", "true,true"})
  void mergesBothGrantFamiliesAndPreservesExistingReadWrite(
      boolean existingUser, boolean existingGroup) {
    if (existingUser) target.getSharing().addUserAccess(new UserAccess("rw------", "GrantUser01"));
    if (existingGroup)
      target.getSharing().addUserGroupAccess(new UserGroupAccess("rw------", "GrantGroup1"));
    var report = service.cascadeSharing(dashboard, params);
    assertFalse(report.hasErrors());
    assertNotNull(target.getSharing().getUsers().get("GrantUser01"));
    assertNotNull(target.getSharing().getUserGroups().get("GrantGroup1"));
    assertEquals(
        existingUser ? "rw------" : "r-------",
        target.getSharing().getUsers().get("GrantUser01").getAccess());
    assertEquals(
        existingGroup ? "rw------" : "r-------",
        target.getSharing().getUserGroups().get("GrantGroup1").getAccess());
    assertEquals("rw------", dashboard.getSharing().getUsers().get("GrantUser01").getAccess());
    assertEquals("rw------", dashboard.getSharing().getUserGroups().get("GrantGroup1").getAccess());
    assertEquals(existingUser && existingGroup ? 0 : 1, report.getUpdateObjects().size());
    assertEquals("--------", target.getSharing().getPublicAccess());
    verifyNoInteractions(denialObserver);
  }

  @Test
  void dryRunReportsTargetWithoutChangingEitherGrantFamily() {
    params.setDryRun(true);
    var report = service.cascadeSharing(dashboard, params);
    assertEquals(1, report.getUpdateObjects().size());
    assertEmptyGrants();
    verifyNoInteractions(denialObserver);
  }

  @Test
  void deniedAtomicCascadeChangesNeitherGrantFamily() {
    when(acl.canUpdate(params.getUser(), target)).thenReturn(false);
    params.setAtomic(true);
    assertTrue(service.cascadeSharing(dashboard, params).hasErrors());
    assertEmptyGrants();
    verify(denialObserver)
        .observe(
            org.hisp.dhis.security.PermissionReportDenialEvent.Kind.CASCADE_UPDATE_DENIED, null);
  }

  @Test
  void publicReadNeedsNoRecipientGrants() {
    target.getSharing().setPublicAccess("r-------");
    assertTrue(service.cascadeSharing(dashboard, params).getUpdateObjects().isEmpty());
    assertEmptyGrants();
    verifyNoInteractions(denialObserver);
  }

  @Test
  void unreadableSourceGrantsAreNotCopied() {
    dashboard.getSharing().getUsers().get("GrantUser01").setAccess("--------");
    dashboard.getSharing().getUserGroups().get("GrantGroup1").setAccess("--------");
    assertTrue(service.cascadeSharing(dashboard, params).getUpdateObjects().isEmpty());
    assertEmptyGrants();
    verifyNoInteractions(denialObserver);
  }

  private void assertEmptyGrants() {
    assertTrue(target.getSharing().getUsers().isEmpty());
    assertTrue(target.getSharing().getUserGroups().isEmpty());
  }
}
