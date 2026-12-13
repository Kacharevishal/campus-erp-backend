package com.campus.erp.academic;

import com.campus.erp.identity.RecordStatus;
import com.campus.erp.identity.RoleRepository;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.identity.UserAccountRepository;
import com.campus.erp.identity.UserRole;
import com.campus.erp.identity.UserRoleRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class AcademicStructureTest {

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
    private PasswordEncoder passwordEncoder;

    @Test
    void schoolAdminBuildsTheYearAndCannotSeeAnotherSchool() throws Exception {
        String superToken = login(createSuperAdmin(), "ChangeMeLocal1");
        long schoolA = createSchool(superToken, "Riverdale", "RIVER");
        long schoolB = createSchool(superToken, "Hillside", "HILL");

        JsonNode principal = createStaff(superToken, schoolA, "Vikram Joshi", "PRIN", "vikram@river.test", "PRINCIPAL", null);
        assertNull(principal.get("reportsToEmployeeId").isNull() ? null : principal.get("reportsToEmployeeId"));
        assertFalse(principal.toString().contains("password"));
        long principalId = principal.get("id").asLong();

        JsonNode admin = createStaff(superToken, schoolA, "Meera Kulkarni", "ADMIN", "meera@river.test", "SCHOOL_ADMIN", null);
        org.junit.jupiter.api.Assertions.assertEquals(principalId, admin.get("reportsToEmployeeId").asLong());

        String adminToken = loginEmail("meera@river.test");
        long yearId = id(mvc.perform(post("/api/v1/academic-years")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"2026-27\",\"startDate\":\"2026-04-01\",\"endDate\":\"2027-03-31\"}"))
                .andExpect(status().isOk())
                .andReturn());
        mvc.perform(post("/api/v1/academic-years/" + yearId + "/activate").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        long classId = id(mvc.perform(post("/api/v1/classes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Class 6\",\"sequence\":6}"))
                .andExpect(status().isOk())
                .andReturn());
        long sectionId = id(mvc.perform(post("/api/v1/sections")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classId\":" + classId + ",\"name\":\"A\"}"))
                .andExpect(status().isOk())
                .andReturn());
        long subjectId = id(mvc.perform(post("/api/v1/subjects")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Mathematics\"}"))
                .andExpect(status().isOk())
                .andReturn());

        JsonNode teacher = json(mvc.perform(post("/api/v1/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staffBody("Anita Rao", "TCH", "anita@river.test", "TEACHER", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportsToEmployeeId").value(principalId))
                .andReturn());
        long teacherId = teacher.get("id").asLong();

        JsonNode second = json(mvc.perform(post("/api/v1/employees")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staffBody("Ravi Shah", "TCH2", "ravi@river.test", "TEACHER", teacherId)))
                .andExpect(status().isOk())
                .andReturn());

        mvc.perform(put("/api/v1/employees/" + teacherId + "/manager")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportsToEmployeeId\":" + teacherId + "}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/employees/" + teacherId + "/manager")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportsToEmployeeId\":" + second.get("id").asLong() + "}"))
                .andExpect(status().isBadRequest());

        long offeringId = id(mvc.perform(post("/api/v1/offerings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"academicYearId\":" + yearId + ",\"subjectId\":" + subjectId + ",\"sectionId\":" + sectionId + ",\"teacherEmployeeId\":" + teacherId + "}"))
                .andExpect(status().isOk())
                .andReturn());
        mvc.perform(post("/api/v1/timetable-slots")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offeringId\":" + offeringId + ",\"weekday\":1,\"startTime\":\"09:00\",\"endTime\":\"09:40\"}"))
                .andExpect(status().isOk());

        createStaff(superToken, schoolB, "Principal Hill", "PRIN", "prin@hill.test", "PRINCIPAL", null);
        createStaff(superToken, schoolB, "Admin Hill", "ADMIN", "admin@hill.test", "SCHOOL_ADMIN", null);
        String otherToken = loginEmail("admin@hill.test");
        mvc.perform(get("/api/v1/classes/" + classId).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    private String createSuperAdmin() {
        UserAccount user = new UserAccount();
        user.setEmail("admin@campus.local");
        user.setPasswordHash(passwordEncoder.encode("ChangeMeLocal1"));
        user.setStatus(RecordStatus.ACTIVE);
        users.save(user);
        UserRole link = new UserRole();
        link.setUser(user);
        link.setRole(roles.findByCode("SUPER_ADMIN").orElseThrow());
        userRoles.save(link);
        return user.getEmail();
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String loginEmail(String email) throws Exception {
        return login(email, "ChangeMeLocal1");
    }

    private long createSchool(String token, String name, String code) throws Exception {
        return id(mvc.perform(post("/api/v1/schools")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"code\":\"" + code + "\",\"level\":\"SCHOOL\"}"))
                .andExpect(status().isOk())
                .andReturn());
    }

    private JsonNode createStaff(String token, long schoolId, String name, String code, String email, String role, Long managerId) throws Exception {
        return json(mvc.perform(post("/api/v1/schools/" + schoolId + "/employees")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staffBody(name, code, email, role, managerId)))
                .andExpect(status().isOk())
                .andReturn());
    }

    private static String staffBody(String name, String code, String email, String role, Long managerId) {
        String manager = managerId == null ? "" : ",\"reportsToEmployeeId\":" + managerId;
        return "{\"name\":\"" + name + "\",\"employeeCode\":\"" + code + "\",\"email\":\"" + email
                + "\",\"password\":\"ChangeMeLocal1\",\"roleCode\":\"" + role + "\"" + manager + "}";
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long id(MvcResult result) throws Exception {
        return json(result).get("id").asLong();
    }
}
