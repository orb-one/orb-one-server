package com.orbone.server.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.orbone.server.auth.dto.ErrorResponse;

class AuthExceptionHandlerTests {

    private final AuthExceptionHandler authExceptionHandler =
            new AuthExceptionHandler();

    @Test
    void handleDuplicateEmailReturnsConflictResponse() {
        ResponseEntity<ErrorResponse> response =
                authExceptionHandler.handleDuplicateEmail();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("DUPLICATE_EMAIL");
        assertThat(response.getBody().message())
                .isEqualTo("이미 가입된 이메일입니다.");
        assertThat(response.getBody().timestamp()).isNotNull();
    }
}
