-- 풀이(ProblemSolution) 테이블 생성.
-- created_at/updated_at을 제외한 나머지 컬럼은 NULL을 허용한다 (등록 API 자체는
-- problemId/language/code를 필수로 받지만, DB 컬럼 자체는 유연하게 열어둠).

CREATE TABLE problem_solution (
    id            CHAR(36)  NOT NULL,
    user_id       CHAR(36)  NOT NULL,
    problem_id    CHAR(36)  NOT NULL,
    is_solved     BOOLEAN   NULL,
    is_draft      BOOLEAN   NULL,
    language      VARCHAR(30) NULL,
    memory_usage  INT       NULL,
    time_elapsed  INT       NULL,
    code          TEXT      NULL,
    solution      TEXT      NULL,
    created_at    DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_problem_solution_user FOREIGN KEY (user_id) REFERENCES `user` (id),
    CONSTRAINT fk_problem_solution_problem FOREIGN KEY (problem_id) REFERENCES problem (problem_id)
);

CREATE INDEX idx_problem_solution_user_id ON problem_solution (user_id);
CREATE INDEX idx_problem_solution_problem_id ON problem_solution (problem_id);
