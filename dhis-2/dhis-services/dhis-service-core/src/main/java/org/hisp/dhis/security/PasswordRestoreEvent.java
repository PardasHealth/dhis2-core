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
import org.hisp.dhis.user.RestoreType;
import org.springframework.context.ApplicationEvent;

/** A validated internal restore or expired-password change staged for a transaction; contains no proof or credentials. */
@Getter
public class PasswordRestoreEvent extends ApplicationEvent {
  private final String subjectUid;
  private final RestoreType restoreType;

  // FAU_GEN.1.1-AC-012. The recorder and the subject of an administrative change differ.
  public enum Operation {
    INTERNAL_PASSWORD_RESTORE, EXPIRED_PASSWORD_CHANGE, SELF_PASSWORD_CHANGE, METADATA_PASSWORD_CHANGE
  }

  private final Operation operation;
  private final String actorUid;

  PasswordRestoreEvent(Object owner, String uid, Operation operation, String actorUid) {
    super(owner);
    if (operation == Operation.INTERNAL_PASSWORD_RESTORE) throw new IllegalArgumentException();
    this.operation = Objects.requireNonNull(operation);
    this.subjectUid = uid;
    this.actorUid = actorUid;
    this.restoreType = null;
  }

  public PasswordRestoreEvent(Object owner, String subjectUid, RestoreType restoreType) {
    super(owner);
    this.subjectUid = subjectUid;
    this.restoreType = Objects.requireNonNull(restoreType);
    this.operation = Operation.INTERNAL_PASSWORD_RESTORE;
    this.actorUid = null;
  }
}
