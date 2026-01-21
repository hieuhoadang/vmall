package org.vti.dtn2504.usermanager.validator;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Set;

@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = StatusValidator.class)
public @interface ValidStatus {
    String message() default "Status không hợp lệ. Chỉ chấp nhận: ACTIVE, INACTIVE, BANNED";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
 class StatusValidator implements ConstraintValidator<ValidStatus, String> {
    private static final Set<String> ALLOWED_STATUS = Set.of("ACTIVE", "INACTIVE", "BANNED");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) return false;
        return ALLOWED_STATUS.contains(value.trim().toUpperCase());
    }
}
