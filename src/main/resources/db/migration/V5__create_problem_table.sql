-- 외부 문제 제공자 정보를 포함하는 정규화된 문제 테이블을 생성한다.
-- problem_set_item, practice_item은 내부 UUID인 problem.id만 참조한다.
--
-- 적용 전제:
-- 기존 problem_set_item, practice_item의 problem_id는 problem 테이블에 없는 임시 UUID였다.
-- 제공자와 외부 문제 식별자를 알 수 없는 기존 item 데이터는 적용 전에 정리해야 한다.

CREATE TABLE problem (
    id                  CHAR(36)     NOT NULL,
    provider            VARCHAR(32)  NOT NULL,
    provider_problem_id VARCHAR(128) NOT NULL,
    name                VARCHAR(100) NOT NULL,
    tier                INT,
    url                 VARCHAR(500),
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_problem_provider_external_id UNIQUE (provider, provider_problem_id)
);

ALTER TABLE problem_set_item
    ADD CONSTRAINT fk_problem_set_item_problem
        FOREIGN KEY (problem_id) REFERENCES problem (id);

ALTER TABLE practice_item
    ADD CONSTRAINT fk_practice_item_problem
        FOREIGN KEY (problem_id) REFERENCES problem (id);
