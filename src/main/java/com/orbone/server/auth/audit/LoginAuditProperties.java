package com.orbone.server.auth.audit;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth.audit.login")
public record LoginAuditProperties(boolean enabled, boolean includeClientIp) {}
