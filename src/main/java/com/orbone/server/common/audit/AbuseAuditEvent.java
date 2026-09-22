package com.orbone.server.common.audit;

public record AbuseAuditEvent(
    AbuseAuditType type, AbuseAuditScope scope, int status, String requestId, long durationMs) {}
