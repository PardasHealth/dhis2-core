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
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.event.spi.PreUpdateEvent;
import org.hibernate.event.spi.PreUpdateEventListener;
import org.hibernate.internal.SessionFactoryImpl;
import org.hisp.dhis.common.IdentifiableObject;
import org.hisp.dhis.sharing.AccessObject;
import org.hisp.dhis.user.UserDetails;
import org.hisp.dhis.user.sharing.Sharing;
import org.springframework.context.ApplicationContext;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Freezes permission-field flags/counts before an ORM update can mutate its action state. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SharingPermissionUpdateProducer implements PreUpdateEventListener {
  private final EntityManagerFactory entityManagerFactory;
  private final ApplicationContext applicationContext;

  @PostConstruct
  public void register() {
    var factory = entityManagerFactory.unwrap(SessionFactoryImpl.class);
    var group =
        factory
            .getServiceRegistry()
            .getService(EventListenerRegistry.class)
            .getEventListenerGroup(EventType.PRE_UPDATE);
    for (var existing : group.listeners())
      if (existing instanceof SharingPermissionUpdateProducer) return;
    group.appendListener(this);
  }

  @Override
  public boolean onPreUpdate(PreUpdateEvent event) {
    try {
      if (!(event.getEntity() instanceof IdentifiableObject object)) return false;
      int index = Arrays.asList(event.getPersister().getPropertyNames()).indexOf("sharing");
      if (index < 0) return false;
      var old = event.getOldState();
      var state = event.getState();
      if (old == null
          || state == null
          || old.length <= index
          || state.length <= index
          || !(old[index] instanceof Sharing previous)
          || !(state[index] instanceof Sharing requested)) {
        unavailable();
        return false;
      }
      Boolean users = sameAccess(previous.getUsers(), requested.getUsers());
      Boolean groups = sameAccess(previous.getUserGroups(), requested.getUserGroups());
      if (users == null || groups == null) {
        unavailable();
        return false;
      }
      var delta =
          new SharingPermissionUpdateEvent.Delta(
              !Objects.equals(previous.getOwner(), requested.getOwner()),
              !Objects.equals(previous.getPublicAccess(), requested.getPublicAccess()),
              !users,
              !groups,
              previous.getUsers().size(),
              requested.getUsers().size(),
              previous.getUserGroups().size(),
              requested.getUserGroups().size());
      if (delta.changed())
        applicationContext.publishEvent(
            new SharingPermissionUpdateEvent(
                applicationContext,
                object.getUid(),
                event.getPersister().getEntityName(),
                actorUid(),
                delta));
    } catch (RuntimeException e) {
      log.error(
          "SHARING_PERMISSION_AUDIT_OBSERVER_FAILURE eventId=AE-023 action=RECORD_NOT_CONFIRMED");
    }
    return false;
  }

  // Compare configured UID-keyed access values, ignoring display names.
  // Null/unsupported maps are not guessed to be empty grants.
  private Boolean sameAccess(
      Map<String, ? extends AccessObject> previous, Map<String, ? extends AccessObject> requested) {
    if (previous == null || requested == null) return null;
    boolean same = previous.size() == requested.size();
    for (var entry : previous.entrySet()) {
      if (entry.getKey() == null || entry.getValue() == null) return null;
      var next = requested.get(entry.getKey());
      if (next == null
          || !Objects.equals(entry.getValue().getId(), next.getId())
          || !Objects.equals(entry.getValue().getAccess(), next.getAccess())) same = false;
    }
    for (var entry : requested.entrySet())
      if (entry.getKey() == null || entry.getValue() == null) return null;
    return same;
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
        "SHARING_PERMISSION_AUDIT_SNAPSHOT_UNAVAILABLE eventId=AE-023 action=CHANGE_NOT_INFERRED");
  }
}
