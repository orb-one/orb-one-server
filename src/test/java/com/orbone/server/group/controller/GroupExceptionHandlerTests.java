package com.orbone.server.group.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class GroupExceptionHandlerTests {

  private final GroupExceptionHandler groupExceptionHandler = new GroupExceptionHandler();

  @Test
  void handleGroupOwnerCannotLeaveReturnsConflictResponse() {
    ResponseEntity<ErrorResponse> response = groupExceptionHandler.handleGroupOwnerCannotLeave();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.GROUP_OWNER_CANNOT_LEAVE);
    assertThat(response.getBody().message())
        .isEqualTo(ErrorCode.GROUP_OWNER_CANNOT_LEAVE.message());
  }

  @Test
  void handleGroupAlreadyJoinedReturnsConflictResponse() {
    ResponseEntity<ErrorResponse> response = groupExceptionHandler.handleGroupAlreadyJoined();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().code()).isEqualTo(ErrorCode.GROUP_ALREADY_JOINED);
    assertThat(response.getBody().message()).isEqualTo(ErrorCode.GROUP_ALREADY_JOINED.message());
  }
}
