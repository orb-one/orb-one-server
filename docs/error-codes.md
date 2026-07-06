# Error Codes

This document lists application error codes exposed by the server API.

## Auth

| Code | HTTP Status | Message | Description |
| --- | --- | --- | --- |
| UNAUTHENTICATED | 401 | 인증이 필요합니다. | Access Token이 없거나 유효하지 않은 경우 |
| INVALID_CREDENTIALS | 401 | 이메일 또는 비밀번호가 올바르지 않습니다. | 로그인 실패 또는 현재 비밀번호 불일치 |
| INVALID_REFRESH_TOKEN | 401 | Refresh Token이 유효하지 않습니다. | Refresh Token이 없거나 만료/폐기된 경우 |
| DUPLICATE_EMAIL | 409 | 이미 가입된 이메일입니다. | 회원가입 이메일이 이미 사용 중인 경우 |

## Auth API Error Matrix

| API | HTTP Status | Code |
| --- | --- | --- |
| POST /auth/register | 409 | DUPLICATE_EMAIL |
| POST /auth/login | 401 | INVALID_CREDENTIALS |
| POST /auth/refresh | 401 | INVALID_REFRESH_TOKEN |
| GET /users/me | 401 | UNAUTHENTICATED |
| PATCH /users/me/password | 401 | UNAUTHENTICATED |
| PATCH /users/me/password | 401 | INVALID_CREDENTIALS |

## User

To be defined.

## Group

To be defined.

## Problem

To be defined.

## Problem Set

To be defined.
