package com.orbone.server.group.controller;

import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.group.service.GroupOwnerCannotLeaveException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GroupExceptionHandler {

  @ExceptionHandler(GroupOwnerCannotLeaveException.class)
  public ResponseEntity<ErrorResponse> handleGroupOwnerCannotLeave() {
    return errorResponse(ErrorCode.GROUP_OWNER_CANNOT_LEAVE);
  }

  private ResponseEntity<ErrorResponse> errorResponse(ErrorCode errorCode) {
    return ResponseEntity.status(errorCode.status()).body(ErrorResponse.from(errorCode));
  }
}
