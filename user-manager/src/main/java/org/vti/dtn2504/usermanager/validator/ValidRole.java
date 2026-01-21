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
@Constraint(validatedBy = RoleValidator.class)
public @interface ValidRole {

    String message() default "Role không hợp lệ. Chỉ chấp nhận: USER, STAFF, ADMIN";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

}
 class RoleValidator implements ConstraintValidator<ValidRole, String> {
    private static final Set<String> ALLOWED_ROLES = Set.of("USER", "STAFF", "ADMIN");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) return false;
        return ALLOWED_ROLES.contains(value.trim().toUpperCase());
    }
}
