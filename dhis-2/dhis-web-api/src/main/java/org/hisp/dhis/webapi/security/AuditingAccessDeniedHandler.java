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
package org.hisp.dhis.webapi.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.hisp.dhis.user.UserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.stereotype.Component;

/** Observe fixed filter denial metadata, then preserve the existing default response. */
@Slf4j
@Component
public class AuditingAccessDeniedHandler implements AccessDeniedHandler {
  private final ApplicationEventPublisher publisher;
  private final AccessDeniedHandler delegate;

  @Autowired
  public AuditingAccessDeniedHandler(ApplicationEventPublisher publisher) {
    this(publisher, new AccessDeniedHandlerImpl());
  }

  AuditingAccessDeniedHandler(ApplicationEventPublisher publisher, AccessDeniedHandler delegate) {
    this.publisher = publisher;
    this.delegate = delegate;
  }

  @Override
  public void handle(
      HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
      throws IOException, ServletException {
    try {
      var authentication = SecurityContextHolder.getContext().getAuthentication();
      String uid =
          authentication != null
                  && authentication.isAuthenticated()
                  && !(authentication instanceof AnonymousAuthenticationToken)
                  && authentication.getPrincipal() instanceof UserDetails caller
              ? caller.getUid()
              : null;
      AccessDeniedAuditEvent.Kind kind =
          exception instanceof MissingCsrfTokenException
              ? AccessDeniedAuditEvent.Kind.CSRF_MISSING_TOKEN
              : exception instanceof InvalidCsrfTokenException
                  ? AccessDeniedAuditEvent.Kind.CSRF_INVALID_TOKEN
                  : AccessDeniedAuditEvent.Kind.FILTER_ACCESS_DENIED;
      publisher.publishEvent(new AccessDeniedAuditEvent(publisher, uid, kind));
    } catch (RuntimeException e) {
      log.error(
          "FILTER_ACCESS_DENIAL_AUDIT_OBSERVER_FAILURE eventId=AE-024 action=RECORD_NOT_CONFIRMED");
    }
    delegate.handle(request, response, exception);
  }
}
