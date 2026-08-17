package com.orbone.server.group.service;

/** 현재 그룹 멤버가 아닌 사용자가 멤버 전용 그룹 정보를 조회할 때 발생한다. */
public class GroupMembershipRequiredException extends RuntimeException {}
