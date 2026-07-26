-- 정책문서(260722 갱신)의 그룹-사용자 참조 무결성 규칙을 반영한다.
-- 적용 전 user_group.owner_id 및 user_group_member.user_id/group_id의 orphan 데이터를 정리해야 한다.

ALTER TABLE user_group
    ADD CONSTRAINT fk_user_group_owner
        FOREIGN KEY (owner_id) REFERENCES `user` (id)
        ON DELETE RESTRICT;

ALTER TABLE user_group_member
    DROP FOREIGN KEY fk_user_group_member_group;

ALTER TABLE user_group_member
    ADD CONSTRAINT fk_user_group_member_group
        FOREIGN KEY (group_id) REFERENCES user_group (id)
        ON DELETE CASCADE,
    ADD CONSTRAINT fk_user_group_member_user
        FOREIGN KEY (user_id) REFERENCES `user` (id)
        ON DELETE CASCADE;

-- 제공자별 원본 난이도 코드(GOLD_3, D4, LEVEL_2 등)를 보존한다.
-- 난이도 정보가 없는 기존 문제와 제공자는 NULL을 사용한다.
ALTER TABLE problem
    ADD COLUMN difficulty VARCHAR(32) NULL AFTER url;
