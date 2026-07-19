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

| Code | HTTP Status | Message | Description |
| --- | --- | --- | --- |
| PROBLEM_SET_NOT_FOUND | 404 | 문제집을 찾을 수 없습니다. | 요청한 문제집이 존재하지 않거나, 요청 경로의 groupId와 다른 그룹에 속한 경우 |
| PROBLEM_SET_FORBIDDEN | 403 | 문제집을 생성한 사용자만 수정할 수 있습니다. | 문제집 생성자가 아닌 사용자가 수정/문제추가를 시도한 경우 |
| PROBLEM_ALREADY_IN_SET | 409 | 이미 문제집에 포함된 문제가 있습니다. | 문제 추가 요청에 이미 문제집에 등록된 문제 id가 하나라도 포함된 경우 |

## Problem Set API Error Matrix

| API | HTTP Status | Code |
| --- | --- | --- |
| PUT /groups/{groupId}/problem-sets/{problemSetId} | 404 | PROBLEM_SET_NOT_FOUND |
| PUT /groups/{groupId}/problem-sets/{problemSetId} | 403 | PROBLEM_SET_FORBIDDEN |
| POST /groups/{groupId}/problem-sets/{problemSetId}/problems | 404 | PROBLEM_SET_NOT_FOUND |
| POST /groups/{groupId}/problem-sets/{problemSetId}/problems | 403 | PROBLEM_SET_FORBIDDEN |
| POST /groups/{groupId}/problem-sets/{problemSetId}/problems | 409 | PROBLEM_ALREADY_IN_SET |