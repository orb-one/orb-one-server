package com.orbone.server.group.service;

/** 그룹 OWNER 외 멤버가 남아 있는 그룹을 폐쇄하려고 할 때 발생한다. */
public class GroupNotEmptyException extends RuntimeException {

  public GroupNotEmptyException() {
    super("그룹 OWNER 외 멤버가 남아 있어 그룹을 폐쇄할 수 없습니다.");
  }
}
