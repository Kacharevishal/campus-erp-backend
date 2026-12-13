package com.campus.erp.security;

import com.campus.erp.identity.RecordStatus;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.identity.UserAccountRepository;
import com.campus.erp.identity.UserRoleRepository;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserAccountRepository users;
    private final UserRoleRepository userRoles;

    public AppUserDetailsService(UserAccountRepository users, UserRoleRepository userRoles) {
        this.users = users;
        this.userRoles = userRoles;
    }

    @Override
    public AppUserDetails loadUserByUsername(String username) {
        return users.findByEmailIgnoreCase(username).stream()
                .findFirst()
                .map(this::toDetails)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    public AppUserDetails loadById(Long userId) {
        return users.findById(userId)
                .map(this::toDetails)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    private AppUserDetails toDetails(UserAccount user) {
        List<String> roles = userRoles.findRoleCodes(user.getId()).stream()
                .map(code -> code.startsWith("ROLE_") ? code : "ROLE_" + code)
                .toList();
        Long schoolId = user.getSchool() == null ? null : user.getSchool().getId();
        return new AppUserDetails(
                user.getId(),
                schoolId,
                user.getEmail(),
                user.getPhone(),
                user.getPasswordHash(),
                user.getStatus() == RecordStatus.ACTIVE,
                roles,
                userRoles.findPermissionCodes(user.getId()));
    }
}
