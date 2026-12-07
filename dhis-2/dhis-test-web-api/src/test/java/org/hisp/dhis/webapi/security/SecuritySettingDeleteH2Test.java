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

import java.util.Set;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.AvailableSettings;
import org.hisp.dhis.setting.SecuritySettingMutationEvent;
import org.hisp.dhis.setting.SystemSetting;
import org.hisp.dhis.setting.hibernate.HibernateSystemSettingStore;
import org.hisp.dhis.test.IntegrationH2Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/** Real mapped Hibernate/H2 deletion; publisher is mocked, so this is not both-sink evidence. */
@IntegrationH2Test
class SecuritySettingDeleteH2Test {
  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void deletesReturnActualNamesAndPreserveCountNoOpsAndRollback(boolean commit) {
    var registry =
        new StandardServiceRegistryBuilder()
            .applySetting(AvailableSettings.DIALECT, "org.hibernate.dialect.H2Dialect")
            .applySetting(AvailableSettings.DRIVER, "org.h2.Driver")
            .applySetting(
                AvailableSettings.URL,
                "jdbc:h2:mem:settingdelete" + java.util.UUID.randomUUID() + ";NON_KEYWORDS=VALUE")
            .applySetting(AvailableSettings.USER, "sa")
            .applySetting(AvailableSettings.HBM2DDL_AUTO, "create-drop")
            .build();
    try (var factory =
            new MetadataSources(registry)
                .addResource("org/hisp/dhis/setting/SystemSetting.hbm.xml")
                .buildMetadata()
                .buildSessionFactory();
        var session = factory.openSession()) {
      var tx = session.beginTransaction();
      session.persist(new SystemSetting("minPasswordLength", "15"));
      session.persist(new SystemSetting("keyAccountRecovery", "true"));
      session.persist(new SystemSetting("applicationTitle", "private-setting-marker"));
      session.persist(new SystemSetting("outsideRequestedKeys", "private-unchanged"));
      tx.commit();
      session.clear();
      var publisher = mock(ApplicationEventPublisher.class);
      var store = new HibernateSystemSettingStore(session);
      store.setApplicationEventPublisher(publisher);
      tx = session.beginTransaction();
      var requested =
          Set.of(
              "minPasswordLength", "keyAccountRecovery", "applicationTitle", "maxPasswordLength");
      assertEquals(3, store.delete(requested));
      assertEquals(0, store.delete(requested));
      assertEquals(0, store.delete(Set.of()));
      if (commit) tx.commit();
      else tx.rollback();
      session.clear();
      var events = ArgumentCaptor.forClass(SecuritySettingMutationEvent.class);
      verify(publisher, times(2)).publishEvent(events.capture());
      assertEquals(
          Set.of("minPasswordLength", "keyAccountRecovery"),
          events.getAllValues().stream()
              .map(SecuritySettingMutationEvent::getSettingKey)
              .collect(java.util.stream.Collectors.toSet()));
      for (var event : events.getAllValues()) {
        assertEquals(SecuritySettingMutationEvent.Operation.DELETE, event.getOperation());
        assertEquals(1, event.getAffectedRows());
      }
      assertEquals(
          commit ? 1 : 4,
          ((Number)
                  session.createNativeQuery("SELECT count(*) FROM systemsetting").getSingleResult())
              .intValue());
      assertEquals(
          "private-unchanged",
          session
              .createNativeQuery(
                  "SELECT value FROM systemsetting WHERE name='outsideRequestedKeys'")
              .getSingleResult());
    } finally {
      StandardServiceRegistryBuilder.destroy(registry);
    }
  }
}
