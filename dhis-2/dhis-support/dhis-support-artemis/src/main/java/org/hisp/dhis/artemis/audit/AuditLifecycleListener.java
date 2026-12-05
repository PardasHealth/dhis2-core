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
package org.hisp.dhis.artemis.audit;

import java.time.Instant;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ApplicationContextEvent;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.ContextStartedEvent;
import org.springframework.context.event.ContextStoppedEvent;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/**
 * Records lifecycle boundaries of the application context hosting the audit components. These local
 * log records do not attest broker availability, completed shutdown or durable collection. They use
 * the existing logging configuration independently of business audit payload settings.
 */
@Slf4j
@Component
public class AuditLifecycleListener
    implements ApplicationListener<ApplicationContextEvent>, Ordered {
  private final ApplicationContext applicationContext;
  private final UUID instanceId = UUID.randomUUID();
  private boolean running;

  public AuditLifecycleListener(ApplicationContext applicationContext) {
    this.applicationContext = applicationContext;
  }

  @Override
  public int getOrder() {
    // Record close before ordinary shutdown listeners can dismantle logging resources.
    return Ordered.HIGHEST_PRECEDENCE;
  }

  @Override
  public boolean supportsAsyncExecution() {
    // Lifecycle records must finish before the context can dismantle their resources.
    return false;
  }

  @Override
  public synchronized void onApplicationEvent(ApplicationContextEvent event) {
    // Child events propagate to their parents. Only record this bean's own context.
    if (event.getApplicationContext() != applicationContext) return;
    if (event instanceof ContextRefreshedEvent || event instanceof ContextStartedEvent) {
      if (!running) {
        running = true;
        record("START", event, "READY");
      }
    } else if (event instanceof ContextStoppedEvent || event instanceof ContextClosedEvent) {
      if (running) {
        running = false;
        record("STOP", event, event instanceof ContextClosedEvent ? "STOP_REQUESTED" : "STOPPED");
      }
    }
  }

  private void record(String action, ApplicationContextEvent event, String outcome) {
    log.info(
        "AUDIT_LIFECYCLE event={} facility=APPLICATION_AUDIT_CONTEXT actor=SYSTEM"
            + " instanceId={} timestamp={} boundary={} outcome={}",
        action,
        instanceId,
        Instant.ofEpochMilli(event.getTimestamp()),
        event.getClass().getSimpleName(),
        outcome);
    applicationContext.publishEvent(
        new AuditContextLifecycleEvent(
            applicationContext,
            instanceId,
            "START".equals(action),
            Instant.ofEpochMilli(event.getTimestamp()),
            event.getClass().getSimpleName(),
            outcome));
  }
}
