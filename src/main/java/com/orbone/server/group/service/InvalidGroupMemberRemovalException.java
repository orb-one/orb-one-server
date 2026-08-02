package com.orbone.server.group.service;

/** 그룹 OWNER가 자신을 강퇴하려고 할 때 발생한다. */
public class InvalidGroupMemberRemovalException extends RuntimeException {

  public InvalidGroupMemberRemovalException() {
    super("그룹 OWNER 자신은 강퇴할 수 없습니다.");
  }
}
