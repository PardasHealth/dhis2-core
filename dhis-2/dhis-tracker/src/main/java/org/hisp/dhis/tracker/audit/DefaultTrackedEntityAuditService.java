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
package org.hisp.dhis.tracker.audit;

import java.util.List;
import javax.annotation.Nonnull;
import lombok.RequiredArgsConstructor;
import org.hisp.dhis.audit.AuditOperationType;
import org.hisp.dhis.common.IdentifiableObjectManager;
import org.hisp.dhis.common.NonTransactional;
import org.hisp.dhis.trackedentity.TrackedEntityAuditQueryParams;
import org.hisp.dhis.tracker.acl.TrackerAccessManager;
import org.hisp.dhis.tracker.model.TrackedEntity;
import org.hisp.dhis.user.CurrentUserUtil;
import org.hisp.dhis.user.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author Abyot Asalefew Gizaw abyota@gmail.com
 */
@RequiredArgsConstructor
@Service("org.hisp.dhis.trackedentity.TrackedEntityChangeLogService")
public class DefaultTrackedEntityAuditService implements TrackedEntityAuditService {
  private final TrackedEntityAuditStore trackedEntityAuditStore;

  private final IdentifiableObjectManager manager;

  private final TrackerAccessManager trackerAccessManager;

  private final AsyncTrackedEntityAuditWriter asyncTrackedEntityAuditWriter;

  private final TrackerAccessAudit securityAudit;

  @Override
  @NonTransactional
  public void addTrackedEntityAudit(
      AuditOperationType type, String username, TrackedEntity trackedEntity) {
    if (username == null || trackedEntity == null) {
      return;
    }
    addTrackedEntityAudit(type, username, List.of(trackedEntity));
  }

  /**
   * Resolves the audit values on the CALLER thread, where the Hibernate session that owns these
   * entities is still open and single-threaded, then hands immutable values to the async writer.
   * Dereferencing {@code getTrackedEntityType()} on the async thread instead is a race: the entity
   * may be a proxy whose session has been closed, which throws LazyInitializationException that the
   * async uncaught-exception handler swallows - silently losing the audit record.
   */
  @Override
  @NonTransactional
  public void addTrackedEntityAudit(
      AuditOperationType type, String username, @Nonnull List<TrackedEntity> trackedEntities) {
    if (username == null) {
      return;
    }

    // FAU_GEN.1.1-AC-027, FAU_GEN.1.1-AC-028, FAU_GEN.1.1-AC-029.
    // Observe the request independently of per-type legacy history, once per search page.
    if (type == AuditOperationType.SEARCH || trackedEntities.stream().anyMatch(te -> te != null)) {
      securityAudit.record(type, username, trackedEntities.size());
    }

    List<TrackedEntityAudit> audits =
        trackedEntities.stream()
            .filter(te -> te != null && te.getTrackedEntityType() != null)
            .filter(te -> te.getTrackedEntityType().isAllowAuditLog())
            .map(te -> new TrackedEntityAudit(te.getUid(), username, type))
            .toList();

    if (audits.isEmpty()) {
      return;
    }

    asyncTrackedEntityAuditWriter.addTrackedEntityAudits(audits);
  }

  @Override
  @Transactional(readOnly = true)
  public List<TrackedEntityAudit> getTrackedEntityAudits(TrackedEntityAuditQueryParams params) {
    var permitted = readableQuery(params);
    return permitted == null ? List.of() : trackedEntityAuditStore.getTrackedEntityAudit(permitted);
  }

  @Override
  @Transactional(readOnly = true)
  public int getTrackedEntityAuditsCount(TrackedEntityAuditQueryParams params) {
    var permitted = readableQuery(params);
    return permitted == null ? 0 : trackedEntityAuditStore.getTrackedEntityAuditCount(permitted);
  }

  // FAU_SAR.2.1-AC-002 and FAU_SAR.1.1-AC-002. Authorize before counting or paging.
  private TrackedEntityAuditQueryParams readableQuery(TrackedEntityAuditQueryParams params) {
    UserDetails user = CurrentUserUtil.getCurrentUserDetails();
    if (user.isSuper()) return params;

    List<String> candidates =
        params.hasTrackedEntities()
            ? params.getTrackedEntities()
            : trackedEntityAuditStore.getMatchingTrackedEntityUids(params);
    List<String> readable =
        candidates.stream()
            .distinct()
            .filter(
                uid -> {
                  if (uid == null || uid.isBlank()) return false;
                  TrackedEntity entity = manager.get(TrackedEntity.class, uid);
                  return entity != null && trackerAccessManager.canRead(user, entity).isEmpty();
                })
            .toList();
    // An empty UID filter means unrestricted in the store. Never submit it on denial.
    if (readable.isEmpty()) return null;

    return new TrackedEntityAuditQueryParams()
        .setTrackedEntities(readable)
        .setUsers(params.getUsers())
        .setAuditTypes(params.getAuditTypes())
        .setStartDate(params.getStartDate())
        .setEndDate(params.getEndDate())
        .setPager(params.getPager());
  }
}
