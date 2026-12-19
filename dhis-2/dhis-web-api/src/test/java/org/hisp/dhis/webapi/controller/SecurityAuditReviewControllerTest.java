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
package org.hisp.dhis.webapi.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.hisp.dhis.audit.AuditService;
import org.hisp.dhis.audit.SecurityAuditReview;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SecurityAuditReviewControllerTest {
  // FAU_SAR.1.1-AC-001, FAU_SAR.1.2-AC-001, FAU_SAR.2.1-AC-001, FAU_SAR.3.1-AC-001
  @Test
  void validatesAndBoundsSecurityRequestsWithoutCaching() throws Exception {
    var service = mock(AuditService.class);
    var review = new SecurityAuditReview(service, new ObjectMapper());
    var mvc = MockMvcBuilders.standaloneSetup(new SecurityAuditReviewController(review)).build();
    var previous = SecurityContextHolder.getContext();
    var context = SecurityContextHolder.createEmptyContext();
    SecurityContextHolder.setContext(context);
    try {
      assertThrows(org.springframework.security.access.AccessDeniedException.class,
          () -> review.read(null, null, null, null, null, 50));
      verifyNoInteractions(service);
      context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
          "reviewer", null, List.of(new SimpleGrantedAuthority("ALL"))));
      var invalid = mvc.perform(get("/api/audits/security").param("limit", "101"))
          .andReturn().getResponse();
      assertEquals(400, invalid.getStatus());
      verifyNoInteractions(service);
      var response = mvc.perform(get("/api/audits/security").param("event", "AE-004")
          .param("from", "2026-01-01T00:00:00Z").param("beforeId", "10"))
          .andReturn().getResponse();
      assertEquals(200, response.getStatus());
      assertEquals("no-store", response.getHeader("Cache-Control"));
      assertEquals("[]", response.getContentAsString());
      verify(service).getAudits(argThat(q -> q.getReviewPage().limit() == 50
          && q.getReviewPage().beforeId() == 10 && q.getCode().contains("AE-004")));
    } finally {
      SecurityContextHolder.setContext(previous);
    }
  }
}
