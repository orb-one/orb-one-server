package com.orbone.server.problemset.service;

import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.practice.entity.Practice;
import com.orbone.server.practice.repository.PracticeRepository;
import com.orbone.server.practice.service.PracticeAlreadyEndedException;
import com.orbone.server.practice.service.PracticeNotFoundException;
import com.orbone.server.practice.time.PracticeTime;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Checks draw permissions before any candidates are loaded. */
@Service
@Profile("db")
public class ProblemDrawAccessGuard {

  private final GroupMemberRepository groupMemberRepository;
  private final ProblemSetRepository problemSetRepository;
  private final PracticeRepository practiceRepository;

  public ProblemDrawAccessGuard(
      GroupMemberRepository groupMemberRepository,
      ProblemSetRepository problemSetRepository,
      PracticeRepository practiceRepository) {
    this.groupMemberRepository = groupMemberRepository;
    this.problemSetRepository = problemSetRepository;
    this.practiceRepository = practiceRepository;
  }

  @Transactional(readOnly = true)
  public void requireDrawAccess(
      UUID groupId, UUID problemSetId, UUID requesterId, UUID practiceId) {
    if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, requesterId)) {
      throw new ProblemSetForbiddenException("현재 그룹 멤버만 문제를 추첨할 수 있습니다.");
    }

    problemSetRepository
        .findById(problemSetId)
        .filter(problemSet -> groupId.equals(problemSet.getGroupId()))
        .orElseThrow(() -> new ProblemSetNotFoundException("문제집을 찾을 수 없습니다."));

    if (practiceId != null) {
      validateTargetPractice(groupId, practiceId);
    }
  }

  private void validateTargetPractice(UUID groupId, UUID practiceId) {
    Practice practice =
        practiceRepository
            .findById(practiceId)
            .filter(candidate -> groupId.equals(candidate.getGroupId()))
            .orElseThrow(() -> new PracticeNotFoundException("연습을 찾을 수 없습니다."));
    if (practice.isEndedAt(PracticeTime.nowUtc())) {
      throw new PracticeAlreadyEndedException("종료된 연습은 추첨 대상으로 지정할 수 없습니다.");
    }
  }
}
