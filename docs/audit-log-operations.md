# 보안 감사 로그 운영 가이드

보안 감사 이벤트는 컨테이너 콘솔과 전용 rolling 파일에 함께 기록됩니다. 전용 파일은
Compose project별 `orbone_audit_logs` volume에 저장되므로 컨테이너를 교체해도 유지되며,
개발과 운영 환경의 기록은 서로 분리됩니다.

## 보존 기준

| 설정 | 기본값 | 용도 |
| --- | --- | --- |
| `AUDIT_LOG_MAX_FILE_SIZE` | `20MB` | 감사 로그 파일 하나의 최대 크기 |
| `AUDIT_LOG_MAX_HISTORY` | `14` | 일 단위 로그의 최대 보존 기간 |
| `AUDIT_LOG_TOTAL_SIZE_CAP` | `256MB` | 압축된 감사 로그를 포함한 전체 상한 |
| `CONTAINER_LOG_MAX_SIZE` | `20m` | 컨테이너별 stdout/stderr 파일 하나의 최대 크기 |
| `CONTAINER_LOG_MAX_FILES` | `5` | 컨테이너별 stdout/stderr 보존 파일 수 |

Jetson의 사용 가능한 디스크를 확인하지 않고 보존량을 늘리지 않습니다. 감사 로그에는
비밀번호, Cookie, JWT, Refresh Token, CAPTCHA Token 또는 요청 본문을 기록하지 않습니다.
원본 개인정보도 기본적으로 기록하지 않으며, 개발환경의 로그인 IP 기록은 별도 승인과
`AUTH_LOGIN_AUDIT_INCLUDE_CLIENT_IP` 스위치가 있을 때만 제한적으로 허용합니다.

## 개발환경 조회

개발 스택 명령을 간소화하려면 다음 alias를 사용합니다.

```bash
alias dcd='docker compose -p orb-one-server --env-file .env.docker'
```

새로운 보안 이벤트를 실시간으로 확인합니다.

```bash
dcd exec -T orbone-server tail -F /var/log/orbone/security-audit.log
```

하나의 요청을 `requestId`로 조회합니다.

```bash
dcd exec -T orbone-server grep 'requestId=<REQUEST_ID>' /var/log/orbone/security-audit.log
```

현재 파일의 이벤트 종류별 발생 횟수를 집계합니다.

```bash
dcd exec -T orbone-server sh -lc \
  "grep -o 'securityEvent=[^ ]*' /var/log/orbone/security-audit.log | sort | uniq -c | sort -nr"
```

거부된 토큰의 사유별 발생 횟수를 집계합니다.

```bash
dcd exec -T orbone-server sh -lc \
  "grep -o 'reason=[^ ]*' /var/log/orbone/security-audit.log | sort | uniq -c | sort -nr"
```

위 명령은 Cookie, 요청 본문 또는 Token 값을 출력하지 않습니다. 감사 이벤트와 일반
애플리케이션 로그의 연관관계는 `requestId`로 확인합니다.

## 운영 점검 순서

1. 해당 환경에서 필요한 감사 로그 스위치가 활성화됐는지 확인합니다.
2. 사전에 정한 거부 요청을 한 번 발생시키고 대응되는 `securityEvent`가 정확히 한 건 기록되는지 확인합니다.
3. 이벤트에 HTTP 상태와 `requestId`가 존재하고 인증정보나 Token 값은 없는지 확인합니다.
4. 이벤트 및 실패 사유별 발생 횟수를 주기적으로 확인해 비정상적인 증가를 찾습니다.
5. `REUSED`와 `INVALID_SIGNATURE`는 의심 신호로 취급하되 계정 탈취의 확정 증거로 단정하지 않습니다.
