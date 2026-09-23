package com.orbone.server.auth.audit;

import com.orbone.server.auth.service.RefreshFailureReason;

public record AccountAuditEvent(
    AccountAuditAction action,
    AccountAuditResult result,
    int status,
    String requestId,
    long durationMs,
    RefreshFailureReason refreshFailureReason) {}
