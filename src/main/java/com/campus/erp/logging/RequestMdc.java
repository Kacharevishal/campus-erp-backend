package com.campus.erp.logging;

import org.slf4j.MDC;

public final class RequestMdc {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String REQUEST_ID = "requestId";
    public static final String SCHOOL_ID = "schoolId";
    public static final String USER_ID = "userId";

    private RequestMdc() {
    }

    public static void putRequestId(String requestId) {
        if (requestId != null && !requestId.isBlank()) {
            MDC.put(REQUEST_ID, requestId);
        }
    }

    public static String getRequestId() {
        return MDC.get(REQUEST_ID);
    }

    public static void putUserId(Long userId) {
        if (userId != null) {
            MDC.put(USER_ID, String.valueOf(userId));
        }
    }

    public static void putSchoolId(Long schoolId) {
        if (schoolId != null) {
            MDC.put(SCHOOL_ID, String.valueOf(schoolId));
        }
    }

    public static void clear() {
        MDC.remove(REQUEST_ID);
        MDC.remove(USER_ID);
        MDC.remove(SCHOOL_ID);
    }
}
