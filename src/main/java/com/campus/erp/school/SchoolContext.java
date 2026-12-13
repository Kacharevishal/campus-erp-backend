package com.campus.erp.school;

/**
 * School for the current request. Set from the signed-in user row, never from a client header.
 */
public final class SchoolContext {

    private static final ThreadLocal<Long> SCHOOL_ID = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> PLATFORM_SUPER_ADMIN = new ThreadLocal<>();

    private SchoolContext() {
    }

    public static void setSchoolId(Long schoolId) {
        SCHOOL_ID.set(schoolId);
    }

    public static Long getSchoolId() {
        return SCHOOL_ID.get();
    }

    public static void setPlatformSuperAdmin(boolean platformSuperAdmin) {
        PLATFORM_SUPER_ADMIN.set(platformSuperAdmin);
    }

    public static boolean isPlatformSuperAdmin() {
        return Boolean.TRUE.equals(PLATFORM_SUPER_ADMIN.get());
    }

    public static void clear() {
        SCHOOL_ID.remove();
        PLATFORM_SUPER_ADMIN.remove();
    }
}
