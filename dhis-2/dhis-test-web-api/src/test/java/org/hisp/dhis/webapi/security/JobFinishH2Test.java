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
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.hibernate.Session;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.AvailableSettings;
import org.hisp.dhis.common.UID;
import org.hisp.dhis.scheduling.HibernateJobConfigurationStore;
import org.hisp.dhis.scheduling.JobStatus;
import org.hisp.dhis.security.JobFinishEvent;
import org.hisp.dhis.security.acl.AclService;
import org.hisp.dhis.test.IntegrationH2Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** Actual H2/StatelessSession finish SQL; minimal entity mapping and mocked publisher/ACL. */
@IntegrationH2Test
class JobFinishH2Test {
  @ParameterizedTest
  @CsvSource({
    "COMPLETED,false",
    "COMPLETED,true",
    "FAILED,false",
    "FAILED,true",
    "STOPPED,false",
    "STOPPED,true"
  })
  void exactReturnedFinishStatusRespectsCancellationAndGuard(String requested, boolean cancel) {
    var dataSource =
        new DriverManagerDataSource(
            "jdbc:h2:mem:finish" + java.util.UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
    var jdbc = new JdbcTemplate(dataSource);
    jdbc.execute(
        "CREATE TABLE jobconfiguration(jobconfigurationid bigint primary key,uid varchar(11) unique,lastupdated timestamp,lastexecutedstatus varchar(30),lastfinished timestamp,lastalive timestamp,cancel boolean,enabled boolean,queueposition integer,schedulingtype varchar(12),cronexpression varchar(100),delay integer,jobstatus varchar(30))");
    jdbc.update(
        "INSERT INTO jobconfiguration(jobconfigurationid,uid,jobstatus,lastexecutedstatus,enabled,schedulingtype,cronexpression,cancel) VALUES(1,'FinishUid01','RUNNING','NOT_STARTED',true,'CRON','0 0 0 * * ?',?)",
        cancel);
    var registry =
        new StandardServiceRegistryBuilder()
            .applySetting(AvailableSettings.DATASOURCE, dataSource)
            .applySetting(AvailableSettings.DIALECT, "org.hibernate.dialect.H2Dialect")
            .applySetting(AvailableSettings.HBM2DDL_AUTO, "none")
            .build();
    String mapping =
        """
      <?xml version="1.0"?>
      <!DOCTYPE hibernate-mapping PUBLIC "-//Hibernate/Hibernate Mapping DTD 3.0//EN" "http://www.hibernate.org/dtd/hibernate-mapping-3.0.dtd">
      <hibernate-mapping><class name="org.hisp.dhis.scheduling.JobConfiguration" table="jobconfiguration">
      <id name="id" column="jobconfigurationid"><generator class="assigned"/></id>
      <property name="uid" column="uid"/></class></hibernate-mapping>
      """;
    try (var factory =
            new MetadataSources(registry)
                .addInputStream(new ByteArrayInputStream(mapping.getBytes(StandardCharsets.UTF_8)))
                .buildMetadata()
                .buildSessionFactory();
        var session = factory.openSession()) {
      var em = mock(EntityManager.class);
      when(em.unwrap(Session.class)).thenReturn(session);
      var publisher = mock(ApplicationEventPublisher.class);
      var store = new HibernateJobConfigurationStore(em, jdbc, publisher, mock(AclService.class));
      assertTrue(store.tryFinish(UID.of("FinishUid01"), JobStatus.valueOf(requested)));
      var event = ArgumentCaptor.forClass(JobFinishEvent.class);
      verify(publisher).publishEvent(event.capture());
      String expected = cancel ? "STOPPED" : requested;
      assertEquals(expected, event.getValue().getDatabaseStatus().name());
      assertEquals(requested, event.getValue().getRequestedStatus().name());
      assertEquals(
          expected,
          jdbc.queryForObject("SELECT lastexecutedstatus FROM jobconfiguration", String.class));
      assertEquals(
          "SCHEDULED", jdbc.queryForObject("SELECT jobstatus FROM jobconfiguration", String.class));
      assertFalse(store.tryFinish(UID.of("FinishUid01"), JobStatus.COMPLETED));
      verifyNoMoreInteractions(publisher);
    } finally {
      StandardServiceRegistryBuilder.destroy(registry);
      jdbc.execute("SHUTDOWN");
    }
  }
}
