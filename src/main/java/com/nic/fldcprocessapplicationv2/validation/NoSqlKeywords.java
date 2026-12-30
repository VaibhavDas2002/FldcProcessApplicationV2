package com.nic.fldcprocessapplicationv2.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = NoSqlKeywordsValidator.class)
@Target({
        ElementType.FIELD,
        ElementType.PARAMETER,
        ElementType.ANNOTATION_TYPE,
        ElementType.TYPE_USE
})
@Retention(RetentionPolicy.RUNTIME)
public @interface NoSqlKeywords {

    String message() default "{restrictedKeywords}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}