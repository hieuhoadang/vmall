package org.vti.dtn2504.usermanager.enums;

public enum UserRole {
    ADMIN,
    USER,
    STAFF,
    SHIPPER;

    public static UserRole from(String role) {
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Role không được để trống");
        }
        try {
            return UserRole.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Role không hợp lệ: chỉ được USER hoặc STAFF");
        }
    }
}
