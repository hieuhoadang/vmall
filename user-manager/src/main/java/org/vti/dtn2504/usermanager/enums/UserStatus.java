package org.vti.dtn2504.usermanager.enums;

public enum UserStatus {
    ACTIVE,
    INACTIVE,
    BANNED;

    public static UserStatus from(String status) {
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("Status không được để trống");
        }
        try {
            return UserStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Status không hợp lệ: chỉ được ACTIVE, INACTIVE hoặc BANNED");
        }
    }
}
