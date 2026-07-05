package com.orbone.server.auth.cookie;

import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Service
public class AuthCookieService {

    private final AuthCookieProperties properties;

    public AuthCookieService(AuthCookieProperties properties) {
        this.properties = properties;
    }

    public void addAuthCookies(
            HttpServletResponse response,
            String accessToken,
            String refreshToken) {
        addCookie(response, createCookie(
                properties.getAccessName(),
                accessToken,
                properties.getAccessMaxAge()));
        addCookie(response, createCookie(
                properties.getRefreshName(),
                refreshToken,
                properties.getRefreshMaxAge()));
    }

    public void clearAuthCookies(HttpServletResponse response) {
        addCookie(response, createCookie(
                properties.getAccessName(),
                "",
                Duration.ZERO));
        addCookie(response, createCookie(
                properties.getRefreshName(),
                "",
                Duration.ZERO));
    }

    public String getRefreshToken(HttpServletRequest request) {
        return getCookieValue(request, properties.getRefreshName());
    }

    public String getAccessToken(HttpServletRequest request) {
        return getCookieValue(request, properties.getAccessName());
    }

    private String getCookieValue(
            HttpServletRequest request,
            String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }

        return null;
    }

    private ResponseCookie createCookie(
            String name,
            String value,
            Duration maxAge) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie
                .from(name, value)
                .httpOnly(properties.isHttpOnly())
                .secure(properties.isSecure())
                .sameSite(properties.getSameSite())
                .path(properties.getPath())
                .maxAge(maxAge);

        if (StringUtils.hasText(properties.getDomain())) {
            builder.domain(properties.getDomain());
        }

        return builder.build();
    }

    private void addCookie(
            HttpServletResponse response,
            ResponseCookie cookie) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
