package com.campus.erp.school;

import com.campus.erp.identity.RecordStatus;

public record SchoolResponse(
        Long id,
        String name,
        String code,
        SchoolLevel level,
        RecordStatus status,
        String timeZone
) {
}
