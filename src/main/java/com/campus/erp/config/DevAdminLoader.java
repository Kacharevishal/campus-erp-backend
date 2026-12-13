package com.campus.erp.config;

import com.campus.erp.identity.RecordStatus;
import com.campus.erp.identity.Role;
import com.campus.erp.identity.RoleRepository;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.identity.UserAccountRepository;
import com.campus.erp.identity.UserRole;
import com.campus.erp.identity.UserRoleRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class DevAdminLoader implements ApplicationRunner {

    private final UserAccountRepository users;
    private final RoleRepository roles;
    private final UserRoleRepository userRoles;
    private final PasswordEncoder passwordEncoder;
    private final CampusProperties properties;

    public DevAdminLoader(
            UserAccountRepository users,
            RoleRepository roles,
            UserRoleRepository userRoles,
            PasswordEncoder passwordEncoder,
            CampusProperties properties) {
        this.users = users;
        this.roles = roles;
        this.userRoles = userRoles;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        Role superAdmin = roles.findByCode("SUPER_ADMIN")
                .orElseThrow(() -> new IllegalStateException("SUPER_ADMIN role is missing"));
        UserAccount user = new UserAccount();
        user.setEmail(properties.getAdmin().getEmail().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(properties.getAdmin().getPassword()));
        user.setStatus(RecordStatus.ACTIVE);
        users.save(user);

        UserRole link = new UserRole();
        link.setUser(user);
        link.setRole(superAdmin);
        userRoles.save(link);
    }
}
