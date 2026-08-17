package com.orbone.server.group.controller;

import com.orbone.server.common.error.ErrorCode;
import com.orbone.server.common.error.ErrorResponse;
import com.orbone.server.group.service.GroupAlreadyJoinedException;
import com.orbone.server.group.service.GroupMemberNotFoundException;
import com.orbone.server.group.service.GroupMembershipRequiredException;
import com.orbone.server.group.service.GroupNotEmptyException;
import com.orbone.server.group.service.GroupNotFoundException;
import com.orbone.server.group.service.GroupOwnerCannotLeaveException;
import com.orbone.server.group.service.GroupOwnerRequiredException;
import com.orbone.server.group.service.InvalidGroupMemberRemovalException;
import com.orbone.server.group.service.InvalidGroupOwnershipTransferException;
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

  @ExceptionHandler(GroupNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleGroupNotFound() {
    return errorResponse(ErrorCode.GROUP_NOT_FOUND);
  }

  @ExceptionHandler(GroupAlreadyJoinedException.class)
  public ResponseEntity<ErrorResponse> handleGroupAlreadyJoined() {
    return errorResponse(ErrorCode.GROUP_ALREADY_JOINED);
  }

  @ExceptionHandler(GroupNotEmptyException.class)
  public ResponseEntity<ErrorResponse> handleGroupNotEmpty() {
    return errorResponse(ErrorCode.GROUP_NOT_EMPTY);
  }

  @ExceptionHandler(GroupOwnerRequiredException.class)
  public ResponseEntity<ErrorResponse> handleGroupOwnerRequired() {
    return errorResponse(ErrorCode.GROUP_OWNER_REQUIRED);
  }

  @ExceptionHandler(GroupMemberNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleGroupMemberNotFound() {
    return errorResponse(ErrorCode.GROUP_MEMBER_NOT_FOUND);
  }

  @ExceptionHandler(GroupMembershipRequiredException.class)
  public ResponseEntity<ErrorResponse> handleGroupMembershipRequired() {
    return errorResponse(ErrorCode.GROUP_MEMBERSHIP_REQUIRED);
  }

  @ExceptionHandler(InvalidGroupOwnershipTransferException.class)
  public ResponseEntity<ErrorResponse> handleInvalidGroupOwnershipTransfer() {
    return errorResponse(ErrorCode.GROUP_OWNERSHIP_TRANSFER_INVALID);
  }

  @ExceptionHandler(InvalidGroupMemberRemovalException.class)
  public ResponseEntity<ErrorResponse> handleInvalidGroupMemberRemoval() {
    return errorResponse(ErrorCode.GROUP_MEMBER_REMOVAL_INVALID);
  }

  private ResponseEntity<ErrorResponse> errorResponse(ErrorCode errorCode) {
    return ResponseEntity.status(errorCode.status()).body(ErrorResponse.from(errorCode));
  }
}
