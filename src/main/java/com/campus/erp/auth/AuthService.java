package com.campus.erp.auth;

import com.campus.erp.common.ApiException;
import com.campus.erp.config.CampusProperties;
import com.campus.erp.identity.RecordStatus;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.identity.UserAccountRepository;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.security.AppUserDetails;
import com.campus.erp.security.AppUserDetailsService;
import com.campus.erp.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserAccountRepository users;
    private final EmployeeRepository employees;
    private final AppUserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordResetCodeRepository resetCodes;
    private final CampusProperties properties;

    public AuthService(
            UserAccountRepository users,
            EmployeeRepository employees,
            AppUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenRepository refreshTokens,
            PasswordResetCodeRepository resetCodes,
            CampusProperties properties) {
        this.users = users;
        this.employees = employees;
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokens = refreshTokens;
        this.resetCodes = resetCodes;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        boolean hasEmail = request.email() != null && !request.email().isBlank();
        boolean hasPhone = request.phone() != null && !request.phone().isBlank();
        if (hasEmail == hasPhone) {
            throw ApiException.badRequest("Enter an email or a phone number");
        }
        List<UserAccount> matches = (hasEmail
                ? users.findByEmailIgnoreCase(request.email().trim().toLowerCase())
                : users.findByPhone(request.phone().trim()))
                .stream()
                .filter(user -> user.getStatus() == RecordStatus.ACTIVE)
                .filter(user -> passwordEncoder.matches(request.password(), user.getPasswordHash()))
                .toList();
        if (matches.isEmpty()) {
            throw ApiException.unauthorized("Email, phone, or password is incorrect");
        }
        if (matches.size() > 1) {
            throw ApiException.conflict("More than one account uses this sign-in");
        }
        return issue(matches.get(0));
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        RefreshToken stored = refreshTokens.findByTokenHash(hash(request.refreshToken()))
                .filter(token -> !token.isRevoked())
                .filter(token -> token.getExpiresAt().isAfter(OffsetDateTime.now()))
                .orElseThrow(() -> ApiException.unauthorized("Sign in required"));
        stored.setRevoked(true);
        UserAccount user = stored.getUser();
        if (user.getStatus() != RecordStatus.ACTIVE) {
            throw ApiException.unauthorized("Sign in required");
        }
        return issue(user);
    }

    @Transactional
    public void logout(RefreshRequest request) {
        refreshTokens.findByTokenHash(hash(request.refreshToken())).ifPresent(token -> token.setRevoked(true));
    }

    @Transactional
    public void requestPasswordReset(String email) {
        if (email == null || email.isBlank()) {
            throw ApiException.badRequest("Enter an email address");
        }
        List<UserAccount> matches = users.findByEmailIgnoreCase(email.trim().toLowerCase()).stream()
                .filter(user -> user.getStatus() == RecordStatus.ACTIVE)
                .toList();
        if (matches.size() != 1) {
            return;
        }
        UserAccount user = matches.get(0);
        resetCodes.findByUserIdAndUsedFalse(user.getId()).forEach(code -> code.setUsed(true));
        String raw = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
        PasswordResetCode code = new PasswordResetCode();
        code.setUser(user);
        code.setCodeHash(passwordEncoder.encode(raw));
        code.setExpiresAt(OffsetDateTime.now().plusMinutes(15));
        code.setUsed(false);
        resetCodes.save(code);
        if (!properties.getMail().isEnabled()) {
            log.info("Password reset code for {} is {}", user.getEmail(), raw);
        }
    }

    @Transactional
    public void confirmPasswordReset(String email, String rawCode, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw ApiException.badRequest("Password must be at least 8 characters");
        }
        List<UserAccount> matches = users.findByEmailIgnoreCase(email == null ? "" : email.trim().toLowerCase());
        if (matches.size() != 1) {
            throw ApiException.badRequest("The reset code is not valid");
        }
        UserAccount user = matches.get(0);
        PasswordResetCode match = resetCodes.findByUserIdAndUsedFalse(user.getId()).stream()
                .filter(code -> code.getExpiresAt().isAfter(OffsetDateTime.now()))
                .filter(code -> passwordEncoder.matches(rawCode == null ? "" : rawCode.trim(), code.getCodeHash()))
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("The reset code is not valid"));
        match.setUsed(true);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
    }

    public AuthResponse.UserInfo me(AppUserDetails current) {
        AppUserDetails fresh = userDetailsService.loadById(current.getId());
        if (!fresh.isEnabled()) {
            throw ApiException.unauthorized("Sign in required");
        }
        return toUserInfo(fresh);
    }

    private AuthResponse issue(UserAccount user) {
        AppUserDetails details = userDetailsService.loadById(user.getId());
        String refresh = UUID.randomUUID().toString();
        RefreshToken row = new RefreshToken();
        row.setUser(user);
        row.setTokenHash(hash(refresh));
        row.setExpiresAt(OffsetDateTime.now().plusDays(properties.getJwt().getRefreshTokenDays()));
        row.setRevoked(false);
        refreshTokens.save(row);
        return new AuthResponse(
                jwtService.generateAccessToken(details),
                refresh,
                jwtService.accessTokenSeconds(),
                AuthResponse.TOKEN_TYPE,
                toUserInfo(details));
    }

    private AuthResponse.UserInfo toUserInfo(AppUserDetails user) {
        String schoolName = null;
        if (user.getSchoolId() != null) {
            schoolName = users.findById(user.getId())
                    .map(account -> account.getSchool() == null ? null : account.getSchool().getName())
                    .orElse(null);
        }
        Employee linked = employees.findByUserId(user.getId()).orElse(null);
        Long linkedEmployeeId = linked == null ? null : linked.getId();
        String employeeName = linked == null ? null : linked.getName();
        long directReports = linkedEmployeeId == null ? 0L : employees.countByReportsToId(linkedEmployeeId);
        return new AuthResponse.UserInfo(
                user.getId(),
                user.getEmail(),
                user.getPhone(),
                user.getRoles(),
                user.getSchoolId(),
                schoolName,
                false,
                user.getPermissions(),
                usernameFrom(user.getEmail(), user.getPhone()),
                linkedEmployeeId,
                employeeName,
                directReports);
    }

    private static String usernameFrom(String email, String phone) {
        if (email != null && !email.isBlank()) {
            int at = email.indexOf('@');
            return at > 0 ? email.substring(0, at) : email.trim();
        }
        if (phone != null && !phone.isBlank()) {
            return phone.trim();
        }
        return "user";
    }

    private static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
