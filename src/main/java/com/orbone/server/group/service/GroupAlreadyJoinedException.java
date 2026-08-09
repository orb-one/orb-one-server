package com.orbone.server.group.service;

/** 이미 현재 그룹의 멤버인 사용자가 다시 가입을 시도했을 때 발생한다. */
public class GroupAlreadyJoinedException extends RuntimeException {}
