-- 회원탈퇴로 사용자가 영구 삭제되면 해당 사용자의 풀이도 함께 영구 삭제한다.
ALTER TABLE problem_solution
    DROP FOREIGN KEY fk_problem_solution_user;

ALTER TABLE problem_solution
    ADD CONSTRAINT fk_problem_solution_user
        FOREIGN KEY (user_id) REFERENCES `user` (id)
        ON DELETE CASCADE;
