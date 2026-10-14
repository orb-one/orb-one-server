package com.orbone.server.practice.service;

import com.orbone.server.practice.dto.PracticeAddProblemsRequest;
import com.orbone.server.practice.dto.PracticeAddProblemsResponse;
import com.orbone.server.practice.dto.PracticeCreateRequest;
import com.orbone.server.practice.dto.PracticeCreateResponse;
import com.orbone.server.practice.dto.PracticeDetailResponse;
import com.orbone.server.practice.dto.PracticeSummaryResponse;
import com.orbone.server.practice.dto.PracticeUpdateRequest;
import com.orbone.server.practice.dto.PracticeUpdateResponse;
import java.util.List;
import java.util.UUID;

/**
 * 연습(Practice) 관련 비즈니스 로직 인터페이스.
 * 현재 범위: 생성 / 수정(이름·기간만) / 문제 등록. 조회 API는 이번 범위에서 제외했다.
 *
 * 생성자/요청자 id는 더 이상 요청 body에서 받지 않고, 컨트롤러에서 인증 principal로부터
 * 꺼내 파라미터로 전달한다 (ID 위조 방지).
 */
public interface PracticeService {

  /** 현재 그룹 멤버가 조회할 수 있는 연습 목록을 시작 시각 내림차순으로 반환한다. */
  List<PracticeSummaryResponse> getPractices(UUID groupId, UUID requesterId);

  /** 현재 그룹 멤버가 조회할 수 있는 연습 상세와 포함된 문제 목록을 반환한다. */
  PracticeDetailResponse getPractice(UUID groupId, UUID practiceId, UUID requesterId);

  /**
   * 그룹 안에 연습을 생성한다. 그룹 멤버라면 누구나 생성할 수 있다.
   * startDate가 endDate보다 앞서지 않거나 endDate가 현재 시각 이후가 아니면 거부된다.
   *
   * @param groupId   연습이 속할 그룹의 ID
   * @param creatorId 인증된 연습 생성자 ID
   * @param request   생성 요청 (이름, 시작/종료 시각, 문제 목록)
   * @return 생성된 연습 정보
   */
  PracticeCreateResponse createPractice(
      UUID groupId, UUID creatorId, PracticeCreateRequest request);

  /**
   * 연습의 이름과 기간(시작/종료 시각)을 수정한다. 문제 목록은 건드리지 않는다.
   * 현재 그룹 멤버라면 수정 가능하며, 이미 종료된 연습이거나 새 기간이 유효하지 않으면 거부된다.
   *
   * @param groupId     연습이 속한 그룹의 ID
   * @param practiceId  수정할 연습의 ID
   * @param requesterId 인증된 수정 요청자 ID
   * @param request     수정 요청 (이름, 시작/종료 시각)
   * @return 수정된 연습 정보
   */
  PracticeUpdateResponse updatePractice(
      UUID groupId, UUID practiceId, UUID requesterId, PracticeUpdateRequest request);

  /**
   * 연습에 문제를 등록한다 (기존 목록 유지, 새 문제만 추가).
   * 현재 그룹 멤버라면 가능하며, 이미 종료된 연습이거나 중복 문제가 있으면 거부된다.
   *
   * @param groupId     연습이 속한 그룹의 ID
   * @param practiceId  문제를 등록할 연습의 ID
   * @param requesterId 인증된 등록 요청자 ID
   * @param request     등록 요청 (등록할 문제 목록)
   * @return 등록 후 전체 문제 id 목록을 포함한 결과
   */
  PracticeAddProblemsResponse addProblems(
      UUID groupId, UUID practiceId, UUID requesterId, PracticeAddProblemsRequest request);

  /**
   * 종료 전 연습에서 개별 문제를 제거한다. 현재 그룹 멤버만 가능하며 최소 1문제는 유지한다.
   *
   * @param groupId 연습이 속한 그룹의 ID
   * @param practiceId 문제를 제거할 연습의 ID
   * @param problemId 제거할 문제의 ID
   * @param requesterId 인증된 요청자 ID
   */
  void removeProblem(UUID groupId, UUID practiceId, UUID problemId, UUID requesterId);

  /**
   * 연습과 포함 항목을 삭제한다. 전역 문제 데이터는 삭제하지 않는다.
   * 종료된 연습도 삭제할 수 있다.
   *
   * @param groupId 삭제할 연습이 속한 그룹의 ID
   * @param practiceId 삭제할 연습의 ID
   * @param requesterId 인증된 삭제 요청자 ID
   */
  void deletePractice(UUID groupId, UUID practiceId, UUID requesterId);
}
