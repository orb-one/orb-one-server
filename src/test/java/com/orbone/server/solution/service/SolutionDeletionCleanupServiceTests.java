package com.orbone.server.solution.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.orbone.server.solution.repository.ProblemSolutionRepository;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SolutionDeletionCleanupServiceTests {

  @Test
  void deletesSolutionsWhoseRestoreGracePeriodHasExpired() {
    ProblemSolutionRepository problemSolutionRepository = mock(ProblemSolutionRepository.class);
    SolutionDeletionCleanupService cleanupService =
        new SolutionDeletionCleanupService(problemSolutionRepository);
    LocalDateTime beforeCleanup = LocalDateTime.now().minusMinutes(5);

    cleanupService.deleteExpiredSolutions();

    ArgumentCaptor<LocalDateTime> thresholdCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
    verify(problemSolutionRepository).deleteAllScheduledBefore(thresholdCaptor.capture());
    assertThat(thresholdCaptor.getValue()).isAfterOrEqualTo(beforeCleanup);
    assertThat(thresholdCaptor.getValue()).isBeforeOrEqualTo(LocalDateTime.now().minusMinutes(5));
  }
}
