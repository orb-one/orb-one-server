-- Group 도메인 테이블 생성

CREATE TABLE user_group (
    id         CHAR(36)     NOT NULL,
    name       VARCHAR(100) NOT NULL,
    owner_id   CHAR(36)     NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE TABLE user_group_member (
    id        CHAR(36)  NOT NULL,
    group_id  CHAR(36)  NOT NULL,
    user_id   CHAR(36)  NOT NULL,
    role      TINYINT   NOT NULL, -- 0: 일반(MEMBER), 1: 관리자(ADMIN), 2: 소유자(OWNER)
    joined_at DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_user_group_member_group_user UNIQUE (group_id, user_id),
    CONSTRAINT fk_user_group_member_group FOREIGN KEY (group_id) REFERENCES user_group (id)
);
