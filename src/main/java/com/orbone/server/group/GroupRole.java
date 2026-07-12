package com.orbone.server.group;

/**
 * 그룹 내 멤버 권한.
 *
 * 컬럼정의서 기준 {@code user_group_member.role}은 TINYINT로 저장되며 값의 의미는 다음과 같다.
 * <pre>
 *   0 : 일반 사용자 (MEMBER)
 *   1 : 관리자      (ADMIN)
 *   2 : 소유자      (OWNER)
 * </pre>
 * DB 연결 전인 지금은 이 enum이 Mock 응답을 만드는 데만 쓰이지만,
 * 추후 엔티티/DB 연동 시에도 동일한 코드 값을 그대로 사용할 수 있도록 설계했다.
 */
public enum GroupRole {

    MEMBER(0),
    ADMIN(1),
    OWNER(2);

    private final int code;

    GroupRole(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    /**
     * DB에 저장된 TINYINT 코드값으로부터 GroupRole을 찾는다.
     * DB 연동 시 엔티티 <-> enum 변환에 사용될 예정.
     */
    public static GroupRole fromCode(int code) {
        for (GroupRole role : values()) {
            if (role.code == code) {
                return role;
            }
        }
        throw new IllegalArgumentException("알 수 없는 그룹 role 코드입니다: " + code);
    }
}
