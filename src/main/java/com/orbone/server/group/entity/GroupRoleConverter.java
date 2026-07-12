package com.orbone.server.group.entity;

import com.orbone.server.group.GroupRole;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * GroupRole(enum) <-> DB의 TINYINT 코드값(0/1/2)을 서로 변환해주는 JPA Converter.
 *
 * @Enumerated(ORDINAL)을 쓰면 enum 선언 순서가 바뀌었을 때 DB 값 의미가 조용히 틀어질 위험이 있어서,
 * GroupRole에 이미 정의된 명시적 code 값(getCode/fromCode)을 그대로 사용하는 Converter를 별도로 둔다.
 */
@Converter(autoApply = true)
public class GroupRoleConverter implements AttributeConverter<GroupRole, Integer> {

    @Override
    public Integer convertToDatabaseColumn(GroupRole attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public GroupRole convertToEntityAttribute(Integer dbData) {
        return dbData == null ? null : GroupRole.fromCode(dbData);
    }
}
