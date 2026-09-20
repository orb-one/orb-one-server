package com.orbone.server.auth.audit;

public record LoginAuditEvent(
    LoginAuditResult result, int status, String requestId, String clientIp, long durationMs) {}
