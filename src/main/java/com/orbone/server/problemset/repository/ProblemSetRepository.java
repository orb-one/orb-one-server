package com.orbone.server.problemset.repository;

import com.orbone.server.problemset.entity.ProblemSet;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemSetRepository extends JpaRepository<ProblemSet, UUID> {

  /** 특정 그룹에 속한 문제집 목록 조회 */
  List<ProblemSet> findAllByGroupId(UUID groupId);

  Page<ProblemSet> findAllByGroupId(UUID groupId, Pageable pageable);
}
