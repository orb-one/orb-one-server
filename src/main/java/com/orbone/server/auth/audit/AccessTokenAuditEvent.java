package com.orbone.server.auth.audit;

import com.orbone.server.auth.jwt.AccessTokenFailureReason;

public record AccessTokenAuditEvent(
    AccessTokenFailureReason reason, int status, String requestId, long durationMs) {}
