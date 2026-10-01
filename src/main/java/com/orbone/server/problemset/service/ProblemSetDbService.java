package com.orbone.server.problemset.service;

import com.orbone.server.common.dto.PageResponse;
import com.orbone.server.group.GroupRole;
import com.orbone.server.group.entity.GroupMember;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.problem.dto.ProblemRequest;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.DuplicateProblemInRequestException;
import com.orbone.server.problem.service.ProblemCatalogService;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsResponse;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateResponse;
import com.orbone.server.problemset.dto.ProblemSetDetailResponse;
import com.orbone.server.problemset.dto.ProblemSetNamePatchRequest;
import com.orbone.server.problemset.dto.ProblemSetProblemsPatchRequest;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemRequest;
import com.orbone.server.problemset.dto.ProblemSetReplaceProblemResponse;
import com.orbone.server.problemset.dto.ProblemSetSummaryResponse;
import com.orbone.server.problemset.dto.ProblemSetUpdateRequest;
import com.orbone.server.problemset.dto.ProblemSetUpdateResponse;
import com.orbone.server.problemset.entity.ProblemSet;
import com.orbone.server.problemset.entity.ProblemSetItem;
import com.orbone.server.problemset.repository.ProblemSetItemRepository;
import com.orbone.server.problemset.repository.ProblemSetRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** db profile에서 사용하는 ProblemSet 서비스의 실제 구현체. problem_set / problem_set_item 테이블을 직접 조회/저장한다. */
@Service
@Profile("db")
public class ProblemSetDbService implements ProblemSetService {

  private final ProblemSetRepository problemSetRepository;
  private final ProblemSetItemRepository problemSetItemRepository;
  private final ProblemCatalogService problemCatalogService;
  private final GroupMemberRepository groupMemberRepository;

  public ProblemSetDbService(
      ProblemSetRepository problemSetRepository,
      ProblemSetItemRepository problemSetItemRepository,
      ProblemCatalogService problemCatalogService,
      GroupMemberRepository groupMemberRepository) {
    this.problemSetRepository = problemSetRepository;
    this.problemSetItemRepository = problemSetItemRepository;
    this.problemCatalogService = problemCatalogService;
    this.groupMemberRepository = groupMemberRepository;
  }

  @Override
  @Transactional
  public ProblemSetCreateResponse createProblemSet(
      UUID groupId, UUID creatorId, ProblemSetCreateRequest request) {
    validateGroupMember(groupId, creatorId);

    ProblemSet problemSet = new ProblemSet(groupId, request.name(), creatorId);
    problemSetRepository.save(problemSet);

    List<ProblemResponse> problems = resolveProblems(request.problems(), request.problemIds());
    saveProblemItems(problemSet.getId(), problems);

    return new ProblemSetCreateResponse(
        problemSet.getId(),
        problemSet.getGroupId(),
        problemSet.getName(),
        problems,
        problemSet.getCreatedBy(),
        problemSet.getCreatedAt());
  }

  @Override
  @Transactional
  public ProblemSetUpdateResponse updateProblemSet(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetUpdateRequest request) {
    ProblemSet problemSet = findAndValidateGroup(problemSetId, groupId);
    validateGroupMember(problemSet.getGroupId(), requesterId);

    problemSet.updateName(request.name());

    problemSetItemRepository.deleteAllByProblemSetId(problemSetId);
    List<ProblemResponse> problems = resolveProblems(request.problems());
    saveProblemItems(problemSetId, problems);

    return new ProblemSetUpdateResponse(
        problemSet.getId(),
        problemSet.getGroupId(),
        problemSet.getName(),
        problems,
        problemSet.getUpdatedAt());
  }

  @Override
  @Transactional
  public void updateProblemSetName(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetNamePatchRequest request) {
    ProblemSet problemSet = findAndValidateGroup(problemSetId, groupId);
    validateGroupMember(problemSet.getGroupId(), requesterId);
    problemSet.updateName(request.name());
  }

  @Override
  @Transactional
  public void patchProblems(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetProblemsPatchRequest request) {
    ProblemSet problemSet = findAndValidateGroup(problemSetId, groupId);
    validateGroupMember(problemSet.getGroupId(), requesterId);

    List<UUID> addProblemIds = safe(request.addProblemIds());
    List<UUID> removeProblemIds = safe(request.removeProblemIds());
    List<ProblemSetProblemsPatchRequest.Replacement> replacements = safe(request.replacements());

    Map<UUID, ProblemSetItem> currentItems =
        problemSetItemRepository.findAllByProblemSetId(problemSetId).stream()
            .collect(Collectors.toMap(ProblemSetItem::getProblemId, Function.identity()));

    List<UUID> targetProblemIds =
        java.util.stream.Stream.concat(
                addProblemIds.stream(),
                replacements.stream()
                    .map(ProblemSetProblemsPatchRequest.Replacement::replacementProblemId))
            .toList();
    if (!targetProblemIds.isEmpty()) {
      problemCatalogService.findAll(targetProblemIds);
    }

    List<ProblemSetItem> itemsToRemove =
        removeProblemIds.stream().map(id -> requireProblemItem(currentItems, id)).toList();
    Map<ProblemSetItem, UUID> replacementIdsByItem =
        replacements.stream()
            .collect(
                Collectors.toMap(
                    replacement -> requireProblemItem(currentItems, replacement.problemId()),
                    ProblemSetProblemsPatchRequest.Replacement::replacementProblemId));

    targetProblemIds.forEach(
        targetProblemId -> {
          if (currentItems.containsKey(targetProblemId)) {
            throw new ProblemAlreadyInSetException(
                "추가하거나 교체할 문제가 이미 문제집에 포함되어 있습니다. problemId=" + targetProblemId);
          }
        });

    problemSetItemRepository.deleteAll(itemsToRemove);
    replacementIdsByItem.forEach(
        (item, replacementProblemId) -> {
          item.replaceProblemId(replacementProblemId);
          problemSetItemRepository.save(item);
        });
    addProblemIds.forEach(
        problemId -> problemSetItemRepository.save(new ProblemSetItem(problemSetId, problemId)));
  }

  @Override
  @Transactional
  public ProblemSetAddProblemsResponse addProblems(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetAddProblemsRequest request) {
    ProblemSet problemSet = findAndValidateGroup(problemSetId, groupId);
    validateGroupMember(problemSet.getGroupId(), requesterId);

    // 요청받은 문제 id 중, 이미 문제집에 들어있는 것이 하나라도 있으면 요청 전체를 거부한다.
    List<ProblemResponse> requestedProblems =
        resolveProblems(request.problems(), request.problemIds());
    if (hasDuplicateProblemIds(requestedProblems)) {
      throw new DuplicateProblemInRequestException("요청 안에 같은 문제가 중복으로 들어있습니다.");
    }
    List<ProblemResponse> alreadyExisting =
        requestedProblems.stream()
            .filter(
                problem ->
                    problemSetItemRepository.existsByProblemSetIdAndProblemId(
                        problemSetId, problem.problemId()))
            .collect(Collectors.toList());

    if (!alreadyExisting.isEmpty()) {
      throw new ProblemAlreadyInSetException("이미 문제집에 포함된 문제가 있습니다: " + alreadyExisting);
    }

    saveProblemItems(problemSetId, requestedProblems);

    List<UUID> allProblemIds =
        problemSetItemRepository.findAllByProblemSetId(problemSetId).stream()
            .map(ProblemSetItem::getProblemId)
            .toList();
    List<ProblemResponse> allProblems = problemCatalogService.findAll(allProblemIds);

    return new ProblemSetAddProblemsResponse(
        problemSet.getId(), problemSet.getGroupId(), allProblems, problemSet.getUpdatedAt());
  }

  @Override
  @Transactional
  public ProblemSetReplaceProblemResponse replaceProblem(
      UUID groupId,
      UUID problemSetId,
      UUID currentProblemId,
      UUID requesterId,
      ProblemSetReplaceProblemRequest request) {
    findAndValidateGroup(problemSetId, groupId);
    validateGroupMember(groupId, requesterId);

    ProblemSetItem item = findProblemItem(problemSetId, currentProblemId);
    ProblemResponse replacement = problemCatalogService.getProblem(request.replacementProblemId());

    if (currentProblemId.equals(request.replacementProblemId())) {
      return new ProblemSetReplaceProblemResponse(
          problemSetId, groupId, currentProblemId, replacement, item.getUpdatedAt());
    }

    if (problemSetItemRepository.existsByProblemSetIdAndProblemId(
        problemSetId, request.replacementProblemId())) {
      throw new ProblemAlreadyInSetException("교체할 문제가 이미 문제집에 포함되어 있습니다.");
    }

    item.replaceProblemId(request.replacementProblemId());
    ProblemSetItem updatedItem = problemSetItemRepository.saveAndFlush(item);
    return new ProblemSetReplaceProblemResponse(
        problemSetId, groupId, currentProblemId, replacement, updatedItem.getUpdatedAt());
  }

  @Override
  @Transactional
  public void removeProblem(UUID groupId, UUID problemSetId, UUID problemId, UUID requesterId) {
    findAndValidateGroup(problemSetId, groupId);
    validateGroupMember(groupId, requesterId);
    problemSetItemRepository.delete(findProblemItem(problemSetId, problemId));
  }

  @Override
  @Transactional
  public void deleteProblemSet(UUID groupId, UUID problemSetId, UUID requesterId) {
    ProblemSet problemSet = findAndValidateGroup(problemSetId, groupId);
    validateDeletePermission(problemSet, requesterId);

    problemSetItemRepository.deleteAllByProblemSetId(problemSetId);
    problemSetRepository.delete(problemSet);
  }

  @Override
  public List<ProblemSetSummaryResponse> getProblemSets(UUID groupId, UUID viewerId) {
    validateGroupMember(groupId, viewerId);
    return problemSetRepository.findAllByGroupId(groupId).stream()
        .map(
            problemSet ->
                new ProblemSetSummaryResponse(
                    problemSet.getId(),
                    problemSet.getName(),
                    (int) problemSetItemRepository.countByProblemSetId(problemSet.getId()),
                    problemSet.getCreatedBy(),
                    problemSet.getCreatedAt()))
        .toList();
  }

  @Override
  public PageResponse<ProblemSetSummaryResponse> getProblemSets(
      UUID groupId, UUID viewerId, int page, int size) {
    validateGroupMember(groupId, viewerId);

    Page<ProblemSet> problemSets =
        problemSetRepository.findAllByGroupId(
            groupId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
    return PageResponse.from(
        problemSets.map(
            problemSet ->
                new ProblemSetSummaryResponse(
                    problemSet.getId(),
                    problemSet.getName(),
                    (int) problemSetItemRepository.countByProblemSetId(problemSet.getId()),
                    problemSet.getCreatedBy(),
                    problemSet.getCreatedAt())));
  }

  @Override
  public ProblemSetDetailResponse getProblemSetDetail(
      UUID groupId, UUID problemSetId, UUID viewerId) {
    ProblemSet problemSet = findAndValidateGroup(problemSetId, groupId);
    validateGroupMember(groupId, viewerId);
    List<UUID> problemIds =
        problemSetItemRepository.findAllByProblemSetId(problemSetId).stream()
            .map(ProblemSetItem::getProblemId)
            .toList();
    return new ProblemSetDetailResponse(
        problemSet.getId(),
        problemSet.getGroupId(),
        problemSet.getName(),
        problemCatalogService.findAll(problemIds),
        problemSet.getCreatedBy(),
        problemSet.getCreatedAt(),
        problemSet.getUpdatedAt());
  }

  @Override
  public ProblemSetDetailResponse getProblemSetDetail(
      UUID groupId, UUID problemSetId, UUID viewerId, int page, int size) {
    ProblemSet problemSet = findAndValidateGroup(problemSetId, groupId);
    validateGroupMember(groupId, viewerId);

    Page<ProblemSetItem> problemItems =
        problemSetItemRepository.findAllByProblemSetId(
            problemSetId,
            PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt", "id")));
    List<UUID> problemIds =
        problemItems.getContent().stream().map(ProblemSetItem::getProblemId).toList();
    List<ProblemResponse> problems = problemCatalogService.findAll(problemIds);

    return new ProblemSetDetailResponse(
        problemSet.getId(),
        problemSet.getGroupId(),
        problemSet.getName(),
        problems,
        problemItems.getNumber(),
        problemItems.getSize(),
        problemItems.getTotalElements(),
        problemItems.hasNext(),
        problemSet.getCreatedBy(),
        problemSet.getCreatedAt(),
        problemSet.getUpdatedAt());
  }

  private List<ProblemResponse> resolveProblems(List<ProblemRequest> requests) {
    return requests.stream().map(problemCatalogService::resolveOrCreate).toList();
  }

  private List<ProblemResponse> resolveProblems(
      List<ProblemRequest> requests, List<UUID> problemIds) {
    List<ProblemResponse> referencedProblems =
        problemIds == null || problemIds.isEmpty()
            ? List.of()
            : problemCatalogService.findAll(problemIds);
    List<ProblemResponse> legacyProblems =
        requests == null || requests.isEmpty() ? List.of() : resolveProblems(requests);
    return java.util.stream.Stream.concat(legacyProblems.stream(), referencedProblems.stream())
        .toList();
  }

  private void saveProblemItems(UUID problemSetId, List<ProblemResponse> problems) {
    problems.forEach(
        problem ->
            problemSetItemRepository.save(new ProblemSetItem(problemSetId, problem.problemId())));
  }

  private boolean hasDuplicateProblemIds(List<ProblemResponse> problems) {
    return problems.stream().map(ProblemResponse::problemId).distinct().count() != problems.size();
  }

  private ProblemSetItem findProblemItem(UUID problemSetId, UUID problemId) {
    return problemSetItemRepository
        .findByProblemSetIdAndProblemId(problemSetId, problemId)
        .orElseThrow(
            () -> new ProblemNotInSetException("문제집에 포함된 문제를 찾을 수 없습니다. problemId=" + problemId));
  }

  private ProblemSetItem requireProblemItem(
      Map<UUID, ProblemSetItem> currentItems, UUID problemId) {
    ProblemSetItem item = currentItems.get(problemId);
    if (item == null) {
      throw new ProblemNotInSetException("문제집에 포함된 문제를 찾을 수 없습니다. problemId=" + problemId);
    }
    return item;
  }

  private static <T> List<T> safe(List<T> values) {
    return values == null ? List.of() : values;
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

  /** 수정·문제 추가 요청자는 현재 그룹 멤버여야 한다. */
  private void validateGroupMember(UUID groupId, UUID requesterId) {
    findCurrentMembership(groupId, requesterId);
  }

  /** 삭제 요청자는 현재 그룹 멤버이면서 문제집 생성자이거나 그룹 OWNER여야 한다. */
  private void validateDeletePermission(ProblemSet problemSet, UUID requesterId) {
    GroupMember requesterMembership = findCurrentMembership(problemSet.getGroupId(), requesterId);

    boolean isCreator = problemSet.getCreatedBy().equals(requesterId);
    boolean isGroupOwner = requesterMembership.getRole() == GroupRole.OWNER;
    if (!isCreator && !isGroupOwner) {
      throw new ProblemSetForbiddenException("문제집 생성자 또는 그룹 소유자만 삭제할 수 있습니다.");
    }
  }

  private GroupMember findCurrentMembership(UUID groupId, UUID requesterId) {
    GroupMember requesterMembership =
        groupMemberRepository
            .findByGroupIdAndUserId(groupId, requesterId)
            .orElseThrow(() -> new ProblemSetForbiddenException("현재 그룹 멤버만 문제집을 관리할 수 있습니다."));
    return requesterMembership;
  }
}
