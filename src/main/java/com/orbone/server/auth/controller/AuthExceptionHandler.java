package com.orbone.server.auth.controller;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.orbone.server.auth.dto.ErrorResponse;
import com.orbone.server.auth.service.DuplicateEmailException;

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
}
