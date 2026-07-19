package com.orbone.server.problemset.service;

import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsResponse;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateResponse;
import com.orbone.server.problemset.dto.ProblemSetUpdateRequest;
import com.orbone.server.problemset.dto.ProblemSetUpdateResponse;
import com.orbone.server.problemset.entity.ProblemSet;
import com.orbone.server.problemset.entity.ProblemSetItem;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * db profile에서 사용하는 ProblemSet 서비스의 실제 구현체.
 * problem_set / problem_set_item 테이블을 직접 조회/저장한다.
 */
@Service
@Profile("db")
public class ProblemSetDbService implements ProblemSetService {

  private final ProblemSetRepository problemSetRepository;
  private final ProblemSetItemRepository problemSetItemRepository;

  public ProblemSetDbService(
      ProblemSetRepository problemSetRepository,
      ProblemSetItemRepository problemSetItemRepository) {
    this.problemSetRepository = problemSetRepository;
    this.problemSetItemRepository = problemSetItemRepository;
  }

  @Override
  @Transactional
  public ProblemSetCreateResponse createProblemSet(UUID groupId, ProblemSetCreateRequest request) {
    ProblemSet problemSet = new ProblemSet(groupId, request.name(), request.creatorId());
    problemSetRepository.save(problemSet);

    request
        .problemIds()
        .forEach(
            problemId ->
                problemSetItemRepository.save(new ProblemSetItem(problemSet.getId(), problemId)));

    return new ProblemSetCreateResponse(
        problemSet.getId(),
        problemSet.getGroupId(),
        problemSet.getName(),
        request.problemIds(),
        problemSet.getCreatedBy(),
        problemSet.getCreatedAt());
  }

  @Override
  @Transactional
  public ProblemSetUpdateResponse updateProblemSet(
      UUID groupId, UUID problemSetId, ProblemSetUpdateRequest request) {
    ProblemSet problemSet = findAndValidateGroup(problemSetId, groupId);
    validateOwner(problemSet, request.requesterId());

    problemSet.updateName(request.name());

    problemSetItemRepository.deleteAllByProblemSetId(problemSetId);
    request
        .problemIds()
        .forEach(
            problemId ->
                problemSetItemRepository.save(new ProblemSetItem(problemSetId, problemId)));

    return new ProblemSetUpdateResponse(
        problemSet.getId(),
        problemSet.getGroupId(),
        problemSet.getName(),
        request.problemIds(),
        problemSet.getUpdatedAt());
  }

  @Override
  @Transactional
  public ProblemSetAddProblemsResponse addProblems(
      UUID groupId, UUID problemSetId, ProblemSetAddProblemsRequest request) {
    ProblemSet problemSet = findAndValidateGroup(problemSetId, groupId);
    validateOwner(problemSet, request.requesterId());

    // 요청받은 문제 id 중, 이미 문제집에 들어있는 것이 하나라도 있으면 요청 전체를 거부한다.
    List<UUID> alreadyExisting =
        request.problemIds().stream()
            .filter(
                problemId ->
                    problemSetItemRepository.existsByProblemSetIdAndProblemId(
                        problemSetId, problemId))
            .collect(Collectors.toList());

    if (!alreadyExisting.isEmpty()) {
      throw new ProblemAlreadyInSetException("이미 문제집에 포함된 문제가 있습니다: " + alreadyExisting);
    }

    request
        .problemIds()
        .forEach(
            problemId ->
                problemSetItemRepository.save(new ProblemSetItem(problemSetId, problemId)));

    List<UUID> allProblemIds =
        problemSetItemRepository.findAllByProblemSetId(problemSetId).stream()
            .map(ProblemSetItem::getProblemId)
            .toList();

    return new ProblemSetAddProblemsResponse(
        problemSet.getId(), problemSet.getGroupId(), allProblemIds, problemSet.getUpdatedAt());
  }

  /** problemSetId로 조회하고, 그 문제집이 groupId에 속하는지 확인한다. */
  private ProblemSet findAndValidateGroup(UUID problemSetId, UUID groupId) {
    ProblemSet problemSet =
        problemSetRepository
            .findById(problemSetId)
            .orElseThrow(
                () ->
                    new ProblemSetNotFoundException(
                        "문제집을 찾을 수 없습니다. problemSetId=" + problemSetId));

    if (!problemSet.getGroupId().equals(groupId)) {
      throw new ProblemSetNotFoundException("해당 그룹에 속한 문제집이 아닙니다. groupId=" + groupId);
    }
    return problemSet;
  }

  /** 요청자가 문제집 생성자 본인인지 확인한다. */
  private void validateOwner(ProblemSet problemSet, UUID requesterId) {
    if (!problemSet.getCreatedBy().equals(requesterId)) {
      throw new ProblemSetForbiddenException("문제집을 생성한 사용자만 수정/추가할 수 있습니다.");
    }
  }
}
