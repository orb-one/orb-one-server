package com.orbone.server.practice.repository;

import com.orbone.server.practice.entity.PracticeItem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticeItemRepository extends JpaRepository<PracticeItem, UUID> {

  List<PracticeItem> findAllByPracticeId(UUID practiceId);

  /** 연습 삭제 전에 연결된 문제 항목을 먼저 제거한다. */
  void deleteAllByPracticeId(UUID practiceId);

  /** 문제 등록 시, 이미 등록된 문제인지 확인해서 중복 저장을 피하기 위한 메서드 */
  boolean existsByPracticeIdAndProblemId(UUID practiceId, UUID problemId);

  Optional<PracticeItem> findByPracticeIdAndProblemId(UUID practiceId, UUID problemId);

  long countByPracticeId(UUID practiceId);
}
