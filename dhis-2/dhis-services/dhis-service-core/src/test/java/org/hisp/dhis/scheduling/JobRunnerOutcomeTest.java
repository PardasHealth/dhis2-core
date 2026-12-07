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
package org.hisp.dhis.scheduling;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.concurrent.CancellationException;
import org.hisp.dhis.common.UID;
import org.hisp.dhis.setting.SystemSettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Runner decision controls for selected source row 1 / AE-056, not sink acceptance. */
class JobRunnerOutcomeTest {
  private final JobService jobs = mock(JobService.class);
  private final JobSchedulerLoopService service = mock(JobSchedulerLoopService.class);
  private final SystemSettingsService settings = mock(SystemSettingsService.class);
  private final Job job = mock(Job.class);
  private final JobProgress progress = mock(JobProgress.class);
  private final JobEntry config = new JobEntry(UID.of("JobRunner01"), JobType.TEST);
  private final JobScheduler runner = new JobScheduler(jobs, service, settings);

  @BeforeEach
  void setup() throws Exception {
    when(service.tryRun(config.id())).thenReturn(true);
    when(service.startRun(eq(config.id()), isNull(), any(Runnable.class))).thenReturn(progress);
    when(jobs.getJob(JobType.TEST)).thenReturn(job);
  }

  @Test
  void rejectedAdmissionDoesNotExecuteOrAttemptCompletion() {
    when(service.tryRun(config.id())).thenReturn(false);
    runner.runDueJob(config);
    verify(service).tryRun(config.id());
    verifyNoMoreInteractions(service);
    verifyNoInteractions(jobs, settings, job, progress);
  }

  @Test
  void successfulProgressOnlyAttemptsSuccessfulFinish() throws Exception {
    when(progress.isSuccessful()).thenReturn(true);
    runner.runDueJob(config);
    var order = inOrder(service, settings, job);
    order.verify(service).tryRun(config.id());
    order.verify(settings).clearCurrentSettings();
    order.verify(service).startRun(eq(config.id()), isNull(), any(Runnable.class));
    order.verify(job).execute(config, progress);
    order.verify(service).finishRunSuccess(config.id());
    verify(service, never()).finishRunFail(any(), any());
    verify(service, never()).finishRunCancel(any());
  }

  @Test
  void reportedFailureWithoutExceptionPrecedesFinalSuccessAttempt() {
    when(progress.isSuccessful()).thenReturn(false);
    runner.runDueJob(config);
    var order = inOrder(service);
    order.verify(service).finishRunFail(config.id(), null);
    order.verify(service).finishRunSuccess(config.id());
    verify(service, never()).finishRunCancel(any());
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void cancelledProgressDistinguishesUserCancellationFromAbort(boolean aborted) {
    when(progress.isCancelled()).thenReturn(true);
    when(progress.isAborted()).thenReturn(aborted);
    runner.runDueJob(config);
    var order = inOrder(service);
    if (aborted) {
      order.verify(service).finishRunFail(config.id(), null);
      verify(service, never()).finishRunCancel(any());
    } else {
      order.verify(service).finishRunCancel(config.id());
      verify(service, never()).finishRunFail(any(), any());
    }
    order.verify(service).finishRunSuccess(config.id());
  }

  @ParameterizedTest
  @ValueSource(booleans = {false, true})
  void cancellationExceptionUsesAbortStateAndStillAttemptsFinalFinish(boolean aborted) {
    var failure = new CancellationException("private cancellation detail");
    doThrow(failure).when(job).execute(config, progress);
    when(progress.isAborted()).thenReturn(aborted);
    assertDoesNotThrow(() -> runner.runDueJob(config));
    var order = inOrder(service);
    if (aborted) {
      order.verify(service).finishRunFail(config.id(), failure);
      verify(service, never()).finishRunCancel(any());
    } else {
      order.verify(service).finishRunCancel(config.id());
      verify(service, never()).finishRunFail(any(), any());
    }
    order.verify(service).finishRunSuccess(config.id());
    verify(progress, never()).failedProcess(any(Exception.class));
  }

  @Test
  void executionExceptionIsReportedBeforeFailureAndFinalFinish() {
    var failure = new IllegalStateException("private job detail");
    doThrow(failure).when(job).execute(config, progress);
    assertDoesNotThrow(() -> runner.runDueJob(config));
    var order = inOrder(progress, service);
    order.verify(progress).failedProcess(failure);
    order.verify(service).finishRunFail(config.id(), failure);
    order.verify(service).finishRunSuccess(config.id());
    verify(service, never()).finishRunCancel(any());
  }

  @Test
  void startRunExceptionDoesNotInventProgressButAttemptsFailureAndFinalFinish() throws Exception {
    var failure = new IllegalStateException("private authentication detail");
    when(service.startRun(eq(config.id()), isNull(), any(Runnable.class))).thenThrow(failure);
    assertDoesNotThrow(() -> runner.runDueJob(config));
    verifyNoInteractions(job, progress);
    var order = inOrder(service);
    order.verify(service).finishRunFail(config.id(), failure);
    order.verify(service).finishRunSuccess(config.id());
  }
}
