/*
 * Copyright (c) 2004-2026, University of Oslo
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
package org.hisp.dhis.webapi.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import java.util.Set;
import org.hibernate.Session;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hisp.dhis.common.UID;
import org.hisp.dhis.security.RoleAssignmentMutationEvent;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.test.IntegrationH2Test;
import org.hisp.dhis.user.hibernate.HibernateUserRoleStore;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/** Real minimal H2 SQL with mocked Hibernate metadata/publisher; not canonical sink evidence. */
@IntegrationH2Test
class RoleMembershipCopyH2Test {
  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void copiesOnlyNewPairsAndPreservesSourceAndOtherUsers(boolean commit) {
    var ds =
        new DriverManagerDataSource(
            "jdbc:h2:mem:rolecopy" + java.util.UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
    var jdbc = new JdbcTemplate(ds);
    var em = mock(EntityManager.class);
    var session = mock(Session.class);
    var factory = mock(SessionFactoryImplementor.class);
    var services = mock(org.hibernate.engine.jdbc.spi.JdbcServices.class);
    when(em.unwrap(Session.class)).thenReturn(session);
    when(session.getSessionFactory()).thenReturn(factory);
    when(factory.unwrap(SessionFactoryImplementor.class)).thenReturn(factory);
    when(factory.getJdbcServices()).thenReturn(services);
    when(services.getDialect()).thenReturn(new org.hibernate.dialect.H2Dialect());
    var publisher = mock(ApplicationEventPublisher.class);
    var store = new HibernateUserRoleStore(em, jdbc, publisher, mock(AclService.class));
    try {
      jdbc.execute("CREATE TABLE userinfo (userinfoid bigint primary key, uid varchar(11))");
      jdbc.execute("CREATE TABLE userrole (userroleid bigint primary key, uid varchar(11))");
      jdbc.execute("CREATE TABLE userrolemembers (userroleid bigint, userid bigint)");
      jdbc.update(
          "INSERT INTO userinfo VALUES (1,'SourceUid01'),(2,'TargetUid01'),(3,'OtherUid001')");
      jdbc.update("INSERT INTO userrole VALUES (1,'RoleUid0001'),(2,'RoleUid0002')");
      // A deliberately missing lookup tests retained row evidence without inventing a role UID.
      jdbc.update("INSERT INTO userrolemembers VALUES (1,1),(2,1),(3,1),(1,2),(2,3)");
      new TransactionTemplate(new DataSourceTransactionManager(ds))
          .executeWithoutResult(
              status -> {
                store.copyRoleMemberships(UID.of("SourceUid01"), UID.of("TargetUid01"));
                assertEquals(3, count(jdbc, 2));
                store.copyRoleMemberships(UID.of("SourceUid01"), UID.of("TargetUid01"));
                store.copyRoleMemberships(UID.of("SourceUid01"), UID.of("SourceUid01"));
                store.copyRoleMemberships(UID.of("MissingUid1"), UID.of("TargetUid01"));
                if (!commit) status.setRollbackOnly();
              });
      var events = ArgumentCaptor.forClass(RoleAssignmentMutationEvent.class);
      verify(publisher, times(2)).publishEvent(events.capture());
      assertEquals(
          Set.of("RoleUid0002"),
          events.getAllValues().stream()
              .flatMap(event -> event.getAddedRoleUids().stream())
              .collect(java.util.stream.Collectors.toSet()));
      assertEquals(
          1,
          events.getAllValues().stream()
              .filter(event -> event.getAddedRoleUids().isEmpty())
              .count());
      for (var event : events.getAllValues()) {
        assertEquals("SourceUid01", event.getSourceSubjectUid());
        assertEquals("TargetUid01", event.getSubjectUid());
        assertEquals(1, event.getAffectedRows());
      }
      assertEquals(commit ? 3 : 1, count(jdbc, 2));
      assertEquals(3, count(jdbc, 1));
      assertEquals(1, count(jdbc, 3));
    } finally {
      jdbc.execute("SHUTDOWN");
    }
  }

  private int count(JdbcTemplate jdbc, int user) {
    return jdbc.queryForObject(
        "SELECT count(*) FROM userrolemembers WHERE userid=?", Integer.class, user);
  }
}
