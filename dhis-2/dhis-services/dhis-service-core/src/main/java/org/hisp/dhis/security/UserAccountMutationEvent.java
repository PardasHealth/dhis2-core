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

import java.util.Objects;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * A staged user-account operation containing UIDs and SQL result counts only, never account
 * credentials.
 */
@Getter
public class UserAccountMutationEvent extends ApplicationEvent {
  public enum Operation {
    NEW_ENTITY_SAVE,
    SQL_COPY_INSERT,
    UPDATE_REQUEST,
    DELETE_REQUEST
  }

  private final String sourceSubjectUid;
  private final Integer affectedRows;
  private final String subjectUid;
  private final String actorUid;
  private final Operation operation;

  public UserAccountMutationEvent(
      Object owner, String subjectUid, String actorUid, Operation operation) {
    this(owner, subjectUid, actorUid, operation, null, null);
  }

  public static UserAccountMutationEvent copiedSqlRows(
      Object owner,
      String sourceSubjectUid,
      String targetSubjectUid,
      String actorUid,
      int affectedRows) {
    return new UserAccountMutationEvent(
        owner,
        targetSubjectUid,
        actorUid,
        Operation.SQL_COPY_INSERT,
        sourceSubjectUid,
        affectedRows);
  }

  private UserAccountMutationEvent(
      Object owner,
      String subjectUid,
      String actorUid,
      Operation operation,
      String sourceSubjectUid,
      Integer affectedRows) {
    super(owner);
    if (operation == Operation.SQL_COPY_INSERT && (affectedRows == null || affectedRows <= 0))
      throw new IllegalArgumentException("Account SQL copy requires positive inserted rows");
    this.sourceSubjectUid = sourceSubjectUid;
    this.affectedRows = affectedRows;
    this.subjectUid = subjectUid;
    this.actorUid = actorUid;
    this.operation = Objects.requireNonNull(operation);
  }
}
