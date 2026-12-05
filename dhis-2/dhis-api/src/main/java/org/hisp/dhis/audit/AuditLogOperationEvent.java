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
package org.hisp.dhis.audit;

import java.util.Objects;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/** Selected metadata about an audit-table operation; never contains query filters or records. */
@Getter
public class AuditLogOperationEvent extends ApplicationEvent {
  public enum Operation {
    QUERY,
    COUNT,
    DELETE_ID,
    DELETE_QUERY;

    public boolean isDeletion() {
      return this == DELETE_ID || this == DELETE_QUERY;
    }
  }

  public enum Outcome {
    SUCCESS,
    FAILURE,
    ROLLED_BACK,
    UNKNOWN
  }

  private final Operation operation;
  private final Outcome outcome;
  private final int affectedRows;
  private final String actor;
  private final String subjectUid;

  public AuditLogOperationEvent(
      Object owner,
      Operation operation,
      Outcome outcome,
      int affectedRows,
      String actor,
      String subjectUid) {
    super(owner);
    this.operation = Objects.requireNonNull(operation);
    this.outcome = Objects.requireNonNull(outcome);
    this.affectedRows = affectedRows;
    this.actor = Objects.requireNonNull(actor);
    this.subjectUid = subjectUid;
  }
}
