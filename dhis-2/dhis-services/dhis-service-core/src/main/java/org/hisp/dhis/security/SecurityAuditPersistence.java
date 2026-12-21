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

import java.util.Optional;
import org.hisp.dhis.audit.Audit;
import org.hisp.dhis.audit.AuditService;
import org.hisp.dhis.audit.AuditFailureReporter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** Keeps security-event records independent of the operation's transaction outcome. */
@Service
public class SecurityAuditPersistence {
  private final AuditService auditService;

  private final InfrastructureAudit relay;
  private final TransactionTemplate transaction;

  public SecurityAuditPersistence(AuditService auditService) {
    this.auditService = auditService;
    this.relay = null;
    this.transaction = null;
  }

  @org.springframework.beans.factory.annotation.Autowired
  public SecurityAuditPersistence(
      AuditService auditService, PlatformTransactionManager manager, Optional<InfrastructureAudit> collector) {
    this.auditService = auditService;
    relay = collector.orElse(null);
    transaction = new TransactionTemplate(manager);
    transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  }

  // FAU_STG.4.1-AC-001. Include transaction acquisition and commit failures in recovery.
  public void persist(Audit audit) {
    if (relay != null && relay.deferWrites()) {
      if (relay.buffer(audit) && !relay.stopWrites()) return;
      throw new IllegalStateException("Security audit destination unavailable");
    }
    try {
      if (transaction == null) auditService.addAudit(audit);
      else transaction.executeWithoutResult(status -> auditService.addAudit(audit));
    } catch (RuntimeException failure) {
      if (relay != null) {
        relay.report(AuditFailureReporter.Cause.SECURITY_WRITE);
        if (relay.buffer(audit) && !relay.stopWrites()) return;
      }
      throw failure;
    }
  }
}
