-- 연습(Practice) 전용 테이블 생성.
-- 문제집(problem_set)과 물리적으로 완전히 분리된 테이블이다.
-- 주의: 파일명의 버전 번호는 예시입니다. 팀 db/migration 폴더의 최신 버전 다음 번호로 맞추세요.

CREATE TABLE practice (
    id         CHAR(36)     NOT NULL,
    group_id   CHAR(36)     NOT NULL,
    name       VARCHAR(100) NOT NULL,
    start_date DATETIME     NOT NULL,
    end_date   DATETIME     NOT NULL,
    created_by CHAR(36)     NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_practice_group FOREIGN KEY (group_id) REFERENCES user_group (id)
);

CREATE TABLE practice_item (
    id          CHAR(36) NOT NULL,
    practice_id CHAR(36) NOT NULL,
    problem_id  CHAR(36) NOT NULL,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_practice_item_practice_problem UNIQUE (practice_id, problem_id),
    CONSTRAINT fk_practice_item_practice FOREIGN KEY (practice_id) REFERENCES practice (id)
);
