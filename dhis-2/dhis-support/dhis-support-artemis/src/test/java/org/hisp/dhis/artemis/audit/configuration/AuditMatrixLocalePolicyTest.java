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
package org.hisp.dhis.artemis.audit.configuration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Locale;
import java.util.Set;
import org.hisp.dhis.artemis.AuditProducerConfiguration;
import org.hisp.dhis.artemis.audit.Audit;
import org.hisp.dhis.artemis.audit.AuditManager;
import org.hisp.dhis.artemis.audit.AuditProducerSupplier;
import org.hisp.dhis.artemis.audit.AuditScheduler;
import org.hisp.dhis.artemis.audit.legacy.AuditObjectFactory;
import org.hisp.dhis.artemis.config.ArtemisConfigData;
import org.hisp.dhis.artemis.config.ArtemisMode;
import org.hisp.dhis.artemis.config.UsernameSupplier;
import org.hisp.dhis.audit.AuditScope;
import org.hisp.dhis.audit.AuditType;
import org.hisp.dhis.external.conf.ConfigurationKey;
import org.hisp.dhis.external.conf.DhisConfigurationProvider;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ResourceLock("java.util.Locale.default")
class AuditMatrixLocalePolicyTest {
  @ParameterizedTest
  @ValueSource(strings = {"en", "tr", "az"})
  void explicitlySelectedApiReadIsNotLost(String language) {
    withLocale(
        language,
        () -> assertEquals(Set.of(AuditType.READ), matrix("READ").configure().get(AuditScope.API)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"en", "tr", "az"})
  void explicitlyDisabledApiDoesNotFallBackToEnabledDefaults(String language) {
    withLocale(
        language, () -> assertEquals(Set.of(), matrix("DISABLED").configure().get(AuditScope.API)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"en", "tr", "az"})
  void invalidApiSelectionFailsConfigurationInEveryLocale(String language) {
    withLocale(
        language,
        () -> {
          var error =
              assertThrows(IllegalArgumentException.class, () -> matrix("READX").configure());
          assertTrue(error.getMessage().contains("audit.api"));
          assertFalse(error.getMessage().contains("READX"));
        });
  }

  @ParameterizedTest
  @ValueSource(strings = {"en", "tr", "az"})
  void absentSettingsRetainExistingDefaultsForAllScopes(String language) {
    withLocale(
        language,
        () -> {
          var configured = matrix(null).configure();
          for (AuditScope scope : AuditScope.values())
            assertEquals(
                Set.of(AuditType.CREATE, AuditType.UPDATE, AuditType.DELETE, AuditType.SECURITY),
                configured.get(scope));
        });
  }

  @ParameterizedTest
  @ValueSource(strings = {"en", "tr", "az"})
  void realMatrixPublishesSelectedEventAndFiltersUnselectedEvent(String language) {
    withLocale(
        language,
        () -> {
          var publisher = mock(AuditProducerSupplier.class);
          var manager =
              new AuditManager(
                  publisher,
                  mock(AuditScheduler.class),
                  mock(AuditProducerConfiguration.class),
                  new AuditMatrix(matrix("READ")),
                  mock(AuditObjectFactory.class),
                  mock(UsernameSupplier.class));
          Audit selected =
              Audit.builder()
                  .auditScope(AuditScope.API)
                  .auditType(AuditType.READ)
                  .createdBy("fixture-actor")
                  .data("{}")
                  .build();
          Audit unselected =
              Audit.builder()
                  .auditScope(AuditScope.API)
                  .auditType(AuditType.SECURITY)
                  .createdBy("fixture-actor")
                  .data("{}")
                  .build();
          manager.send(selected);
          manager.send(unselected);
          verify(publisher).publish(selected);
          verify(publisher, never()).publish(unselected);
          verifyNoMoreInteractions(publisher);
        });
  }

  private static AuditMatrixConfigurer matrix(String apiSelection) {
    var config = mock(DhisConfigurationProvider.class);
    when(config.isEnabled(ConfigurationKey.AUDIT_DATABASE)).thenReturn(true);
    when(config.getProperty(ConfigurationKey.AUDIT_API_MATRIX)).thenReturn(apiSelection);
    var artemis = new ArtemisConfigData();
    artemis.setMode(ArtemisMode.EMBEDDED);
    return new AuditMatrixConfigurer(config, artemis);
  }

  private static void withLocale(String language, Runnable assertion) {
    Locale original = Locale.getDefault();
    Locale display = Locale.getDefault(Locale.Category.DISPLAY);
    Locale format = Locale.getDefault(Locale.Category.FORMAT);
    try {
      Locale.setDefault(Locale.forLanguageTag(language));
      assertion.run();
    } finally {
      Locale.setDefault(original);
      Locale.setDefault(Locale.Category.DISPLAY, display);
      Locale.setDefault(Locale.Category.FORMAT, format);
    }
  }
}
