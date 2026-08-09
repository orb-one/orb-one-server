package com.orbone.server.group.service;

/** 그룹 소유자가 소유권 이전 또는 그룹 폐쇄 전 탈퇴를 시도했을 때 발생한다. */
public class GroupOwnerCannotLeaveException extends RuntimeException {

  public GroupOwnerCannotLeaveException() {
    super("그룹 소유자는 소유권을 이전하거나 그룹을 폐쇄한 뒤 탈퇴할 수 있습니다.");
  }
}
