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

import java.util.List;
import java.util.Objects;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/** Immutable UID-only role assignment snapshot with an explicit observation scope. */
@Getter
public class RoleAssignmentMutationEvent extends ApplicationEvent {
  public enum StateScope {
    PRE_COLLECTION_UPDATE_SNAPSHOT_DELTA,
    PRE_ENTITY_INSERT_ROLE_SET,
    SQL_BULK_DELETE_RETURNED_ROW,
    SQL_COPY_RETURNED_ROW
  }

  private final String sourceSubjectUid;
  private final Integer affectedRows;
  private final StateScope stateScope;
  private final String subjectUid;
  private final String actorUid;
  private final List<String> addedRoleUids;
  private final List<String> removedRoleUids;

  public RoleAssignmentMutationEvent(
      Object source,
      String subjectUid,
      String actorUid,
      List<String> addedRoleUids,
      List<String> removedRoleUids) {
    this(
        source,
        subjectUid,
        actorUid,
        addedRoleUids,
        removedRoleUids,
        StateScope.PRE_COLLECTION_UPDATE_SNAPSHOT_DELTA);
  }

  public RoleAssignmentMutationEvent(
      Object source,
      String subjectUid,
      String actorUid,
      List<String> addedRoleUids,
      List<String> removedRoleUids,
      StateScope stateScope) {
    this(source, subjectUid, actorUid, addedRoleUids, removedRoleUids, stateScope, null, null);
  }

  /** A returned deletion row remains observable even when its role UID lookup is unavailable. */
  public static RoleAssignmentMutationEvent deletedSqlRow(
      Object source, String subjectUid, String roleUid) {
    return new RoleAssignmentMutationEvent(
        source,
        subjectUid,
        null,
        List.of(),
        roleUid == null || roleUid.isBlank() ? List.of() : List.of(roleUid),
        StateScope.SQL_BULK_DELETE_RETURNED_ROW,
        1,
        null);
  }

  /** A source/target pair and a role identity returned by an actual insert statement. */
  public static RoleAssignmentMutationEvent copiedSqlRow(
      Object source, String sourceSubjectUid, String targetSubjectUid, String roleUid) {
    return new RoleAssignmentMutationEvent(
        source,
        targetSubjectUid,
        null,
        roleUid == null || roleUid.isBlank() ? List.of() : List.of(roleUid),
        List.of(),
        StateScope.SQL_COPY_RETURNED_ROW,
        1,
        sourceSubjectUid);
  }

  private RoleAssignmentMutationEvent(
      Object source,
      String subjectUid,
      String actorUid,
      List<String> addedRoleUids,
      List<String> removedRoleUids,
      StateScope stateScope,
      Integer affectedRows,
      String sourceSubjectUid) {
    super(source);
    this.sourceSubjectUid = sourceSubjectUid;
    this.stateScope = Objects.requireNonNull(stateScope);
    this.affectedRows = affectedRows;
    if ((stateScope == StateScope.SQL_BULK_DELETE_RETURNED_ROW
            || stateScope == StateScope.SQL_COPY_RETURNED_ROW)
        && (affectedRows == null || affectedRows <= 0))
      throw new IllegalArgumentException("SQL mutation requires a positive returned row count");
    this.subjectUid = subjectUid;
    this.actorUid = actorUid;
    this.addedRoleUids = List.copyOf(addedRoleUids);
    this.removedRoleUids = List.copyOf(removedRoleUids);
    if (this.addedRoleUids.isEmpty() && this.removedRoleUids.isEmpty() && affectedRows == null)
      throw new IllegalArgumentException("Role assignment delta must not be empty");
  }
}
