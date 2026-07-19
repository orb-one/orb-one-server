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

## Practice

| Code | HTTP Status | Message | Description |
| --- | --- | --- | --- |
| PRACTICE_NOT_FOUND | 404 | 연습을 찾을 수 없습니다. | 요청한 연습이 존재하지 않거나, 요청 경로의 groupId와 다른 그룹에 속한 경우 |
| PRACTICE_FORBIDDEN | 403 | 연습을 생성한 사용자만 수정할 수 있습니다. | 연습 생성자가 아닌 사용자가 수정/문제등록을 시도한 경우 |
| PRACTICE_ALREADY_ENDED | 409 | 종료된 연습은 조회하거나 수정할 수 없습니다. | 현재 시각이 연습의 end_date를 지난 상태에서 수정/문제등록을 시도한 경우 |
| PRACTICE_INVALID_END_DATE | 400 | 종료 시각은 현재 시각보다 이후여야 합니다. | 연습 생성/수정 시 endDate가 현재 시각보다 과거인 경우 |
| PROBLEM_ALREADY_IN_PRACTICE | 409 | 이미 연습에 포함된 문제가 있습니다. | 문제 등록 요청에 이미 연습에 등록된 문제 id가 하나라도 포함된 경우 |

## Practice API Error Matrix

| API | HTTP Status | Code |
| --- | --- | --- |
| POST /groups/{groupId}/practices | 400 | PRACTICE_INVALID_END_DATE |
| PUT /groups/{groupId}/practices/{practiceId} | 404 | PRACTICE_NOT_FOUND |
| PUT /groups/{groupId}/practices/{practiceId} | 403 | PRACTICE_FORBIDDEN |
| PUT /groups/{groupId}/practices/{practiceId} | 409 | PRACTICE_ALREADY_ENDED |
| PUT /groups/{groupId}/practices/{practiceId} | 400 | PRACTICE_INVALID_END_DATE |
| POST /groups/{groupId}/practices/{practiceId}/problems | 404 | PRACTICE_NOT_FOUND |
| POST /groups/{groupId}/practices/{practiceId}/problems | 403 | PRACTICE_FORBIDDEN |
| POST /groups/{groupId}/practices/{practiceId}/problems | 409 | PRACTICE_ALREADY_ENDED |
| POST /groups/{groupId}/practices/{practiceId}/problems | 409 | PROBLEM_ALREADY_IN_PRACTICE |
