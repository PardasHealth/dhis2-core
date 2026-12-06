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
package org.hisp.dhis.security.apikey;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import java.util.List;
import javax.annotation.CheckForNull;
import javax.annotation.Nonnull;
import org.hisp.dhis.common.hibernate.HibernateIdentifiableObjectStore;
import org.hisp.dhis.security.ApiTokenMutationEvent;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.user.CurrentUserUtil;
import org.hisp.dhis.user.User;
import org.hisp.dhis.user.UserDetails;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * @author Morten Svanæs <msvanaes@dhis2.org>
 */
@Repository
public class HibernateApiTokenStore extends HibernateIdentifiableObjectStore<ApiToken>
    implements ApiTokenStore {
  public HibernateApiTokenStore(
      EntityManager entityManager,
      JdbcTemplate jdbcTemplate,
      ApplicationEventPublisher publisher,
      AclService aclService) {
    super(entityManager, jdbcTemplate, publisher, ApiToken.class, aclService, true);
  }

  @Override
  public void save(
      @Nonnull ApiToken token, @Nonnull UserDetails userDetails, boolean clearSharing) {
    boolean newEntity = token.getId() == 0;
    super.save(token, userDetails, clearSharing);
    if (newEntity) {
      publisher.publishEvent(
          new ApiTokenMutationEvent(
              publisher,
              token.getUid(),
              userDetails.getUid(),
              ApiTokenMutationEvent.Operation.NEW_ENTITY_SAVE));
    }
  }

  @Override
  public void delete(@Nonnull ApiToken token) {
    UserDetails actor = CurrentUserUtil.getCurrentUserDetails();
    super.delete(token);
    publisher.publishEvent(
        new ApiTokenMutationEvent(
            publisher,
            token.getUid(),
            actor.getUid(),
            ApiTokenMutationEvent.Operation.DELETE_REQUEST));
  }

  @Override
  @Nonnull
  public List<ApiToken> getAllOwning(@Nonnull User currentUser) {
    CriteriaBuilder builder = getCriteriaBuilder();
    return getList(
        builder,
        newJpaParameters()
            .addPredicate(root -> builder.equal(root.get("createdBy"), currentUser))
            .addOrder(root -> builder.asc(root.get("created"))));
  }

  @Override
  @CheckForNull
  public ApiToken getByKey(@Nonnull String key, @Nonnull User currentUser) {
    CriteriaBuilder builder = getCriteriaBuilder();
    return getSingleResult(
        builder,
        newJpaParameters()
            .addPredicate(root -> builder.equal(root.get("key"), key))
            .addPredicate(root -> builder.equal(root.get("createdBy"), currentUser)));
  }

  @Override
  @CheckForNull
  public ApiToken getByKey(@Nonnull String key) {
    CriteriaBuilder builder = getCriteriaBuilder();
    return getSingleResult(
        builder, newJpaParameters().addPredicate(root -> builder.equal(root.get("key"), key)));
  }
}
