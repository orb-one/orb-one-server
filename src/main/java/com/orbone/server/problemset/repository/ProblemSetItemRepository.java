package com.orbone.server.problemset.repository;

import com.orbone.server.problemset.entity.ProblemSetItem;
import com.orbone.server.problem.ProblemProvider;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemSetItemRepository extends JpaRepository<ProblemSetItem, UUID> {

  List<ProblemSetItem> findAllByProblemSetId(UUID problemSetId);

  /** 문제집 수정 시 "기존 문제 목록 삭제 후 새로 저장" 방식(전체 교체)으로 처리하기 위한 메서드 */
  void deleteAllByProblemSetId(UUID problemSetId);

  /** 문제 추가 시, 이미 등록된 문제인지 확인해서 중복 저장을 피하기 위한 메서드 */
  boolean existsByProblemSetIdAndProviderAndProblemId(
      UUID problemSetId, ProblemProvider provider, String problemId);
}
