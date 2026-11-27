package com.orbone.server.problemset.repository;

import com.orbone.server.problem.ProblemProvider;
import com.orbone.server.problemset.entity.ProblemSetItem;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProblemSetItemRepository extends JpaRepository<ProblemSetItem, UUID> {

  List<ProblemSetItem> findAllByProblemSetId(UUID problemSetId);

  Page<ProblemSetItem> findAllByProblemSetId(UUID problemSetId, Pageable pageable);

  @Query(
      """
      select item.problemId
      from ProblemSetItem item, Problem problem
      where item.problemSetId = :problemSetId
        and problem.id = item.problemId
        and (:provider is null or problem.provider = :provider)
        and (:difficulty is null or lower(problem.difficulty) = lower(:difficulty))
        and (:practiceId is null or not exists (
          select 1 from PracticeItem practiceItem
          where practiceItem.practiceId = :practiceId and practiceItem.problemId = item.problemId
        ))
      """)
  List<UUID> findDrawCandidateIds(
      @Param("problemSetId") UUID problemSetId,
      @Param("provider") ProblemProvider provider,
      @Param("difficulty") String difficulty,
      @Param("practiceId") UUID practiceId);

  /** 문제집 수정 시 "기존 문제 목록 삭제 후 새로 저장" 방식(전체 교체)으로 처리하기 위한 메서드 */
  void deleteAllByProblemSetId(UUID problemSetId);

  /** 문제 추가 시, 이미 등록된 문제인지 확인해서 중복 저장을 피하기 위한 메서드 */
  boolean existsByProblemSetIdAndProblemId(UUID problemSetId, UUID problemId);

  Optional<ProblemSetItem> findByProblemSetIdAndProblemId(UUID problemSetId, UUID problemId);

  /** 문제집 목록 조회 시 문제집별 문제 개수(problemCount)를 세기 위한 메서드 */
  long countByProblemSetId(UUID problemSetId);
}
