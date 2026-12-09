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

/** An immutable permission-field projection, never a sharing object or grant recipient list. */
@Getter
public class SharingPermissionUpdateEvent extends ApplicationEvent {
  public record Delta(
      boolean ownerChanged,
      boolean publicAccessChanged,
      boolean usersChanged,
      boolean groupsChanged,
      int previousUserCount,
      int newUserCount,
      int previousGroupCount,
      int newGroupCount) {
    public Delta {
      if (previousUserCount < 0 || newUserCount < 0 || previousGroupCount < 0 || newGroupCount < 0)
        throw new IllegalArgumentException("Grant counts must be nonnegative");
    }

    public boolean changed() {
      return ownerChanged || publicAccessChanged || usersChanged || groupsChanged;
    }
  }

  private final String subjectUid;
  private final String subjectType;
  private final String actorUid;
  private final Delta delta;
  private final boolean sqlGroupGrantRemoval;

  public SharingPermissionUpdateEvent(
      Object owner, String subjectUid, String subjectType, String actorUid, Delta delta) {
    this(owner, subjectUid, subjectType, actorUid, Objects.requireNonNull(delta), false);
    if (!delta.changed())
      throw new IllegalArgumentException("A permission field change is required");
  }

  public static SharingPermissionUpdateEvent forSqlGroupGrantRemoval(
      Object owner, String subjectUid, String subjectType, String actorUid) {
    return new SharingPermissionUpdateEvent(owner, subjectUid, subjectType, actorUid, null, true);
  }

  private SharingPermissionUpdateEvent(
      Object owner,
      String subjectUid,
      String subjectType,
      String actorUid,
      Delta delta,
      boolean sqlGroupGrantRemoval) {
    super(owner);
    this.subjectUid = subjectUid;
    this.subjectType = subjectType;
    this.actorUid = actorUid;
    this.delta = delta;
    this.sqlGroupGrantRemoval = sqlGroupGrantRemoval;
  }
}
