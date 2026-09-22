package com.orbone.server.group.audit;

public record GroupAuditEvent(
    GroupAuditAction action,
    GroupAuditResult result,
    int status,
    String requestId,
    long durationMs) {}
