package com.orbone.server.auth.audit;

public record AccountAuditEvent(
    AccountAuditAction action,
    AccountAuditResult result,
    int status,
    String requestId,
    long durationMs) {}
