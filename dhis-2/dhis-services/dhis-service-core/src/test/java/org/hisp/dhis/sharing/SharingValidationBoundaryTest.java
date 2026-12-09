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
package org.hisp.dhis.sharing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Set;
import org.hisp.dhis.common.IdentifiableObjectManager;
import org.hisp.dhis.common.SystemDefaultMetadataObject;
import org.hisp.dhis.schema.Schema;
import org.hisp.dhis.schema.SchemaService;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.user.*;
import org.hisp.dhis.user.sharing.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Validation must finish before mutating sharing or handing a rejected object to persistence. */
class SharingValidationBoundaryTest {
  private final AclService acl = mock(AclService.class);
  private final IdentifiableObjectManager manager = mock(IdentifiableObjectManager.class);
  private final UserGroupService groups = mock(UserGroupService.class);
  private final UserService users = mock(UserService.class);
  private final SchemaService schemas = mock(SchemaService.class);
  private final Schema schema = mock(Schema.class);
  private final UserDetails caller = mock(UserDetails.class);
  private final org.hisp.dhis.security.PermissionReportDenialObserver denialObserver =
      mock(org.hisp.dhis.security.PermissionReportDenialObserver.class);
  private final DefaultSharingService service =
      new DefaultSharingService(acl, manager, groups, users, schemas, denialObserver);
  private UserGroup target;
  private Sharing original;

  @BeforeEach
  void setup() {
    when(caller.getUsername()).thenReturn("fixture-caller");
    CurrentUserUtil.injectUserInSecurityContext(caller);
    target = new UserGroup();
    target.setUid("ShareTarget");
    target.setName("PrivateSharingTarget");
    original = new Sharing();
    original.setOwner("OldOwner001");
    original.setPublicAccess("--------");
    original.addUserAccess(new UserAccess("r-------", "OldUser0001"));
    original.addUserGroupAccess(new UserGroupAccess("r-------", "OldGroup001"));
    target.setSharing(original);
    when(acl.canManage(any(UserDetails.class), any(org.hisp.dhis.common.IdentifiableObject.class)))
        .thenReturn(true);
    when(acl.canMakePublic(any(), any())).thenReturn(true);
    when(schemas.getSchema(UserGroup.class)).thenReturn(schema);
    when(users.getUser("NewUser0001")).thenReturn(new User());
    when(groups.getUserGroup("NewGroup001")).thenReturn(new UserGroup());
  }

  @AfterEach
  void cleanup() {
    CurrentUserUtil.clearSecurityContext();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "DENIED",
        "DEFAULT",
        "INVALID_PUBLIC",
        "INVALID_USER",
        "INVALID_GROUP",
        "DATA_PUBLIC",
        "DATA_USER",
        "DATA_GROUP"
      })
  void errorsNeverMutateExistingSharingOrCallPersistence(String condition) {
    var requested = request();
    switch (condition) {
      case "DENIED" ->
          when(acl.canManage(
                  any(UserDetails.class), any(org.hisp.dhis.common.IdentifiableObject.class)))
              .thenReturn(false);
      case "DEFAULT" -> {
        var defaultTarget =
            mock(
                UserGroup.class, withSettings().extraInterfaces(SystemDefaultMetadataObject.class));
        when(((SystemDefaultMetadataObject) defaultTarget).isDefault()).thenReturn(true);
        when(defaultTarget.getSharing()).thenReturn(original);
        target = defaultTarget;
      }
      case "INVALID_PUBLIC" -> requested.setPublicAccess("invalid!");
      case "INVALID_USER" -> requested.getUsers().get("NewUser0001").setAccess("invalid!");
      case "INVALID_GROUP" -> requested.getUserGroups().get("NewGroup001").setAccess("invalid!");
      case "DATA_PUBLIC" -> requested.setPublicAccess("r-r-----");
      case "DATA_USER" -> requested.getUsers().get("NewUser0001").setAccess("r-r-----");
      case "DATA_GROUP" -> requested.getUserGroups().get("NewGroup001").setAccess("r-r-----");
      default -> fail("Unknown fixture case");
    }
    var report = service.saveSharing(UserGroup.class, target, requested);
    assertTrue(report.hasErrorReports());
    assertSame(original, target.getSharing());
    assertEquals("OldOwner001", original.getOwner());
    assertEquals("--------", original.getPublicAccess());
    assertEquals(Set.of("OldUser0001"), original.getUsers().keySet());
    assertEquals(Set.of("OldGroup001"), original.getUserGroups().keySet());
    verify(manager, never()).updateNoAcl(any());
    if (condition.equals("DENIED"))
      verify(denialObserver)
          .observe(
              org.hisp.dhis.security.PermissionReportDenialEvent.Kind.SHARING_MANAGE_DENIED,
              caller.getUid());
    else verifyNoInteractions(denialObserver);
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void acceptedWritesPreservePublicPermissionPolicyAndReplaceResolvedGrants(boolean canMakePublic) {
    when(acl.canMakePublic(any(), any())).thenReturn(canMakePublic);
    var report = service.saveSharing(UserGroup.class, target, request());
    assertFalse(report.hasErrorReports());
    assertSame(original, target.getSharing());
    assertEquals("NewOwner001", original.getOwner());
    assertEquals(canMakePublic ? "r-------" : "--------", original.getPublicAccess());
    assertEquals(Set.of("NewUser0001"), original.getUsers().keySet());
    assertEquals(Set.of("NewGroup001"), original.getUserGroups().keySet());
    verify(manager).updateNoAcl(target);
    verifyNoInteractions(denialObserver);
  }

  @Test
  void unresolvedUserAndGroupReferencesRetainExistingIgnoreSemantics() {
    when(users.getUser("NewUser0001")).thenReturn(null);
    when(groups.getUserGroup("NewGroup001")).thenReturn(null);
    var report = service.saveSharing(UserGroup.class, target, request());
    assertFalse(report.hasErrorReports());
    assertTrue(original.getUsers().isEmpty());
    assertTrue(original.getUserGroups().isEmpty());
    verify(manager).updateNoAcl(target);
    verifyNoInteractions(denialObserver);
  }

  private Sharing request() {
    var sharing = new Sharing();
    sharing.setOwner("NewOwner001");
    sharing.setPublicAccess("r-------");
    sharing.addUserAccess(new UserAccess("r-------", "NewUser0001"));
    sharing.addUserGroupAccess(new UserGroupAccess("r-------", "NewGroup001"));
    return sharing;
  }
}
