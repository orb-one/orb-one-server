package com.orbone.server.problemset.dto;

import com.orbone.server.common.error.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/**
 * 문제집(ProblemSet) 도메인 전용 에러 응답 DTO.
 *
 * auth 도메인의 ErrorResponse(com.orbone.server.auth.dto.ErrorResponse)와 구조가 같지만,
 * 아직 common으로 공통화되지 않은 상태라 우선 문제집 전용으로 복제해서 만들었다.
 * 나중에 auth의 ErrorResponse가 common으로 옮겨지면, 그때 이 클래스는 지우고 공통 클래스를
 * 가져다 쓰도록 바꾸면 된다.
 */
@Schema(description = "문제집 에러 응답")
public record ProblemSetErrorResponse(
    @Schema(description = "에러 코드", example = "PROBLEM_SET_NOT_FOUND") String code,
    @Schema(description = "에러 메시지", example = "문제집을 찾을 수 없습니다.") String message,
    @Schema(description = "에러 발생 시각") LocalDateTime timestamp) {
  public static ProblemSetErrorResponse from(ErrorCode errorCode) {
    return new ProblemSetErrorResponse(errorCode.name(), errorCode.message(), LocalDateTime.now());
  }
}
