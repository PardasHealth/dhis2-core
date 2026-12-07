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
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.PreCollectionUpdateEvent;
import org.hibernate.event.spi.PreCollectionUpdateEventListener;
import org.hibernate.internal.SessionFactoryImpl;
import org.hisp.dhis.user.User;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.UserRole;
import org.springframework.context.ApplicationContext;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Observes existing owning role sets; recreation, removal and initial assignment are separate. */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleAssignmentCollectionAuditListener implements PreCollectionUpdateEventListener {
  private static final String ROLE = User.class.getName() + ".userRoles";
  private final EntityManagerFactory entityManagerFactory;
  private final ApplicationContext applicationContext;

  @PostConstruct
  public void register() {
    var factory = entityManagerFactory.unwrap(SessionFactoryImpl.class);
    var registry = factory.getServiceRegistry().getService(EventListenerRegistry.class);
    var group = registry.getEventListenerGroup(EventType.PRE_COLLECTION_UPDATE);
    for (var existing : group.listeners()) {
      if (existing instanceof RoleAssignmentCollectionAuditListener) return;
    }
    group.appendListener(this);
  }

  @Override
  public void onPreUpdateCollection(PreCollectionUpdateEvent event) {
    // Collection snapshots are replaced during flush. Copy only UID deltas while available.
    // This is a staged change, not proof of SQL success or transaction commit.
    try {
      var collection = event.getCollection();
      if (!ROLE.equals(collection.getRole())) return;
      if (!(event.getAffectedOwnerOrNull() instanceof User owner)
          || owner.getUid() == null
          || owner.getUid().isBlank()
          || !(collection instanceof Set<?> current)) {
        unavailable();
        return;
      }
      var entry = event.getSession().getPersistenceContext().getCollectionEntry(collection);
      if (entry == null || !(entry.getSnapshot() instanceof Map<?, ?> snapshot)) {
        unavailable();
        return;
      }
      var previous = uids(snapshot.keySet());
      var requested = uids(current);
      if (previous == null || requested == null) {
        unavailable();
        return;
      }
      var added = new TreeSet<>(requested);
      added.removeAll(previous);
      var removed = new TreeSet<>(previous);
      removed.removeAll(requested);
      if (added.isEmpty() && removed.isEmpty()) return;
      applicationContext.publishEvent(
          new RoleAssignmentMutationEvent(
              applicationContext,
              owner.getUid(),
              actorUid(),
              java.util.List.copyOf(added),
              java.util.List.copyOf(removed)));
    } catch (RuntimeException e) {
      // Do not leak provider causes or change the authorization/mutation contract.
      log.error(
          "ROLE_ASSIGNMENT_AUDIT_OBSERVER_FAILURE eventId=AE-022 action=RECORD_NOT_CONFIRMED");
    }
  }

  private Set<String> uids(Set<?> roles) {
    var result = new TreeSet<String>();
    for (var element : roles) {
      if (!(element instanceof UserRole role) || role.getUid() == null || role.getUid().isBlank())
        return null;
      result.add(role.getUid());
    }
    return result;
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
        "ROLE_ASSIGNMENT_AUDIT_SNAPSHOT_UNAVAILABLE eventId=AE-022 action=CHANGE_NOT_INFERRED");
  }
}
