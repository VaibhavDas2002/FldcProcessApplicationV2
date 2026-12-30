package com.nic.fldcprocessapplicationv2.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class NoSqlKeywordsValidator
        implements ConstraintValidator<NoSqlKeywords, Object> {

    private static final Pattern DISALLOWED_PATTERN =
            Pattern.compile(
                    "\\b(?:UPDATE|DELETE|DROP|TRUNCATE)\\b",
                    Pattern.CASE_INSENSITIVE
            );

    @Override
    public boolean isValid(
            Object value,
            ConstraintValidatorContext context
    ) {

        // Same as Laravel: null or empty string is allowed
        if (value == null || value.equals("")) {
            return true;
        }

        // Allow only scalar-like Java values
        if (!(value instanceof CharSequence
                || value instanceof Number
                || value instanceof Boolean
                || value instanceof Character)) {
            return false;
        }

        return !DISALLOWED_PATTERN.matcher(value.toString()).find();
    }
}