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

/** A positive SQL membership change containing pair/caller UIDs, never a member list. */
@Getter
public class GroupMembershipMutationEvent extends ApplicationEvent {
  public enum Operation {
    ADD_MEMBER,
    REMOVE_MEMBER,
    REMOVE_ALL_MEMBERSHIPS
  }

  private final String subjectUid;
  private final String groupUid;
  private final int affectedRows;
  private final String actorUid;
  private final Operation operation;

  public GroupMembershipMutationEvent(
      Object owner,
      String subjectUid,
      String groupUid,
      String actorUid,
      Operation operation,
      int affectedRows) {
    super(owner);
    if (affectedRows <= 0)
      throw new IllegalArgumentException("Membership change requires positive rows");
    this.subjectUid = subjectUid;
    this.groupUid = groupUid;
    this.affectedRows = affectedRows;
    this.actorUid = actorUid;
    this.operation = Objects.requireNonNull(operation);
  }
}
