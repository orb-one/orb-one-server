package com.orbone.server.practice.repository;

import com.orbone.server.practice.entity.PracticeItem;
import com.orbone.server.problem.ProblemProvider;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticeItemRepository extends JpaRepository<PracticeItem, UUID> {

  List<PracticeItem> findAllByPracticeId(UUID practiceId);

  /** 문제 등록 시, 이미 등록된 문제인지 확인해서 중복 저장을 피하기 위한 메서드 */
  boolean existsByPracticeIdAndProviderAndProblemId(
      UUID practiceId, ProblemProvider provider, String problemId);
}
