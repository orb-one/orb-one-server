# Orb One Server

Java 17, Spring Boot 기반 backend 프로젝트입니다.

인증·계정, 그룹, 전역 문제 카탈로그, 문제집, 연습, 풀이 API를 제공합니다.
로컬 Mock profile과 MariaDB/Flyway 기반 DB profile을 지원합니다.

## 기술 스택

- Java 17
- Spring Boot 3.5.16
  - Spring Web
  - Spring Security
  - Spring Data JPA
  - Spring Validation
  - Springdoc OpenAPI / Swagger UI
- JWT(JSON Web Token) library: JJWT
- DB: MariaDB 10.11
- Migration: Flyway

## 시작하기

Java 17이 필요합니다.
빌드와 실행은 Maven Wrapper를 사용합니다.
기본 실행은 `mock` profile이며 DB 연결 없이 Mock API를 실행합니다.

```bash
./mvnw spring-boot:run
```

Windows PowerShell 또는 CMD에서는 다음 명령을 사용할 수 있습니다.

```powershell
.\mvnw.cmd spring-boot:run
```

## Scripts

```bash
./mvnw spring-boot:run   # Spring Boot dev server 실행
./mvnw test              # test 실행
./mvnw spotless:check    # code format / source encoding 검증
./mvnw spotless:apply    # code format 자동 적용
./mvnw clean package     # test 후 jar build
./mvnw clean             # build output 삭제
```

Windows에서는 `./mvnw` 대신 `.\mvnw.cmd`를 사용합니다.

PR 전에는 최소한 아래 명령이 통과해야 합니다.

```bash
./mvnw spotless:check
./mvnw test
```

## AI 사용 규칙

AI agent가 작업할 때는 [AGENTS.md](./AGENTS.md)의 팀 공통 규칙을 따릅니다.

개인별 또는 환경별 추가 규칙은 `AGENTS.local.md`에 작성합니다.
`AGENTS.local.md`는 git에 포함하지 않습니다.

정리:

- `AGENTS.md`: 팀 공통 AI agent 규칙, repository에 포함
- `AGENTS.local.md`: 개인별 추가 규칙, repository에 미포함

## Docker

Docker Compose로 Spring Boot 서버와 MariaDB 10.11을 함께 실행할 수 있습니다.
Docker 실행은 `db` profile을 사용합니다. 기본 서버 포트는 `8083`이며
`APP_HOST_PORT`로 호스트 포트를 변경할 수 있습니다. Actuator 관리 포트는 호스트의
loopback 주소에만 게시하며 `MANAGEMENT_HOST_PORT`로 개발·운영 포트를 분리합니다.

```bash
./mvnw clean package
```

```bash
cp .env.docker.example .env.docker
```

`.env.docker`의 DB 계정 정보와 비밀번호를 실제 서버 로컬 값으로 변경한 뒤 실행합니다.
이 파일은 커밋되지 않습니다.

`CAPTCHA_SECRET_KEY_FILE`이 가리키는 파일도 실행 전에 생성해야 합니다.
로컬에서 CAPTCHA를 비활성화한 경우에는 Cloudflare 공개 테스트 키를 사용할 수 있지만, DB profile의 실제 배포 키는 repository에 저장하지 않습니다.

`AUTH_JWT_SECRET`은 반드시 실제 실행 환경에서 설정해야 합니다.
빈 값이거나 32자 미만이면 서버가 시작되지 않습니다.
개발용 예시는 `.env.docker.example`에만 두고, 실제 값은 공유하지 않습니다.

```bash
docker compose --env-file .env.docker up -d --build
```

상태 확인:

```bash
docker compose --env-file .env.docker ps
```

로그 확인:

```bash
docker compose --env-file .env.docker logs -f orbone-server
```

Swagger UI:

```txt
http://localhost:8083/swagger-ui.html
```

종료:

```bash
docker compose --env-file .env.docker down
```

### Jetson development / production separation

Jetson에서는 동일한 Compose 파일을 서로 다른 project name과 환경 파일로 실행합니다.
두 환경은 컨테이너, 네트워크, MariaDB volume이 서로 분리됩니다.

| 환경 | Branch | Compose project | 환경 파일 | 배포 방식 |
| --- | --- | --- | --- | --- |
| Development | `dev` | `orb-one-server` | `DEV_DEPLOY_ENV_FILE`이 가리키는 호스트 파일 | `dev-deploy` 수동 실행 |
| Production | `master` | `orb-one-production` | `PRODUCTION_DEPLOY_ENV_FILE`이 가리키는 호스트 파일 | 허용된 `vX.Y.Z` 태그 push |

배포 호스트, SSH 계정과 호스트 경로는 저장소에 직접 기록하지 않습니다. GitHub
`development`와 `production` Environment에 각각 Tailscale OAuth 자격 증명
(`TS_OAUTH_CLIENT_ID`, `TS_OAUTH_SECRET`)과 접속·경로 secret을 등록합니다.
접속·경로 secret은 환경에 따라 `DEV_` 또는 `PRODUCTION_`으로 시작하며, 접미사는
`TAILSCALE_HOST`, `SSH_USER`, `SSH_PORT`, `SSH_PRIVATE_KEY`, `SSH_KNOWN_HOSTS`,
`DEPLOY_DIR`, `DEPLOY_ENV_FILE`입니다. 러너의 Tailscale 태그는 각각
`DEV_TAILSCALE_TAGS`, `PRODUCTION_TAILSCALE_TAGS` Environment variable로 관리합니다.
배포 단계의 GHCR 인증에는 `packages: read` 권한의 실행별 `GITHUB_TOKEN`을 사용합니다.
원격의 임시 Docker 인증 설정은 이미지 pull 이후 정리합니다.

Jetson의 개발 및 운영 배포 소스는 서로 다른 디렉터리에 두고, 호스트 전용 환경파일과
secret도 환경별 설정 디렉터리에 분리합니다. CD workflow는 `docker-compose.yml`과
`docker-compose.image.yml`을 명시적으로 지정하므로 이전 실행 디렉터리나 `COMPOSE_FILE`
환경변수에 의존하지 않습니다.

두 환경 파일에는 서로 다른 `APP_HOST_PORT`, `MANAGEMENT_HOST_PORT`, `DB_HOST_PORT`,
DB credentials, `AUTH_JWT_SECRET`, CAPTCHA secret file을 설정해야 합니다. 운영 secret을
개발 환경과 공유하지 않습니다. 관리 포트는 loopback 바인딩을 유지하고 Cloudflare
Tunnel ingress에는 연결하지 않습니다.

운영 DB 계정은 역할별로 분리합니다. `orbone_prod`는 애플리케이션의 DML 전용 계정,
`orb_migrate`는 명시적으로 실행하는 Flyway 전용 계정, `orb_admin`은 `orbone` schema
관리 계정이며 MariaDB `root`는 초기화와 비상 복구에만 사용합니다. 운영 환경에서는
`SPRING_FLYWAY_ENABLED=false`를 유지하므로 일반 애플리케이션 기동이 schema를
변경하지 않습니다.

최초 운영 DB 역할 구성 시 비밀번호를 shell history에 직접 적지 말고 환경 변수로
일시 주입한 뒤 다음 스크립트를 실행합니다.

```bash
read -rsp "orb_admin password: " ORB_ADMIN_PASSWORD && echo
read -rsp "orb_migrate password: " ORB_MIGRATE_PASSWORD && echo
export ORB_ADMIN_PASSWORD ORB_MIGRATE_PASSWORD
./scripts/bootstrap-production-db-roles.sh /absolute/path/to/.env.production.docker
unset ORB_ADMIN_PASSWORD ORB_MIGRATE_PASSWORD
```

Flyway migration도 일반 서버 기동과 분리하여 실행합니다.

```bash
read -rsp "orb_migrate password: " ORB_MIGRATE_PASSWORD && echo
export ORB_MIGRATE_PASSWORD
./scripts/run-production-migrations.sh /absolute/path/to/.env.production.docker
unset ORB_MIGRATE_PASSWORD
```

운영 환경파일은 `.env.production.docker.example`을 복사한 뒤 실제 운영 도메인과
비밀값으로 교체합니다. 예시 포트 `8085`와 `3308`은 현재 개발 포트 `8083`과
`3307`의 충돌을 피하기 위한 값이며 필요하면 변경할 수 있습니다. 운영 API 포트는
loopback에만 bind하고 운영 API용 Cloudflare Tunnel ingress에 연결합니다.
`APP_CORS_ALLOWED_ORIGINS`와 `CAPTCHA_ALLOWED_HOSTNAMES`에는
API 주소가 아니라 브라우저가 실제로 접속하는 운영 프론트엔드 주소를 설정합니다.
`APP_CORS_MAX_AGE_SECONDS`는 성공한 preflight의 브라우저 캐시 시간이며 기본값은
`3600`초입니다.

개발 환경을 필요할 때만 켜고 끄는 명령은 다음과 같습니다.

```bash
bash scripts/dev-stack-control.sh off
bash scripts/dev-stack-control.sh on
```

개발 환경 컨테이너를 생성하거나 새 이미지로 갱신할 때는 GitHub Actions의
`dev-deploy` workflow (`.github/workflows/deploy-dev-hosted.yml`)를 `dev`
branch에서 실행합니다. GitHub-hosted runner가 검증된 ARM64 이미지를 GHCR에 게시한
뒤 Tailscale과 SSH를 통해 이미지 digest로 배포합니다. 원격 서버에는 애플리케이션
소스 코드를 복사하지 않으며 기존 환경파일과 DB volume은 교체하지 않습니다. 단순
`start`는 기존 이미지와 컨테이너를 다시 시작하며 애플리케이션을 갱신하지 않습니다.

GitHub Actions의 `dev-on`과 `dev-off`도 `dev` branch에서 수동 실행합니다.
두 workflow는 GitHub-hosted runner에서 Tailscale과 SSH를 통해 개발 Compose project
`orb-one-server`의 기존 `orbone-server` 앱과 `orbone-mariadb` DB 컨테이너를 함께
제어합니다. `dev-off`는 앱을 먼저 정상 종료한 뒤 DB를 중지하며 컨테이너와 DB volume은
보존합니다. `dev-on`은 DB를 먼저 시작하고 health check가 통과한 뒤 앱을 시작해
비공개 관리 포트의 DB readiness와 주 API 포트의 응답을 함께 확인합니다.

이미 전체 stack이 원하는 상태라면 재시작하지 않고 상태만 확인합니다. 기존
컨테이너가 없거나 중복되어 대상을 특정할 수 없으면 제어를 거부하며, 컨테이너가
없을 때는 먼저 `dev-deploy`를 실행해야 합니다. on/off는 build, pull, 컨테이너
재생성 또는 별도 migration 명령을 실행하지 않습니다. 앱의 기존 시작 설정(Flyway
등)은 그대로 적용됩니다. 세 workflow와 운영 배포는 같은 concurrency group을
사용하므로 동시에 실행되지 않습니다. GitHub-hosted runner의 Tailscale 연결과 SSH
자격 증명은 실행마다 정리하며 Cloudflare Tunnel은 on/off 대상에 포함되지 않습니다.

새 수동 workflow는 GitHub 기본 branch인 `master`에도 반영된 뒤 Actions 메뉴에
표시됩니다. 최초 도입 시에는 `dev` 검증 후 정식 release 절차로 `master`까지
승격합니다.

#### 운영 배포와 복구

1. GitHub Actions의 `production-deploy-hosted`를 `master`에서 수동 실행합니다.
   이 실행은 Tailscale·SSH, 운영 환경 파일, Flyway 비활성 및 현재 이미지 보존만
   확인하며 이미지 게시나 컨테이너 교체를 하지 않습니다.
2. 릴리스 코드·버전을 `master`에 반영하고 Server CI를 통과시킵니다. 관리자 권한의
   GitHub CLI와 PowerShell 7에서 아래 명령으로 배포를 미리 확인합니다.
3. 배포 승인 및 `PRODUCTION_HOSTED_DEPLOY_ENABLED=true` 확인 후 같은 명령에
   `-Apply`를 붙입니다. 도구가 해당 태그 하나만 `production`에 허용하고 푸시합니다.
   `master` push만으로는 운영 앱을 교체하지 않습니다.
4. 배포 기록의 커밋·이미지 digest와 실제 컨테이너를 대조하고, 내부 readiness와
   공개 API 응답을 확인합니다. 운영 배포는 앱 컨테이너만 교체하므로 DB는 유지되지만,
   단일 앱이 다시 준비될 때까지 공개 API가 잠시 응답하지 않을 수 있습니다.

```powershell
git fetch --no-tags origin master
pwsh -File ./scripts/production-release.ps1 -Tag v0.3.10
# 배포를 시작하려면 위 명령에 -Apply 추가
```

버전 하한(기본값: `0.3.5` 초과)과 차단할 정확한 태그 목록은
[`production-release-policy.json`](scripts/production-release-policy.json)에 두고,
도구는 최신 원격 `master`에 커밋된 정책을 읽습니다. 예를 들어 목록에
`"v0.3.8"`을 추가하면 새 릴리스에서 해당 버전을 차단합니다. 이미 허용한 태그는
정책 반영 후 `-Tag v0.3.8 -RevokeExcluded -Apply`로 해당 운영 허용 규칙만
제거합니다. Git 태그와 다른 규칙은 유지되며 이미 시작된 배포는 중단하지 않습니다.
태그 푸시가 실패하면 로컬 태그와 추가된 허용 규칙을 확인한 뒤 다시 실행합니다.

기동 또는 readiness 검증이 실패하면 직전 이미지로 앱만 자동 복구를 시도합니다.
자동 복구가 실패했다면 이전에 보관한 이미지 또는 `docker image load -i`로 복원한
백업의 이미지 ID를 확인한 뒤, 서버에서 다음과 같이 앱만 교체합니다. 실제 운영 경로와
환경 파일은 호스트에서 확인해 쉘 변수로 지정합니다.

```bash
docker image inspect "$ROLLBACK_IMAGE" >/dev/null &&
ORBONE_SERVER_IMAGE="$ROLLBACK_IMAGE" \
docker compose \
  -f "$PRODUCTION_DEPLOY_DIR/docker-compose.yml" \
  -f "$PRODUCTION_DEPLOY_DIR/docker-compose.image.yml" \
  -p orb-one-production \
  --env-file "$PRODUCTION_DEPLOY_ENV_FILE" up -d --no-build --no-deps orbone-server
```

수동 복구 후에는 readiness와 공개 API를 다시 확인합니다. 실제 기동 이미지와
`.deployment-image`·`.deployment-revision` 기록이 다르면 다음 배포 전에 복구 상태를
확인하고 기록을 맞춥니다.

## Project Structure

```txt
src/main/java/com/orbone/server/
  auth/        인증, JWT, CAPTCHA, 인증 감사 로그
  common/      공통 오류, 보안, Rate Limit
  global/      전역 설정
  user/        사용자 API
  group/       그룹 도메인
  problem/     전역 문제 카탈로그
  practice/    연습 도메인
  problemset/  문제집 도메인
  solution/    풀이 도메인
```

주요 파일:

- `src/main/java/com/orbone/server/auth/controller/AuthController.java`: 인증 API controller
- `src/main/java/com/orbone/server/auth/config/SecurityConfig.java`: Spring Security 설정
- `src/main/java/com/orbone/server/global/config/SwaggerConfig.java`: Swagger/OpenAPI 설정
- `src/main/java/com/orbone/server/user/controller/UserController.java`: 사용자 API controller
- `src/main/resources/application.properties`: Spring Boot 설정
- `src/main/resources/application-mock.properties`: Mock profile 설정
- `src/main/resources/application-db.properties`: DB profile 설정
- `src/main/resources/db/migration/`: Flyway migration SQL
- `docs/audit-log-operations.md`: 보안 감사 로그 보존·검색·점검 절차
- `docs/secret-scanning.md`: Git 이력 민감정보 검사 및 탐지 대응 절차

## Environment Variables

로컬 환경 파일은 `.env.example`을 참고해서 만듭니다.

```bash
cp .env.example .env
```

DB profile 실행에 필요한 핵심 환경변수:

```txt
APP_CORS_ALLOWED_ORIGINS=http://localhost:5173
DB_URL=jdbc:mariadb://localhost:3306/orbone
DB_USERNAME=change_this_db_username
DB_PASSWORD=change_this_db_password
AUTH_JWT_SECRET=change_this_jwt_secret_at_least_32_chars
```

Docker의 DB 초기화, CAPTCHA secret 파일, 보안 Cookie, CSRF, Rate Limit, 감사 로그 설정은 `.env.docker.example`을 참고합니다.
애플리케이션이 지원하는 전체 기본값과 매핑은 `src/main/resources/application.properties`에 있습니다.

주의:

- `.env`는 로컬 전용 파일이며 커밋되지 않습니다.
- `.env.docker`는 Docker Compose 실행용 로컬 파일이며 커밋되지 않습니다.
- 공유 가능한 예시는 `.env.example`, `.env.docker.example`에만 작성합니다.
- `AUTH_JWT_SECRET`은 32자 이상이어야 하며 실제 서비스 값은 repository, Jira, PR, 채팅에 공유하지 않습니다.
- Spring Boot는 `.env` 파일을 자동으로 읽지 않습니다.
- 실제 실행 환경에서는 OS 환경변수, systemd EnvironmentFile, Docker 환경변수, 또는 Spring 설정 파일을 통해 값을 주입해야 합니다.

## API Documentation

로컬 실행 후 Swagger UI는 다음 주소에서 확인할 수 있습니다.

```txt
http://localhost:8080/swagger-ui.html
```

포트를 `8083`으로 실행했다면 다음 주소를 사용합니다.

```txt
http://localhost:8083/swagger-ui.html
```

OpenAPI JSON은 다음 주소에서 확인할 수 있습니다.

```txt
http://localhost:8080/v3/api-docs
```

모든 API 응답 형식은 `application/json`입니다. 클라이언트는 `Accept: application/json` 또는 `*/*`를 사용해야 합니다. JSON과 호환되지 않는 응답 형식을 요청하면 컨트롤러 실행 전에 본문 없는 `406 Not Acceptable` 응답을 반환합니다.

## API Status

### Auth

| Method | Path | Status |
| --- | --- | --- |
| GET | `/auth/csrf` | Mock / DB implemented |
| POST | `/auth/register` | Mock / DB implemented |
| POST | `/auth/login` | Mock / DB implemented |
| POST | `/auth/refresh` | Mock / DB implemented |
| POST | `/auth/logout` | Mock / DB implemented |

### User

| Method | Path | Status |
| --- | --- | --- |
| GET | `/users/me` | Mock / DB implemented |
| GET | `/users/me/groups` | Mock / DB implemented |
| PATCH | `/users/me` | Mock / DB implemented |
| PATCH | `/users/me/password` | Mock / DB implemented |
| DELETE | `/users/me` | Mock / DB implemented |

### Group

| Method | Path | Description | Authentication | Status |
| --- | --- | --- | --- | --- |
| POST | `/groups` | 인증된 사용자를 OWNER로 하여 그룹 생성 | `access_token` Cookie | Mock / DB implemented |
| GET | `/groups` | 전체 그룹 목록 조회 | `access_token` Cookie | Mock / DB implemented |
| GET | `/groups/{groupId}` | 그룹 기본 정보와 멤버 목록 조회 | `access_token` Cookie | Mock / DB implemented |
| PATCH | `/groups/{groupId}` | OWNER가 그룹 이름 수정 | `access_token` Cookie | Mock / DB implemented |
| POST | `/groups/{groupId}/members` | 인증된 사용자를 그룹 멤버로 가입 | `access_token` Cookie | Mock / DB implemented |
| DELETE | `/groups/{groupId}/members/me` | 인증된 사용자가 그룹에서 탈퇴 | `access_token` Cookie | Mock / DB implemented |
| DELETE | `/groups/{groupId}/members/{memberId}` | OWNER가 다른 현재 그룹 멤버를 강퇴 | `access_token` Cookie | Mock / DB implemented |
| PATCH | `/groups/{groupId}/owner` | OWNER가 현재 멤버에게 소유권 이전 | `access_token` Cookie | Mock / DB implemented |
| DELETE | `/groups/{groupId}` | OWNER만 남은 그룹을 폐쇄 | `access_token` Cookie | Mock / DB implemented |

그룹 API는 access token Cookie 인증과 DB profile에서 활성 사용자 검증을 요구합니다.
그룹 생성·가입·탈퇴의 사용자 식별자는 요청 body/path가 아닌 인증 principal에서 가져옵니다.

### Problem

| Method | Path | Description | Authentication | Status |
| --- | --- | --- | --- | --- |
| GET | `/problems?page=&size=` | 문제 번호 오름차순의 페이지 단위 문제 목록 조회 | `access_token` Cookie | Mock / DB implemented |
| GET | `/problems/{problemId}` | 문제 제공자·문제 번호·난이도 등 상세 조회 | `access_token` Cookie | Mock / DB implemented |

문제 목록은 `page`(0부터 시작, 기본값 0)와 `size`(기본값 20, 최대 100)를 query parameter로 받습니다.
문제 번호는 `externalProblemId` 문자열 오름차순으로, 같은 번호는 `provider` 오름차순으로 정렬합니다.
`difficulty`는 제공자별 원본 값이며, 아직 입력되지 않은 문제는 `null`입니다.

### Admin Problem

| Method | Path | Description | Authentication | Status |
| --- | --- | --- | --- | --- |
| POST | `/admin/problems` | 전역 문제 카탈로그에 문제 등록 | `access_token` Cookie + global `ADMIN` | DB implemented |
| PUT | `/admin/problems/{problemId}` | 전역 문제 카탈로그 정보 전체 수정 | `access_token` Cookie + global `ADMIN` | DB implemented |
| DELETE | `/admin/problems/{problemId}` | 전역 문제 카탈로그에서 문제 삭제 | `access_token` Cookie + global `ADMIN` | DB implemented |

전역 `ADMIN`은 문제 카탈로그 관리 권한이며, 그룹의 `OWNER` 권한과 분리됩니다.

### Problem Set

| Method | Path | Description | Authentication | Status |
| --- | --- | --- | --- | --- |
| GET | `/groups/{groupId}/problem-sets` | 그룹 멤버가 문제집 목록 조회 | `access_token` Cookie | Mock / DB implemented |
| GET | `/groups/{groupId}/problem-sets/{problemSetId}` | 그룹 멤버가 문제집 상세 조회 | `access_token` Cookie | Mock / DB implemented |
| POST | `/groups/{groupId}/problem-sets` | 문제집 생성 | `access_token` Cookie | Mock / DB implemented |
| PUT | `/groups/{groupId}/problem-sets/{problemSetId}` | 문제집 이름과 문제 목록을 전체 교체 방식으로 수정 | `access_token` Cookie | Mock / DB implemented |
| PATCH | `/groups/{groupId}/problem-sets/{problemSetId}` | 문제 목록을 유지하고 문제집 이름만 수정 | `access_token` Cookie | Mock / DB implemented |
| POST | `/groups/{groupId}/problem-sets/{problemSetId}/problems` | 기존 문제집에 문제를 추가 | `access_token` Cookie | Mock / DB implemented |
| GET | `/groups/{groupId}/problem-sets/{problemSetId}/problems/draw` | 문제집 전체에서 추첨 미리보기 | `access_token` Cookie + 그룹 멤버 | DB implemented |
| PATCH | `/groups/{groupId}/problem-sets/{problemSetId}/problems` | 문제 연결 추가·삭제·교체를 원자적으로 일괄 반영 | `access_token` Cookie | Mock / DB implemented |
| PATCH | `/groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}` | 문제집의 문제 UUID 교체 | `access_token` Cookie | Mock / DB implemented |
| DELETE | `/groups/{groupId}/problem-sets/{problemSetId}/problems/{problemId}` | 문제집에서 문제 제거 | `access_token` Cookie | Mock / DB implemented |
| DELETE | `/groups/{groupId}/problem-sets/{problemSetId}` | 생성자 또는 OWNER가 문제집과 연결 항목을 삭제 | `access_token` Cookie | Mock / DB implemented |

문제집 API는 access token Cookie 인증과 DB profile의 활성 사용자 검증을 요구합니다.
생성자·수정/문제 추가·삭제 요청자의 식별자는 요청 body나 path가 아닌 인증 principal에서 가져옵니다.
문제집 생성·전체 수정·문제 추가 요청은 `problemIds`로 기존 전역 문제를 참조합니다. 미등록 UUID는 `404 PROBLEM_NOT_FOUND`, 지원이 종료된 `problems` 요청 필드는 `400 INVALID_FIELD`를 반환합니다. 응답의 `problems` 목록은 그대로 유지합니다.
기존 전역 문제의 메타데이터는 그룹 API 요청으로 변경되지 않으며 관리자 API에서만 수정할 수 있습니다.
mock profile은 상태를 저장하지 않으므로 각 요청에 독립적인 응답을 반환합니다.

#### 문제집 문제 추첨 계약 (ORBONE-200)

추첨 API는 그룹 소속과 연습 상태를 확인할 수 있는 `db` 프로필에서 제공됩니다.
`count`(1~20)는 필수이며
`provider`, `difficulty`, `practiceId`, `excludeProblemIds`는 선택입니다.
`difficulty`를 지정할 때는 `provider`가 필요하고, 여러 UUID를 제외할 때는
`excludeProblemIds` 쿼리 키를 반복합니다. `practiceId`를 지정하면 같은 그룹의 해당 연습에
이미 등록된 문제도 후보에서 제외합니다.

성공 시 `200 OK`와 `Cache-Control: no-store`를 반환합니다.
응답의 `items`에는 문제집 전체 후보에서 중복 없이 뽑은 기존 `ProblemResponse`가
정확히 `count`개 들어갑니다. 후보가 부족하면 `409 INSUFFICIENT_PROBLEM_CANDIDATES`를 반환합니다.
수동 선택과 추첨 결과는 예약 없이 UUID만 모아 기존 연습 생성 또는 문제 추가 POST의
`problemIds`로 확정합니다.
요청·응답과 저장 예시는 [문제 추첨 연동 가이드](docs/problem-draw.md)를 참고하세요.

### Practice

| Method | Path | Description | Authentication | Status |
| --- | --- | --- | --- | --- |
| GET | `/groups/{groupId}/practices` | 현재 그룹 멤버가 연습 목록을 시작 시각 내림차순으로 조회 | `access_token` Cookie | Mock / DB implemented |
| GET | `/groups/{groupId}/practices/{practiceId}` | 현재 그룹 멤버가 연습 정보와 포함된 문제 목록을 조회 | `access_token` Cookie | Mock / DB implemented |
| POST | `/groups/{groupId}/practices` | 연습 생성 | `access_token` Cookie | Mock / DB implemented |
| PUT | `/groups/{groupId}/practices/{practiceId}` | 현재 그룹 멤버가 종료 전 연습의 이름·기간 수정 | `access_token` Cookie | Mock / DB implemented |
| POST | `/groups/{groupId}/practices/{practiceId}/problems` | 현재 그룹 멤버가 종료 전 연습에 문제 등록 | `access_token` Cookie | Mock / DB implemented |
| DELETE | `/groups/{groupId}/practices/{practiceId}/problems/{problemId}` | 현재 그룹 멤버가 종료 전 연습에서 문제 제거 | `access_token` Cookie | Mock / DB implemented |
| DELETE | `/groups/{groupId}/practices/{practiceId}` | 생성자 또는 OWNER가 연습과 연결 항목을 삭제 | `access_token` Cookie | Mock / DB implemented |

연습 API는 access token Cookie 인증과 DB profile의 활성 사용자 검증을 요구합니다. 생성자·수정/문제 추가·삭제 요청자의 식별자는 요청 body나 path가 아닌 인증 principal에서 가져옵니다.
연습 생성·문제 추가도 `problemIds`를 사용합니다. 그룹의 문제 연결 작업은 전역 카탈로그를 생성하거나 수정하지 않습니다.

### Solution

| Method | Path | Description | Authentication | Status |
| --- | --- | --- | --- | --- |
| POST | `/solutions` | 인증된 사용자의 풀이 등록 | `access_token` Cookie | Mock / DB implemented |
| PUT | `/solutions/{solutionId}` | 작성자 본인이 풀이 수정 | `access_token` Cookie | Mock / DB implemented |
| DELETE | `/solutions/{solutionId}` | 풀이 삭제 예약 (5분 뒤 물리 삭제) | `access_token` Cookie | Mock / DB implemented |
| POST | `/solutions/{solutionId}/restore` | 삭제 예약 풀이 복구 (5분 이내) | `access_token` Cookie | Mock / DB implemented |
| GET | `/solutions?page=&size=` | 풀이 목록 조회 (최신 수정순) | `access_token` Cookie | Mock / DB implemented |
| GET | `/solutions/{solutionId}` | 풀이 상세 조회 | `access_token` Cookie | Mock / DB implemented |

풀이 API는 access token Cookie 인증과 DB profile의 활성 사용자 검증을 요구합니다. 작성자·조회자의 식별자는 인증 principal에서 가져옵니다.
목록은 최신 수정 시각 순으로 정렬하며, `page`(0부터 시작)와 `size`(기본값 20, 최대 100)를 받습니다.
등록·수정 요청의 `code`는 UTF-8 기준 최대 32KiB입니다. 등록은 사용자별 분당 3회·시간당 20회·일당 100회, 수정은 분당 10회·시간당 120회·일당 500회로 제한하며 초과 시 `429 RATE_LIMITED`와 `Retry-After` 헤더를 반환합니다.

## Error Responses

오류 응답은 `code`, `message`, `timestamp`, `requestId`를 공통으로 제공하며, 입력 검증 실패 시 `fieldErrors`가 추가될 수 있습니다.

| HTTP | 대표 코드 | 의미 |
| --- | --- | --- |
| 400 | `INVALID_FIELD`, `MALFORMED_REQUEST`, `CAPTCHA_INVALID` | 요청 값·본문·CAPTCHA 검증 실패 |
| 401 | `UNAUTHENTICATED`, `INVALID_CREDENTIALS`, `INVALID_REFRESH_TOKEN` | 인증 정보 없음 또는 인증·토큰 검증 실패 |
| 403 | `FORBIDDEN`, `GROUP_OWNER_REQUIRED`, `PROBLEM_SET_FORBIDDEN`, `PRACTICE_FORBIDDEN` | 인증됐지만 작업 권한 없음 |
| 404 | `*_NOT_FOUND`, `PROBLEM_NOT_IN_SET`, `PROBLEM_NOT_IN_PRACTICE` | 대상 리소스 또는 연결 항목 없음 |
| 409 | `DUPLICATE_*`, `USER_OWNS_GROUP`, `GROUP_NOT_EMPTY`, `PRACTICE_ALREADY_ENDED` | 현재 리소스 상태와 요청이 충돌 |
| 429 | `RATE_LIMITED` | 요청 횟수 제한 초과 (`Retry-After` 헤더 제공) |
| 500 | `INTERNAL_SERVER_ERROR` | 처리하지 못한 서버 오류; `requestId`로 로그 추적 |

API별 정확한 오류 매핑과 메시지는 [docs/error-codes.md](docs/error-codes.md)를 참고합니다.

## Mock API

`mock` profile에서는 DB 연결 없이 인증 API 흐름을 확인할 수 있습니다.
로그인과 토큰 갱신은 고정된 Mock 사용자 ID로 서명된 Access Token Cookie를 발급합니다.

```txt
Mock user id: 550e8400-e29b-41d4-a716-446655440000
Mock user email: user@example.com
Mock user nickname: orbone-user
```

### Login

```bash
curl -i -c cookies.txt -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"password"}'
```

응답 예시:

```json
{
  "message": "Login successful"
}
```

로그인 성공 시 `access_token`, `refresh_token` Cookie가 발급됩니다.
Mock login은 요청 형식 검증만 수행하며 실제 계정 비밀번호 검증은 하지 않습니다.

### Register

```bash
curl -i -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"test@example.com","password":"password123!","nickname":"tester"}'
```

응답 예시:

```json
{
  "message": "Registration successful"
}
```

### Refresh

```bash
curl -i -b cookies.txt -c cookies.txt -X POST http://localhost:8080/auth/refresh
```

응답 예시:

```json
{
  "message": "Token refreshed"
}
```

Mock refresh는 새 `access_token`, `refresh_token` Cookie를 다시 발급합니다.

### Logout

```bash
curl -i -b cookies.txt -c cookies.txt -X POST http://localhost:8080/auth/logout
```

응답 예시:

```json
{
  "message": "Logout successful"
}
```

### Get current user

```bash
curl -i -b cookies.txt -X GET http://localhost:8080/users/me
```

응답 예시:

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "email": "user@example.com",
  "nickname": "orbone-user"
}
```

`/users/me`는 유효한 `access_token` Cookie가 필요합니다.
인증 Cookie가 없거나 유효하지 않으면 `UNAUTHENTICATED` 응답을 반환합니다.

### Change password

```bash
curl -i -b cookies.txt -X PATCH http://localhost:8080/users/me/password \
  -H "Content-Type: application/json" \
  -d '{"currentPassword":"password","newPassword":"newPassword123!"}'
```

응답 예시:

```json
{
  "message": "Password changed successfully"
}
```

Mock password change는 요청 형식과 인증 Cookie만 검증하며 실제 비밀번호 변경은 수행하지 않습니다.
공통 인증 오류 코드는 [docs/error-codes.md](docs/error-codes.md)를 참고합니다.

## Database / Migration

기본 profile은 `mock`이며, DB 연결 없이 Mock API를 실행할 수 있도록 DataSource 자동 설정을 제외합니다.

```properties
spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration
```

DB를 사용하는 실행은 `db` profile을 사용합니다.

```bash
SPRING_PROFILES_ACTIVE=db ./mvnw spring-boot:run
```

`db` profile에서는 MariaDB 10.11과 Flyway를 이용해 DB schema를 관리합니다.

| Version | Scope |
| --- | --- |
| V1 | 사용자·Refresh Token |
| V2 | 그룹·그룹 멤버 |
| V3 | 문제집 |
| V4 | 연습 |
| V5~V6 | 전역 문제 카탈로그·그룹 관계 정합성·난이도 |
| V7~V8 | 풀이·삭제 유예·조회 인덱스 |
| V9 | 전역 관리자 역할 |
| V10 | 회원탈퇴 시 풀이 CASCADE 삭제 |

적용된 migration은 수정하지 않고 새 버전을 추가합니다.

## Testing

테스트는 Spring Boot Test 기반으로 실행합니다.

```bash
./mvnw verify
```

`verify`는 단위·통합 테스트와 포맷 검증을 실행합니다. Docker가 필요한 MariaDB 통합 테스트는 실행 환경에서 Docker를 사용할 수 있어야 합니다.

## Formatting

Java 코드 포맷과 소스 파일 기본 규칙은 Spotless와 `.editorconfig`로 관리합니다.

```bash
./mvnw spotless:check
```

포맷 위반은 다음 명령으로 자동 수정합니다.

```bash
./mvnw spotless:apply
```

기본 소스 파일 규칙은 UTF-8, LF, final newline, trailing whitespace 제거입니다.
SQL 파일도 동일한 기본 규칙을 적용하며, 현재 `V1__create_auth_tables.sql`은 checksum 보호를 위해 포맷 대상에서 제외합니다.

## License

이 프로젝트는 [MIT License](LICENSE.md)에 따라 배포됩니다.
