package com.campus.erp.school;

import com.campus.erp.logging.RequestMdc;
import com.campus.erp.security.AppUserDetails;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Puts the signed-in user's school into {@link SchoolContext}. The value comes from the user row
 * loaded for this request. A client school id is ignored.
 */
@Component
public class SchoolResolutionFilter extends OncePerRequestFilter {

    public static final String ROLE_SUPER_ADMIN = "ROLE_SUPER_ADMIN";

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof AppUserDetails user) {
                boolean superAdmin = user.getAuthorities().stream()
                        .anyMatch(authority -> ROLE_SUPER_ADMIN.equals(authority.getAuthority()));
                SchoolContext.setPlatformSuperAdmin(superAdmin);
                SchoolContext.setSchoolId(user.getSchoolId());
                RequestMdc.putSchoolId(user.getSchoolId());
            }
            filterChain.doFilter(request, response);
        } finally {
            SchoolContext.clear();
        }
    }
}
