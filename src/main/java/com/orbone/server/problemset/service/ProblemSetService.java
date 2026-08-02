package com.orbone.server.problemset.service;

import com.orbone.server.problemset.dto.ProblemSetAddProblemsRequest;
import com.orbone.server.problemset.dto.ProblemSetAddProblemsResponse;
import com.orbone.server.problemset.dto.ProblemSetCreateRequest;
import com.orbone.server.problemset.dto.ProblemSetCreateResponse;
import com.orbone.server.problemset.dto.ProblemSetUpdateRequest;
import com.orbone.server.problemset.dto.ProblemSetUpdateResponse;
import java.util.UUID;

/**
 * 문제집 관련 비즈니스 로직 인터페이스.
 * 현재 범위: 생성 / 전체 수정(교체) / 문제 추가. 목록·상세 조회는 필요 없다고 판단해 제외했다.
 *
 * 생성자/요청자 id는 더 이상 요청 body에서 받지 않고, 컨트롤러에서 인증 principal로부터
 * 꺼내 파라미터로 전달한다 (ID 위조 방지).
 */
public interface ProblemSetService {

  /**
   * 그룹 안에 문제집을 생성한다. 그룹 멤버라면 누구나 생성할 수 있고, 생성된 문제집들은
   * 서로 독립적으로 관리된다 (문제집 간에 공유되는 상태 없음).
   *
   * @param groupId   문제집이 속할 그룹의 ID
   * @param creatorId 인증된 문제집 생성자 ID
   * @param request   생성 요청 (이름, 문제 목록)
   * @return 생성된 문제집 정보
   */
  ProblemSetCreateResponse createProblemSet(
      UUID groupId, UUID creatorId, ProblemSetCreateRequest request);

  /**
   * 문제집의 이름과 문제 목록을 수정한다 (전체 교체 방식).
   *
   * @param groupId      문제집이 속한 그룹의 ID
   * @param problemSetId 수정할 문제집의 ID
   * @param requesterId  인증된 수정 요청자 ID
   * @param request      수정 요청 (이름, 문제 목록)
   * @return 수정된 문제집 정보
   */
  ProblemSetUpdateResponse updateProblemSet(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetUpdateRequest request);

  /**
   * 이미 만들어진 문제집에 문제를 추가한다 (기존 목록은 유지, 새 문제만 추가).
   * 이미 들어있는 문제 id는 중복으로 추가하지 않고 건너뛴다.
   *
   * @param groupId      문제집이 속할 그룹의 ID
   * @param problemSetId 문제를 추가할 문제집의 ID
   * @param requesterId  인증된 추가 요청자 ID
   * @param request      추가 요청 (추가할 문제 목록)
   * @return 추가 후 전체 문제 id 목록을 포함한 결과
   */
  ProblemSetAddProblemsResponse addProblems(
      UUID groupId, UUID problemSetId, UUID requesterId, ProblemSetAddProblemsRequest request);

  /**
   * 문제집과 포함 항목을 삭제한다. 전역 문제 데이터는 삭제하지 않는다.
   *
   * @param groupId 삭제할 문제집이 속한 그룹의 ID
   * @param problemSetId 삭제할 문제집의 ID
   * @param requesterId 인증된 삭제 요청자 ID
   */
  void deleteProblemSet(UUID groupId, UUID problemSetId, UUID requesterId);
}
