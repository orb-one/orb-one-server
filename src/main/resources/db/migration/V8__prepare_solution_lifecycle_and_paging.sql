-- 풀이 삭제 유예와 최신 수정순 페이지 조회를 준비한다.
-- delete_scheduled_at이 NULL이 아니면 삭제 대기 상태이며, 조회 결과에서 즉시 제외한다.

ALTER TABLE problem_solution
    ADD COLUMN delete_scheduled_at DATETIME NULL AFTER updated_at,
    ADD INDEX idx_problem_solution_delete_scheduled_at (delete_scheduled_at),
    ADD INDEX idx_problem_solution_user_updated_at (user_id, updated_at, id),
    ADD INDEX idx_problem_solution_problem_updated_at (problem_id, updated_at, id);
