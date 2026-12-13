package com.campus.erp.school;

import com.campus.erp.auth.RefreshTokenRepository;
import com.campus.erp.audit.AuditLogRepository;
import com.campus.erp.identity.RecordStatus;
import com.campus.erp.identity.RoleRepository;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.identity.UserAccountRepository;
import com.campus.erp.identity.UserRole;
import com.campus.erp.identity.UserRoleRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class SchoolIsolationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private UserRoleRepository userRoles;

    @Autowired
    private RoleRepository roles;

    @Autowired
    private SchoolRepository schools;

    @Autowired
    private AuditLogRepository auditLogs;

    @Autowired
    private RefreshTokenRepository refreshTokens;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void clean() {
        refreshTokens.deleteAll();
        auditLogs.deleteAll();
        userRoles.deleteAll();
        users.deleteAll();
        schools.deleteAll();
    }

    @Test
    void schoolUserCannotOpenAnotherSchool() throws Exception {
        String superToken = login(createPlatformUser("admin@campus.local", "SUPER_ADMIN"), "ChangeMeLocal1");
        long firstId = createSchool(superToken, "Riverdale", "RIVERDALE");
        long secondId = createSchool(superToken, "Hillside", "HILLSIDE");
        assertEquals(2, auditLogs.count());

        School first = schools.findById(firstId).orElseThrow();
        String schoolToken = login(createSchoolUser("meera@riverdale.test", first), "ChangeMeLocal1");

        mvc.perform(get("/api/v1/schools/" + firstId).header("Authorization", "Bearer " + schoolToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("RIVERDALE"));

        mvc.perform(get("/api/v1/schools/" + secondId).header("Authorization", "Bearer " + schoolToken))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/schools")
                        .header("Authorization", "Bearer " + schoolToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Other\",\"code\":\"OTHER\",\"level\":\"SCHOOL\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginDoesNotReturnThePassword() throws Exception {
        createPlatformUser("admin@campus.local", "SUPER_ADMIN");
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@campus.local\",\"password\":\"ChangeMeLocal1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.roles[0]").value("ROLE_SUPER_ADMIN"))
                .andReturn();
        String body = result.getResponse().getContentAsString();
        assertFalse(body.contains("passwordHash"));
        assertFalse(body.contains("ChangeMeLocal1"));
    }

    private UserAccount createPlatformUser(String email, String roleCode) {
        UserAccount user = new UserAccount();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("ChangeMeLocal1"));
        user.setStatus(RecordStatus.ACTIVE);
        users.save(user);
        UserRole link = new UserRole();
        link.setUser(user);
        link.setRole(roles.findByCode(roleCode).orElseThrow());
        userRoles.save(link);
        return user;
    }

    private UserAccount createSchoolUser(String email, School school) {
        UserAccount user = new UserAccount();
        user.setEmail(email);
        user.setSchool(school);
        user.setPasswordHash(passwordEncoder.encode("ChangeMeLocal1"));
        user.setStatus(RecordStatus.ACTIVE);
        users.save(user);
        UserRole link = new UserRole();
        link.setUser(user);
        link.setRole(roles.findByCode("SCHOOL_ADMIN").orElseThrow());
        link.setSchool(school);
        userRoles.save(link);
        return user;
    }

    private String login(UserAccount user, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + user.getEmail() + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("accessToken").asText();
    }

    private long createSchool(String token, String name, String code) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/schools")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"code\":\"" + code + "\",\"level\":\"SCHOOL\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
