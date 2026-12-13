package com.campus.erp.school;

import com.campus.erp.common.ApiException;
import com.campus.erp.security.AppUserDetails;
import com.campus.erp.security.CurrentUser;
import org.springframework.stereotype.Component;

@Component
public class SchoolAccess {

    private final SchoolRepository schools;
    private final CurrentUser currentUser;

    public SchoolAccess(SchoolRepository schools, CurrentUser currentUser) {
        this.schools = schools;
        this.currentUser = currentUser;
    }

    public AppUserDetails actor() {
        return currentUser.require();
    }

    public School requireSchool() {
        AppUserDetails actor = actor();
        if (actor.getSchoolId() == null) {
            throw ApiException.notFound("School not found");
        }
        return schools.findById(actor.getSchoolId()).orElseThrow(() -> ApiException.notFound("School not found"));
    }

    public boolean has(String permission) {
        return actor().getPermissions().contains(permission);
    }

    public boolean hasRole(String roleCode) {
        String prefixed = roleCode.startsWith("ROLE_") ? roleCode : "ROLE_" + roleCode;
        return actor().getRoles().contains(prefixed);
    }
}
