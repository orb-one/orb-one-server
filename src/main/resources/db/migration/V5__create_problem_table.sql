-- 외부 문제 제공자와 제공자별 문제 식별자를 포함하는 문제 테이블을 생성한다.
-- problem_set_item, practice_item은 (provider, problem_id) 복합 키로 문제를 참조한다.
--
-- 적용 전제:
-- 기존 item 데이터에는 provider가 없으므로 적용 전에 정리해야 한다.

CREATE TABLE problem (
    provider   VARCHAR(32)  NOT NULL,
    problem_id VARCHAR(128) NOT NULL,
    name       VARCHAR(100) NOT NULL,
    url        VARCHAR(500),
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (provider, problem_id)
);

ALTER TABLE problem_set_item
    DROP INDEX uk_problem_set_item_set_problem,
    MODIFY COLUMN problem_id VARCHAR(128) NOT NULL,
    ADD COLUMN provider VARCHAR(32) NOT NULL AFTER problem_set_id,
    ADD CONSTRAINT uk_problem_set_item_set_provider_problem
        UNIQUE (problem_set_id, provider, problem_id),
    ADD CONSTRAINT fk_problem_set_item_problem
        FOREIGN KEY (provider, problem_id) REFERENCES problem (provider, problem_id);

ALTER TABLE practice_item
    DROP INDEX uk_practice_item_practice_problem,
    MODIFY COLUMN problem_id VARCHAR(128) NOT NULL,
    ADD COLUMN provider VARCHAR(32) NOT NULL AFTER practice_id,
    ADD CONSTRAINT uk_practice_item_practice_provider_problem
        UNIQUE (practice_id, provider, problem_id),
    ADD CONSTRAINT fk_practice_item_problem
        FOREIGN KEY (provider, problem_id) REFERENCES problem (provider, problem_id);
