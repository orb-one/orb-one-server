-- 문제집(ProblemSet) 전용 테이블 생성.
-- 이전에 문제집/연습이 공유하던 problem_set 테이블(+ type 컬럼 추가 시도)은 폐기하고,
-- 문제집만을 위한 새 테이블로 다시 설계했다. 연습(Practice)은 나중에 별도 테이블로 설계할 예정.
--
-- 주의:
--  1) 파일명의 버전 번호(V3)는 예시입니다. 팀 db/migration 폴더의 최신 버전 다음 번호로 맞추세요.
--  2) 만약 이전에 공유 테이블 방식의 problem_set이 이미 DB에 만들어져 있다면(예: 이전 마이그레이션으로
--     이미 적용됐다면), 이 스크립트를 실행하기 전에 그 테이블을 DROP하거나 별도 마이그레이션으로
--     정리해야 합니다. 아직 실제 DB에 적용된 적이 없다면 이 파일 하나로 충분합니다.

CREATE TABLE problem_set (
    id         CHAR(36)     NOT NULL,
    group_id   CHAR(36)     NOT NULL,
    name       VARCHAR(100) NOT NULL,
    created_by CHAR(36)     NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_problem_set_group FOREIGN KEY (group_id) REFERENCES user_group (id)
);

CREATE TABLE problem_set_item (
    id             CHAR(36) NOT NULL,
    problem_set_id CHAR(36) NOT NULL,
    problem_id     CHAR(36) NOT NULL,
    created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_problem_set_item_set_problem UNIQUE (problem_set_id, problem_id),
    CONSTRAINT fk_problem_set_item_set FOREIGN KEY (problem_set_id) REFERENCES problem_set (id)
);
