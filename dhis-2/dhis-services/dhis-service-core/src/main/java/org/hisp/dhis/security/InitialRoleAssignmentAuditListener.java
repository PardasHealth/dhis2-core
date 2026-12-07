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

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.PreInsertEvent;
import org.hibernate.event.spi.PreInsertEventListener;
import org.hibernate.internal.SessionFactoryImpl;
import org.hisp.dhis.user.User;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.UserRole;
import org.springframework.context.ApplicationContext;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Observes role UIDs in a new user's insert action, never an inferred recreation delta. */
@Slf4j
@Component
@RequiredArgsConstructor
public class InitialRoleAssignmentAuditListener implements PreInsertEventListener {
  private final EntityManagerFactory entityManagerFactory;
  private final ApplicationContext applicationContext;

  @PostConstruct
  public void register() {
    var factory = entityManagerFactory.unwrap(SessionFactoryImpl.class);
    var registry = factory.getServiceRegistry().getService(EventListenerRegistry.class);
    var group = registry.getEventListenerGroup(EventType.PRE_INSERT);
    for (var existing : group.listeners()) {
      if (existing instanceof InitialRoleAssignmentAuditListener) return;
    }
    group.appendListener(this);
  }

  @Override
  public boolean onPreInsert(PreInsertEvent event) {
    try {
      if (!(event.getEntity() instanceof User user)) return false;
      int index = Arrays.asList(event.getPersister().getPropertyNames()).indexOf("userRoles");
      Object[] state = event.getState();
      if (user.getUid() == null
          || user.getUid().isBlank()
          || index < 0
          || state == null
          || state.length <= index
          || !(state[index] instanceof Set<?> roles)) {
        unavailable();
        return false;
      }
      var uids = new TreeSet<String>();
      for (var element : roles) {
        if (!(element instanceof UserRole role)
            || role.getUid() == null
            || role.getUid().isBlank()) {
          unavailable();
          return false;
        }
        uids.add(role.getUid());
      }
      if (!uids.isEmpty())
        applicationContext.publishEvent(
            new RoleAssignmentMutationEvent(
                applicationContext,
                user.getUid(),
                actorUid(),
                List.copyOf(uids),
                List.of(),
                RoleAssignmentMutationEvent.StateScope.PRE_ENTITY_INSERT_ROLE_SET));
    } catch (RuntimeException e) {
      // Audit observation never vetoes the existing insert or exposes a private provider cause.
      log.error(
          "INITIAL_ROLE_ASSIGNMENT_AUDIT_OBSERVER_FAILURE eventId=AE-022 action=RECORD_NOT_CONFIRMED");
    }
    return false;
  }

  private String actorUid() {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) return null;
    return authentication.getPrincipal() instanceof UserDetails caller ? caller.getUid() : null;
  }

  private void unavailable() {
    log.warn(
        "INITIAL_ROLE_ASSIGNMENT_AUDIT_SNAPSHOT_UNAVAILABLE eventId=AE-022 action=CHANGE_NOT_INFERRED");
  }
}
