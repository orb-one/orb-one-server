package com.orbone.server.solution.service;

import com.orbone.server.solution.repository.ProblemSolutionRepository;
import java.time.LocalDateTime;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 5분 복구 유예가 끝난 삭제 예약 풀이를 물리 삭제한다. */
@Service
@Profile("db")
public class SolutionDeletionCleanupService {

  private static final int RESTORE_GRACE_MINUTES = 5;

  private final ProblemSolutionRepository problemSolutionRepository;

  public SolutionDeletionCleanupService(ProblemSolutionRepository problemSolutionRepository) {
    this.problemSolutionRepository = problemSolutionRepository;
  }

  @Scheduled(fixedDelay = 30_000)
  @Transactional
  public void deleteExpiredSolutions() {
    problemSolutionRepository.deleteAllScheduledBefore(
        LocalDateTime.now().minusMinutes(RESTORE_GRACE_MINUTES));
  }
}
