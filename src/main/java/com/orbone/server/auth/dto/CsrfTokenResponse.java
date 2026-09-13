package com.orbone.server.auth.dto;

public record CsrfTokenResponse(String token, String headerName) {}
