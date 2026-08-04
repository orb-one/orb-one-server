# Error Codes

This document lists application error codes exposed by the server API.

## Common response format

All API errors use the following JSON structure. `fieldErrors` is included only for field validation errors.

```json
{
  "code": "INVALID_FIELD",
  "message": "요청 값이 올바르지 않습니다.",
  "timestamp": "2026-07-26T00:00:00Z",
  "requestId": "6b43fb4e-2532-498d-95e1-1d02fec4e6dc",
  "fieldErrors": [
    { "field": "email", "reason": "INVALID_FORMAT" }
  ]
}
```

`requestId` is also returned in the `X-Request-Id` response header. Use it to locate the server log for an unexpected error. The response never includes database error details or stack traces.

## Common request and authorization errors

| Code | HTTP Status | Message | Description |
| --- | --- | --- | --- |
| FORBIDDEN | 403 | 요청을 수행할 권한이 없습니다. | 인증은 됐지만 해당 작업 권한이 없는 경우 |
| INVALID_FIELD | 400 | 요청 값이 올바르지 않습니다. | Bean Validation 실패. `fieldErrors`에 필드와 원인이 포함됨 |
| MALFORMED_REQUEST | 400 | 요청 본문 형식이 올바르지 않습니다. | JSON 문법, enum 등 요청 본문을 읽을 수 없는 경우 |
| INVALID_PATH_VARIABLE | 400 | 요청 경로 값이 올바르지 않습니다. | UUID 등 path variable 형식이 잘못된 경우 |
| METHOD_NOT_ALLOWED | 405 | 지원하지 않는 HTTP 메서드입니다. | 해당 경로가 요청 메서드를 지원하지 않는 경우 |
| UNSUPPORTED_MEDIA_TYPE | 415 | 지원하지 않는 콘텐츠 형식입니다. | API가 받지 않는 `Content-Type`인 경우 |
| INTERNAL_SERVER_ERROR | 500 | 서버 내부 오류가 발생했습니다. | 처리하지 못한 서버 예외. `requestId`로 로그 추적 |
| DUPLICATE_PROBLEM_IN_REQUEST | 400 | 요청에 중복된 문제가 포함되어 있습니다. | 한 요청 본문에 같은 provider와 externalProblemId가 반복된 경우 |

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

`INVALID_CREDENTIALS` is deliberately shared by login and current-password verification so that the API does not reveal authentication details beyond the endpoint context.

## User

| Code | HTTP Status | Message | Description |
| --- | --- | --- | --- |
| UNAUTHENTICATED | 401 | 인증이 필요합니다. | `/users/me`, `/users/me/groups` 및 비밀번호 변경 요청에 Access Token이 없거나 유효하지 않은 경우 |
| INVALID_CREDENTIALS | 401 | 이메일 또는 비밀번호가 올바르지 않습니다. | 비밀번호 변경 시 현재 비밀번호가 일치하지 않는 경우 |
| USER_OWNS_GROUP | 409 | 소유 중인 그룹의 소유권을 이전하거나 그룹을 폐쇄한 뒤 탈퇴할 수 있습니다. | 소유 중인 그룹이 남아 있는 사용자가 탈퇴를 시도한 경우 |

## User API Error Matrix

| API | HTTP Status | Code |
| --- | --- | --- |
| GET /users/me | 401 | UNAUTHENTICATED |
| GET /users/me/groups | 401 | UNAUTHENTICATED |
| PATCH /users/me/password | 400 | INVALID_FIELD, MALFORMED_REQUEST |
| PATCH /users/me/password | 401 | UNAUTHENTICATED, INVALID_CREDENTIALS |
| DELETE /users/me | 401 | UNAUTHENTICATED |
| DELETE /users/me | 409 | USER_OWNS_GROUP |

## Group

| Code | HTTP Status | Message | Description |
| --- | --- | --- | --- |
| GROUP_OWNER_CANNOT_LEAVE | 409 | 그룹 소유자는 소유권을 이전하거나 그룹을 폐쇄한 뒤 탈퇴할 수 있습니다. | 그룹 OWNER가 소유권 이전 또는 그룹 폐쇄 전 탈퇴를 시도한 경우 |
| GROUP_OWNER_REQUIRED | 403 | 그룹 소유자만 수행할 수 있습니다. | 그룹 OWNER만 가능한 소유권 이전, 멤버 강퇴 또는 그룹 폐쇄를 시도한 경우 |
| GROUP_NOT_FOUND | 404 | 그룹을 찾을 수 없습니다. | 요청한 그룹이 존재하지 않는 경우 |
| GROUP_ALREADY_JOINED | 409 | 이미 가입한 그룹입니다. | 현재 그룹 멤버가 같은 그룹에 다시 가입하려는 경우 |
| GROUP_MEMBER_NOT_FOUND | 404 | 그룹 멤버를 찾을 수 없습니다. | 요청한 대상 사용자가 현재 그룹 멤버가 아닌 경우 |
| GROUP_OWNERSHIP_TRANSFER_INVALID | 400 | 자기 자신에게 그룹 소유권을 이전할 수 없습니다. | 그룹 OWNER가 자기 자신을 소유권 이전 대상으로 지정한 경우 |
| GROUP_MEMBER_REMOVAL_INVALID | 400 | 그룹 OWNER 자신은 강퇴할 수 없습니다. | 그룹 OWNER가 자기 자신을 강퇴하려는 경우 |
| GROUP_NOT_EMPTY | 409 | 그룹 OWNER 외 멤버가 남아 있어 그룹을 폐쇄할 수 없습니다. | MEMBER 또는 ADMIN이 한 명이라도 남은 그룹을 폐쇄하려는 경우 |

## Group API Error Matrix

| API | HTTP Status | Code |
| --- | --- | --- |
| DELETE /groups/{groupId}/members/me | 409 | GROUP_OWNER_CANNOT_LEAVE |
| GET /groups/{groupId} | 404 | GROUP_NOT_FOUND |
| POST /groups/{groupId}/members | 404 | GROUP_NOT_FOUND |
| POST /groups/{groupId}/members | 409 | GROUP_ALREADY_JOINED |
| DELETE /groups/{groupId}/members/me | 404 | GROUP_MEMBER_NOT_FOUND |
| PATCH /groups/{groupId}/owner | 400 | INVALID_FIELD, MALFORMED_REQUEST, INVALID_PATH_VARIABLE, GROUP_OWNERSHIP_TRANSFER_INVALID |
| PATCH /groups/{groupId}/owner | 401 | UNAUTHENTICATED |
| PATCH /groups/{groupId}/owner | 403 | GROUP_OWNER_REQUIRED |
| PATCH /groups/{groupId}/owner | 404 | GROUP_NOT_FOUND, GROUP_MEMBER_NOT_FOUND |
| DELETE /groups/{groupId}/members/{memberId} | 400 | INVALID_PATH_VARIABLE, GROUP_MEMBER_REMOVAL_INVALID |
| DELETE /groups/{groupId}/members/{memberId} | 401 | UNAUTHENTICATED |
| DELETE /groups/{groupId}/members/{memberId} | 403 | GROUP_OWNER_REQUIRED |
| DELETE /groups/{groupId}/members/{memberId} | 404 | GROUP_NOT_FOUND, GROUP_MEMBER_NOT_FOUND |
| DELETE /groups/{groupId} | 400 | INVALID_PATH_VARIABLE |
| DELETE /groups/{groupId} | 401 | UNAUTHENTICATED |
| DELETE /groups/{groupId} | 403 | GROUP_OWNER_REQUIRED |
| DELETE /groups/{groupId} | 404 | GROUP_NOT_FOUND |
| DELETE /groups/{groupId} | 409 | GROUP_NOT_EMPTY |

## Problem

To be defined.

## Problem Set

| Code | HTTP Status | Message | Description |
| --- | --- | --- | --- |
| PROBLEM_SET_NOT_FOUND | 404 | 문제집을 찾을 수 없습니다. | 요청한 문제집이 존재하지 않거나, 요청 경로의 groupId와 다른 그룹에 속한 경우 |
| PROBLEM_SET_FORBIDDEN | 403 | 문제집에 대한 권한이 없습니다. | 수정·문제 추가 요청자가 현재 그룹 멤버가 아니거나, 삭제 요청자가 현재 그룹 멤버인 생성자·그룹 OWNER가 아닌 경우 |
| PROBLEM_ALREADY_IN_SET | 409 | 이미 문제집에 포함된 문제가 있습니다. | 문제 추가 요청에 이미 문제집에 등록된 문제 id가 하나라도 포함된 경우 |

## Problem Set API Error Matrix

| API | HTTP Status | Code |
| --- | --- | --- |
| PUT /groups/{groupId}/problem-sets/{problemSetId} | 404 | PROBLEM_SET_NOT_FOUND |
| PUT /groups/{groupId}/problem-sets/{problemSetId} | 403 | PROBLEM_SET_FORBIDDEN |
| POST /groups/{groupId}/problem-sets/{problemSetId}/problems | 404 | PROBLEM_SET_NOT_FOUND |
| POST /groups/{groupId}/problem-sets/{problemSetId}/problems | 403 | PROBLEM_SET_FORBIDDEN |
| POST /groups/{groupId}/problem-sets/{problemSetId}/problems | 409 | PROBLEM_ALREADY_IN_SET |
| POST /groups/{groupId}/problem-sets/{problemSetId}/problems | 400 | DUPLICATE_PROBLEM_IN_REQUEST |
| DELETE /groups/{groupId}/problem-sets/{problemSetId} | 401 | UNAUTHENTICATED |
| DELETE /groups/{groupId}/problem-sets/{problemSetId} | 403 | PROBLEM_SET_FORBIDDEN |
| DELETE /groups/{groupId}/problem-sets/{problemSetId} | 404 | PROBLEM_SET_NOT_FOUND |

## Practice

| Code | HTTP Status | Message | Description |
| --- | --- | --- | --- |
| PRACTICE_NOT_FOUND | 404 | 연습을 찾을 수 없습니다. | 요청한 연습이 존재하지 않거나, 요청 경로의 groupId와 다른 그룹에 속한 경우 |
| PRACTICE_FORBIDDEN | 403 | 연습에 대한 권한이 없습니다. | 수정·문제 추가 요청자가 현재 그룹 멤버가 아니거나, 삭제 요청자가 현재 그룹 멤버인 생성자·그룹 OWNER가 아닌 경우 |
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
| POST /groups/{groupId}/practices/{practiceId}/problems | 400 | DUPLICATE_PROBLEM_IN_REQUEST |
| DELETE /groups/{groupId}/practices/{practiceId} | 401 | UNAUTHENTICATED |
| DELETE /groups/{groupId}/practices/{practiceId} | 403 | PRACTICE_FORBIDDEN |
| DELETE /groups/{groupId}/practices/{practiceId} | 404 | PRACTICE_NOT_FOUND |
