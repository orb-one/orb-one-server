package com.orbone.server.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Utf8ByteSizeValidator.class)
public @interface Utf8ByteSize {

  String message() default "UTF-8 바이트 길이가 허용 범위를 초과했습니다.";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  int max();
}
