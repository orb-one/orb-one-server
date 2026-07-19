package com.orbone.server.practice.service;

import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeAddProblemsResponse;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.dto.PracticeCreateResponse;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import com.orbone.server.practice.dto.PracticeUpdateResponse;
import com.orbone.server.practice.entity.Practice;
import com.orbone.server.practice.entity.PracticeItem;
import com.orbone.server.practice.repository.PracticeItemRepository;
import com.orbone.server.practice.repository.PracticeRepository;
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

  public PracticeDbService(
      PracticeRepository practiceRepository, PracticeItemRepository practiceItemRepository) {
    this.practiceRepository = practiceRepository;
    this.practiceItemRepository = practiceItemRepository;
  }

  @Override
  @Transactional
  public PracticeCreateResponse createPractice(UUID groupId, PracticeCreateRequest request) {
    validateEndDateNotInPast(request.endDate());

    Practice practice =
        new Practice(
            groupId, request.title(), request.startDate(), request.endDate(), request.creatorId());
    practiceRepository.save(practice);

    request
        .problemIds()
        .forEach(
            problemId ->
                practiceItemRepository.save(new PracticeItem(practice.getId(), problemId)));

    return new PracticeCreateResponse(
        practice.getId(),
        practice.getGroupId(),
        practice.getName(),
        practice.getStartDate(),
        practice.getEndDate(),
        request.problemIds(),
        practice.getCreatedBy(),
        practice.getCreatedAt());
  }

  @Override
  @Transactional
  public PracticeUpdateResponse updatePractice(
      UUID groupId, UUID practiceId, PracticeUpdateRequest request) {
    Practice practice = findAndValidateGroup(practiceId, groupId);
    validateOwner(practice, request.requesterId());

    // 이미 종료된 연습은 이름/기간 수정 자체를 막는다.
    if (practice.isEnded()) {
      throw new PracticeAlreadyEndedException("종료된 연습은 수정할 수 없습니다. practiceId=" + practiceId);
    }

    validateEndDateNotInPast(request.endDate());

    practice.updateInfo(request.title(), request.startDate(), request.endDate());

    return new PracticeUpdateResponse(
        practice.getId(),
        practice.getGroupId(),
        practice.getName(),
        practice.getStartDate(),
        practice.getEndDate(),
        practice.getUpdatedAt());
  }

  @Override
  @Transactional
  public PracticeAddProblemsResponse addProblems(
      UUID groupId, UUID practiceId, PracticeAddProblemsRequest request) {
    Practice practice = findAndValidateGroup(practiceId, groupId);
    validateOwner(practice, request.requesterId());

    // 종료된 연습에는 문제 등록(및 조회)이 불가능하다.
    if (practice.isEnded()) {
      throw new PracticeAlreadyEndedException("종료된 연습에는 문제를 등록할 수 없습니다. practiceId=" + practiceId);
    }

    // 요청받은 문제 id 중 하나라도 이미 등록되어 있으면 요청 전체를 거부한다.
    List<UUID> alreadyExisting =
        request.problemIds().stream()
            .filter(
                problemId ->
                    practiceItemRepository.existsByPracticeIdAndProblemId(practiceId, problemId))
            .collect(Collectors.toList());

    if (!alreadyExisting.isEmpty()) {
      throw new ProblemAlreadyInPracticeException("이미 연습에 포함된 문제가 있습니다: " + alreadyExisting);
    }

    request
        .problemIds()
        .forEach(problemId -> practiceItemRepository.save(new PracticeItem(practiceId, problemId)));

    List<UUID> allProblemIds =
        practiceItemRepository.findAllByPracticeId(practiceId).stream()
            .map(PracticeItem::getProblemId)
            .toList();

    return new PracticeAddProblemsResponse(
        practice.getId(), practice.getGroupId(), allProblemIds, practice.getUpdatedAt());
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

  /** 요청자가 연습 생성자 본인인지 확인한다. */
  private void validateOwner(Practice practice, UUID requesterId) {
    if (!practice.getCreatedBy().equals(requesterId)) {
      throw new PracticeForbiddenException("연습을 생성한 사용자만 수정/등록할 수 있습니다.");
    }
  }

  /** 종료 시각이 현재 시각보다 과거인지 확인한다. */
  private void validateEndDateNotInPast(LocalDateTime endDate) {
    if (endDate.isBefore(LocalDateTime.now())) {
      throw new PracticeInvalidEndDateException("종료 시각은 현재 시각보다 이후여야 합니다. endDate=" + endDate);
    }
  }
}
