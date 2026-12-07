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
package org.hisp.dhis.setting.hibernate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import org.hibernate.query.NativeQuery;
import org.hisp.dhis.setting.SecuritySettingMutationEvent;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class SecuritySettingMutationStoreTest {
  private final NativeQuery update = mock(NativeQuery.class, RETURNS_SELF);
  private final NativeQuery insert = mock(NativeQuery.class, RETURNS_SELF);
  private final NativeQuery deletion = mock(NativeQuery.class, RETURNS_SELF);
  private final ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
  private FixtureStore store;

  @BeforeEach
  void setup() {
    store = new FixtureStore(update, insert, deletion, false);
    store.setApplicationEventPublisher(publisher);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({"0,0", "0,1", "1,1", "2,1", "0,2"})
  void onlyAcceptedSqlWritesPublishTheKeyAndActualResultCount(int updated, int inserted) {
    when(update.executeUpdate()).thenReturn(updated);
    when(insert.executeUpdate()).thenReturn(inserted);
    store.put("minPasswordLength", "private-value-not-retained-by-event");
    int rows = updated > 0 ? updated : inserted;
    if (rows == 0) verifyNoInteractions(publisher);
    else {
      var event = ArgumentCaptor.forClass(SecuritySettingMutationEvent.class);
      verify(publisher).publishEvent(event.capture());
      assertSame(publisher, event.getValue().getSource());
      assertEquals("minPasswordLength", event.getValue().getSettingKey());
      assertEquals(rows, event.getValue().getAffectedRows());
    }
    if (updated > 0) verify(insert, never()).executeUpdate();
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(
      strings = {"keyEmailPassword", "applicationTitle", "private-arbitrary-key"})
  void nonallowlistedKeysDoNotPublishValuesOrTargets(String key) {
    when(update.executeUpdate()).thenReturn(1);
    store.put(key, "private-value");
    verifyNoInteractions(publisher);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {true, false})
  void sqlFailureDoesNotPublishAnAcceptedWrite(boolean updating) {
    when(update.executeUpdate()).thenReturn(updating ? 1 : 0);
    doThrow(new IllegalStateException("private-sql-provider"))
        .when(updating ? update : insert)
        .executeUpdate();
    assertThrows(
        IllegalStateException.class, () -> store.put("minPasswordLength", "private-value"));
    verifyNoInteractions(publisher);
  }

  @Test
  void standaloneStoreWithoutApplicationPublisherRetainsItsWriteBehavior() {
    store.setApplicationEventPublisher(null);
    when(update.executeUpdate()).thenReturn(1);
    assertDoesNotThrow(() -> store.put("minPasswordLength", "private-value"));
    verifyNoInteractions(publisher);
  }

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.CsvSource({
    "0,false", "1,false", "3,false", "0,true", "1,true", "3,true"
  })
  void deletionRecordsOnlyReturnedAllowlistedKeysButReturnsAllDeletedRows(int rows, boolean h2) {
    store = new FixtureStore(update, insert, deletion, h2);
    store.setApplicationEventPublisher(publisher);
    var deleted =
        java.util.List.of("minPasswordLength", "maxPasswordLength", "applicationTitle")
            .subList(0, rows);
    when(deletion.getResultList()).thenReturn(deleted);
    assertEquals(
        rows,
        store.delete(
            java.util.Set.of(
                "minPasswordLength",
                "maxPasswordLength",
                "applicationTitle",
                "keyAccountRecovery")));
    if (rows == 0) verifyNoInteractions(publisher);
    else {
      var events = ArgumentCaptor.forClass(SecuritySettingMutationEvent.class);
      verify(publisher, times(rows == 3 ? 2 : 1)).publishEvent(events.capture());
      assertEquals(
          new java.util.HashSet<>(
              deleted.stream().filter(SecuritySettingMutationEvent::isAudited).toList()),
          events.getAllValues().stream()
              .map(SecuritySettingMutationEvent::getSettingKey)
              .collect(java.util.stream.Collectors.toSet()));
      for (var event : events.getAllValues()) {
        assertEquals(SecuritySettingMutationEvent.Operation.DELETE, event.getOperation());
        assertEquals(1, event.getAffectedRows());
      }
    }
  }

  @Test
  void emptyDeletionDoesNotExecuteSqlOrPublish() {
    assertEquals(0, store.delete(java.util.Set.of()));
    verifyNoInteractions(deletion, publisher);
  }

  @Test
  void failedDeletionDoesNotPublishRequestedKeysAsDeleted() {
    when(deletion.getResultList()).thenThrow(new IllegalStateException("private-sql-provider"));
    assertThrows(
        IllegalStateException.class, () -> store.delete(java.util.Set.of("minPasswordLength")));
    verifyNoInteractions(publisher);
  }

  private static class FixtureStore extends HibernateSystemSettingStore {
    private final NativeQuery update, insert, deletion;

    FixtureStore(NativeQuery update, NativeQuery insert, NativeQuery deletion, boolean h2) {
      super(entityManager(h2));
      this.update = update;
      this.insert = insert;
      this.deletion = deletion;
    }

    @Override
    protected NativeQuery nativeSynchronizedQuery(String sql) {
      return sql.startsWith("update ") ? update : sql.startsWith("insert ") ? insert : deletion;
    }

    private static EntityManager entityManager(boolean h2) {
      var em = mock(EntityManager.class);
      var session = mock(org.hibernate.Session.class);
      var factory = mock(org.hibernate.engine.spi.SessionFactoryImplementor.class);
      var services = mock(org.hibernate.engine.jdbc.spi.JdbcServices.class);
      when(em.unwrap(org.hibernate.Session.class)).thenReturn(session);
      when(session.getSessionFactory()).thenReturn(factory);
      when(factory.unwrap(org.hibernate.engine.spi.SessionFactoryImplementor.class))
          .thenReturn(factory);
      when(factory.getJdbcServices()).thenReturn(services);
      when(services.getDialect())
          .thenReturn(
              h2
                  ? new org.hibernate.dialect.H2Dialect()
                  : new org.hibernate.dialect.PostgreSQL95Dialect());
      return em;
    }
  }
}
