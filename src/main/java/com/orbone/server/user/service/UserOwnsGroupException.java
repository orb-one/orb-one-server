package com.orbone.server.user.service;

/** 탈퇴 대상 사용자가 아직 소유 중인 그룹을 가지고 있을 때 발생한다. */
public class UserOwnsGroupException extends RuntimeException {}
