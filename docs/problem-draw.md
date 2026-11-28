# 문제 추첨·연습 연결 API

문제집 전체에서 조건에 맞는 문제를 추첨하고, 사용자가 최종 선택한 UUID를
기존 연습 API로 저장합니다. 추첨 API는 `db` 프로필의 현재 그룹 멤버에게 제공됩니다.

## 1. 추첨 미리보기

`GET /groups/{groupId}/problem-sets/{problemSetId}/problems/draw`

```http
GET /groups/{groupId}/problem-sets/{problemSetId}/problems/draw?count=1&provider=SWEA&difficulty=D4
```

- 요청 본문은 사용하지 않습니다. `count`는 필수 정수이며 1~20을 허용합니다.
- `provider`와 `difficulty`는 선택입니다. 난이도를 지정하려면 제공자도 지정해야 합니다.
- 기존 연습에 추가할 경우 `practiceId`를 지정하면 해당 연습에 등록된 문제를 제외합니다.
- 이미 고른 문제나 다시 뽑고 싶지 않은 문제는 UUID로 지정합니다. 여러 개면
  `excludeProblemIds=UUID1&excludeProblemIds=UUID2`처럼 동일한 키를 반복합니다.

성공 시 `200 OK`와 `Cache-Control: no-store`를 반환합니다. `items`에 기존
`ProblemResponse`가 중복 없이 정확히 `count`개 들어갑니다.

```json
{
  "items": [
    {
      "problemId": "10000000-0000-0000-0000-000000000001",
      "provider": "SWEA",
      "externalProblemId": "1249",
      "name": "예제 문제",
      "url": "https://example.com/problems/1249",
      "difficulty": "D4"
    }
  ]
}
```

후보가 부족하면 `409 INSUFFICIENT_PROBLEM_CANDIDATES`를 반환합니다. 이 경우 개수를
줄이거나 필터·제외 목록을 조정한 뒤 다시 요청합니다. 이미 종료된 연습을 지정한 경우에는
`409 PRACTICE_ALREADY_ENDED`를 반환합니다. [전체 오류 매핑](error-codes.md#problem-draw-error-contract-orbone-200)을 참고하세요.

## 2. 선택 확정

사용자는 문제집에서 직접 고른 항목과 추첨 결과에서 남긴 항목을 합칠 수 있습니다.
선택한 `problemId`를 중복 없이 모아 기존 POST의 `problemIds`로 전송합니다.

- 새 연습: `POST /groups/{groupId}/practices`에 기존 제목·기간 필드와 `problemIds`를 보냅니다.
- 기존 연습: `POST /groups/{groupId}/practices/{practiceId}/problems`에 아래와 같이 보냅니다.

```json
{
  "problemIds": ["10000000-0000-0000-0000-000000000001"]
}
```

추첨은 문제를 예약하거나 DB에 쓰지 않습니다. 사용자가 확정할 때 기존 POST가 최신 권한,
연습 종료 여부, 이미 포함된 문제인지를 다시 검증합니다. 문제집 출처 저장과 풀이 여부
필터는 이번 API에 포함되지 않습니다.
