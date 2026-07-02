package com.orbone.server.auth.cookie;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.auth.cookie")
public class AuthCookieProperties {

    private String accessName = "access_token";
    private String refreshName = "refresh_token";
    private String path = "/";
    private String domain;
    private String sameSite = "Lax";
    private boolean httpOnly = true;
    private boolean secure = false;
    private Duration accessMaxAge = Duration.ofMinutes(15);
    private Duration refreshMaxAge = Duration.ofDays(14);

    public String getAccessName() {
        return accessName;
    }

    public void setAccessName(String accessName) {
        this.accessName = accessName;
    }

    public String getRefreshName() {
        return refreshName;
    }

    public void setRefreshName(String refreshName) {
        this.refreshName = refreshName;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public String getSameSite() {
        return sameSite;
    }

    public void setSameSite(String sameSite) {
        this.sameSite = sameSite;
    }

    public boolean isHttpOnly() {
        return httpOnly;
    }

    public void setHttpOnly(boolean httpOnly) {
        this.httpOnly = httpOnly;
    }

    public boolean isSecure() {
        return secure;
    }

    public void setSecure(boolean secure) {
        this.secure = secure;
    }

    public Duration getAccessMaxAge() {
        return accessMaxAge;
    }

    public void setAccessMaxAge(Duration accessMaxAge) {
        this.accessMaxAge = accessMaxAge;
    }

    public Duration getRefreshMaxAge() {
        return refreshMaxAge;
    }

    public void setRefreshMaxAge(Duration refreshMaxAge) {
        this.refreshMaxAge = refreshMaxAge;
    }
}
