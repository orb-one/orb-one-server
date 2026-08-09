-- 전역 문제 카탈로그 관리 권한을 사용자 계정에 분리한다.
-- 0: USER, 1: ADMIN. 그룹 멤버 권한은 MEMBER(0), OWNER(2)만 허용한다.

ALTER TABLE `user`
    ADD COLUMN role TINYINT NOT NULL DEFAULT 0 AFTER hashed_passphrase,
    ADD CONSTRAINT chk_user_role CHECK (role IN (0, 1));

ALTER TABLE user_group_member
    ADD CONSTRAINT chk_user_group_member_role CHECK (role IN (0, 2));
