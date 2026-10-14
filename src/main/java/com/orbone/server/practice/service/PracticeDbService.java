package com.orbone.server.practice.service;

import com.orbone.server.group.GroupRole;
import com.orbone.server.group.entity.GroupMember;
import com.orbone.server.group.repository.GroupMemberRepository;
import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeAddProblemsResponse;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.dto.PracticeCreateResponse;
import com.orbone.server.practice.dto.PracticeDetailResponse;
import com.orbone.server.practice.dto.PracticeSummaryResponse;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import com.orbone.server.practice.dto.PracticeUpdateResponse;
import com.orbone.server.practice.entity.Practice;
import com.orbone.server.practice.entity.PracticeItem;
import com.orbone.server.practice.repository.PracticeItemRepository;
import com.orbone.server.practice.repository.PracticeRepository;
import com.orbone.server.practice.time.PracticeTime;
import com.orbone.server.problem.dto.ProblemResponse;
import com.orbone.server.problem.service.DuplicateProblemInRequestException;
import com.orbone.server.problem.service.ProblemCatalogService;
import com.orbone.server.problem.service.ProblemReferenceResolver;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * db profile에서 사용하는 Practice 서비스의 실제 구현체.
 * practice / practice_item 테이블을 직접 조회/저장한다.
 */
@Service
@Profile("db")
public class PracticeDbService implements PracticeService {

  private final PracticeRepository practiceRepository;
  private final PracticeItemRepository practiceItemRepository;
  private final ProblemCatalogService problemCatalogService;
  private final ProblemReferenceResolver problemReferenceResolver;
  private final GroupMemberRepository groupMemberRepository;

  public PracticeDbService(
      PracticeRepository practiceRepository,
      PracticeItemRepository practiceItemRepository,
      ProblemCatalogService problemCatalogService,
      ProblemReferenceResolver problemReferenceResolver,
      GroupMemberRepository groupMemberRepository) {
    this.practiceRepository = practiceRepository;
    this.practiceItemRepository = practiceItemRepository;
    this.problemCatalogService = problemCatalogService;
    this.problemReferenceResolver = problemReferenceResolver;
    this.groupMemberRepository = groupMemberRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public List<PracticeSummaryResponse> getPractices(UUID groupId, UUID requesterId) {
    validateGroupMember(groupId, requesterId);

    return practiceRepository.findAllByGroupIdOrderByStartDateDesc(groupId).stream()
        .map(this::toSummaryResponse)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public PracticeDetailResponse getPractice(UUID groupId, UUID practiceId, UUID requesterId) {
    Practice practice = findAndValidateGroup(practiceId, groupId);
    validateGroupMember(groupId, requesterId);

    List<ProblemResponse> problems =
        problemCatalogService.findAll(
            practiceItemRepository.findAllByPracticeId(practiceId).stream()
                .map(PracticeItem::getProblemId)
                .toList());

    return new PracticeDetailResponse(
        practice.getId(),
        practice.getGroupId(),
        practice.getName(),
        PracticeTime.utcToInstant(practice.getStartDate()),
        PracticeTime.utcToInstant(practice.getEndDate()),
        problems,
        practice.getCreatedBy(),
        PracticeTime.utcToInstant(practice.getCreatedAt()),
        PracticeTime.utcToInstant(practice.getUpdatedAt()));
  }

  @Override
  @Transactional
  public PracticeCreateResponse createPractice(
      UUID groupId, UUID creatorId, PracticeCreateRequest request) {
    validateGroupMember(groupId, creatorId);
    validateEndDateNotInPast(request.endDate());

    Practice practice =
        new Practice(groupId, request.title(), request.startDate(), request.endDate(), creatorId);
    practiceRepository.save(practice);

    List<ProblemResponse> problems =
        problemReferenceResolver.resolveExisting(request.problems(), request.problemIds());
    saveProblemItems(practice.getId(), problems);

    return new PracticeCreateResponse(
        practice.getId(),
        practice.getGroupId(),
        practice.getName(),
        PracticeTime.utcToInstant(practice.getStartDate()),
        PracticeTime.utcToInstant(practice.getEndDate()),
        problems,
        practice.getCreatedBy(),
        PracticeTime.utcToInstant(practice.getCreatedAt()));
  }

  @Override
  @Transactional
  public PracticeUpdateResponse updatePractice(
      UUID groupId, UUID practiceId, UUID requesterId, PracticeUpdateRequest request) {
    Practice practice = findAndValidateGroup(practiceId, groupId);
    validateGroupMember(practice.getGroupId(), requesterId);

    // 이미 종료된 연습은 이름/기간 수정 자체를 막는다.
    if (practice.isEndedAt(PracticeTime.nowUtc())) {
      throw new PracticeAlreadyEndedException("종료된 연습은 수정할 수 없습니다. practiceId=" + practiceId);
    }

    validateEndDateNotInPast(request.endDate());

    practice.updateInfo(request.title(), request.startDate(), request.endDate());

    return new PracticeUpdateResponse(
        practice.getId(),
        practice.getGroupId(),
        practice.getName(),
        PracticeTime.utcToInstant(practice.getStartDate()),
        PracticeTime.utcToInstant(practice.getEndDate()),
        PracticeTime.utcToInstant(practice.getUpdatedAt()));
  }

  @Override
  @Transactional
  public PracticeAddProblemsResponse addProblems(
      UUID groupId, UUID practiceId, UUID requesterId, PracticeAddProblemsRequest request) {
    Practice practice = findAndValidateGroup(practiceId, groupId);
    validateGroupMember(practice.getGroupId(), requesterId);

    // 종료된 연습에는 문제 등록(및 조회)이 불가능하다.
    if (practice.isEndedAt(PracticeTime.nowUtc())) {
      throw new PracticeAlreadyEndedException("종료된 연습에는 문제를 등록할 수 없습니다. practiceId=" + practiceId);
    }

    // 요청받은 문제 id 중 하나라도 이미 등록되어 있으면 요청 전체를 거부한다.
    List<ProblemResponse> requestedProblems =
        problemReferenceResolver.resolveExisting(request.problems(), request.problemIds());
    if (hasDuplicateProblemIds(requestedProblems)) {
      throw new DuplicateProblemInRequestException("요청 안에 같은 문제가 중복으로 들어있습니다.");
    }
    List<ProblemResponse> alreadyExisting =
        requestedProblems.stream()
            .filter(
                problem ->
                    practiceItemRepository.existsByPracticeIdAndProblemId(
                        practiceId, problem.problemId()))
            .collect(Collectors.toList());

    if (!alreadyExisting.isEmpty()) {
      throw new ProblemAlreadyInPracticeException("이미 연습에 포함된 문제가 있습니다: " + alreadyExisting);
    }

    saveProblemItems(practiceId, requestedProblems);

    List<UUID> allProblemIds =
        practiceItemRepository.findAllByPracticeId(practiceId).stream()
            .map(PracticeItem::getProblemId)
            .toList();
    List<ProblemResponse> allProblems = problemCatalogService.findAll(allProblemIds);

    return new PracticeAddProblemsResponse(
        practice.getId(),
        practice.getGroupId(),
        allProblems,
        PracticeTime.utcToInstant(practice.getUpdatedAt()));
  }

  @Override
  @Transactional
  public void removeProblem(UUID groupId, UUID practiceId, UUID problemId, UUID requesterId) {
    Practice practice = findAndValidateGroup(practiceId, groupId);
    validateGroupMember(practice.getGroupId(), requesterId);

    if (practice.isEndedAt(PracticeTime.nowUtc())) {
      throw new PracticeAlreadyEndedException("종료된 연습에서는 문제를 제거할 수 없습니다. practiceId=" + practiceId);
    }

    PracticeItem practiceItem =
        practiceItemRepository
            .findByPracticeIdAndProblemId(practiceId, problemId)
            .orElseThrow(
                () ->
                    new ProblemNotInPracticeException(
                        "연습에 포함된 문제를 찾을 수 없습니다. problemId=" + problemId));

    if (practiceItemRepository.countByPracticeId(practiceId) <= 1) {
      throw new PracticeMinimumProblemRequiredException("연습에는 최소 1개의 문제가 필요합니다.");
    }

    practiceItemRepository.delete(practiceItem);
  }

  @Override
  @Transactional
  public void deletePractice(UUID groupId, UUID practiceId, UUID requesterId) {
    Practice practice = findAndValidateGroup(practiceId, groupId);
    validateDeletePermission(practice, requesterId);

    practiceItemRepository.deleteAllByPracticeId(practiceId);
    practiceRepository.delete(practice);
  }

  private PracticeSummaryResponse toSummaryResponse(Practice practice) {
    return new PracticeSummaryResponse(
        practice.getId(),
        practice.getGroupId(),
        practice.getName(),
        PracticeTime.utcToInstant(practice.getStartDate()),
        PracticeTime.utcToInstant(practice.getEndDate()),
        practice.getCreatedBy(),
        PracticeTime.utcToInstant(practice.getCreatedAt()),
        PracticeTime.utcToInstant(practice.getUpdatedAt()));
  }

  private void saveProblemItems(UUID practiceId, List<ProblemResponse> problems) {
    problems.forEach(
        problem -> practiceItemRepository.save(new PracticeItem(practiceId, problem.problemId())));
  }

  private boolean hasDuplicateProblemIds(List<ProblemResponse> problems) {
    return problems.stream().map(ProblemResponse::problemId).distinct().count() != problems.size();
  }

  /** practiceId로 조회하고, 그 연습이 groupId에 속하는지 확인한다. */
  private Practice findAndValidateGroup(UUID practiceId, UUID groupId) {
    Practice practice =
        practiceRepository
            .findById(practiceId)
            .orElseThrow(
                () -> new PracticeNotFoundException("연습을 찾을 수 없습니다. practiceId=" + practiceId));

    if (!practice.getGroupId().equals(groupId)) {
      throw new PracticeNotFoundException("해당 그룹에 속한 연습이 아닙니다. groupId=" + groupId);
    }
    return practice;
  }

  /** 수정·문제 추가 요청자는 현재 그룹 멤버여야 한다. */
  private void validateGroupMember(UUID groupId, UUID requesterId) {
    findCurrentMembership(groupId, requesterId);
  }

  /** 삭제 요청자는 현재 그룹 멤버이면서 연습 생성자이거나 그룹 OWNER여야 한다. */
  private void validateDeletePermission(Practice practice, UUID requesterId) {
    GroupMember requesterMembership = findCurrentMembership(practice.getGroupId(), requesterId);

    boolean isCreator = practice.getCreatedBy().equals(requesterId);
    boolean isGroupOwner = requesterMembership.getRole() == GroupRole.OWNER;
    if (!isCreator && !isGroupOwner) {
      throw new PracticeForbiddenException("연습 생성자 또는 그룹 소유자만 삭제할 수 있습니다.");
    }
  }

  private GroupMember findCurrentMembership(UUID groupId, UUID requesterId) {
    GroupMember requesterMembership =
        groupMemberRepository
            .findByGroupIdAndUserId(groupId, requesterId)
            .orElseThrow(() -> new PracticeForbiddenException("현재 그룹 멤버만 연습을 관리할 수 있습니다."));
    return requesterMembership;
  }

  /** 종료 시각이 현재 시각보다 과거인지 확인한다. */
  private void validateEndDateNotInPast(LocalDateTime endDate) {
    if (endDate.isBefore(PracticeTime.nowUtc())) {
      throw new PracticeInvalidEndDateException("종료 시각은 현재 시각보다 이후여야 합니다. endDate=" + endDate);
    }
  }
}
