package com.orbone.server.auth.controller;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.orbone.server.auth.dto.ErrorResponse;
import com.orbone.server.auth.service.DuplicateEmailException;
import com.orbone.server.auth.service.InvalidLoginException;
import com.orbone.server.auth.service.InvalidRefreshTokenException;

@RestControllerAdvice
public class AuthExceptionHandler {

    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateEmail() {
        ErrorResponse response = new ErrorResponse(
                "DUPLICATE_EMAIL",
                "이미 가입된 이메일입니다.",
                Instant.now());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(InvalidLoginException.class)
    public ResponseEntity<ErrorResponse> handleInvalidLogin() {
        ErrorResponse response = new ErrorResponse(
                "INVALID_CREDENTIALS",
                "이메일 또는 비밀번호가 올바르지 않습니다.",
                Instant.now());

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRefreshToken() {
        ErrorResponse response = new ErrorResponse(
                "INVALID_REFRESH_TOKEN",
                "Refresh Token이 유효하지 않습니다.",
                Instant.now());

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }
}
