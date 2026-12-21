package com.campus.erp.school;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class Phase4PayrollAcceptanceTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserAccountRepository users;
    @Autowired private UserRoleRepository userRoles;
    @Autowired private RoleRepository roles;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void payrollRunsForPayrollStaffOnlyAndKeepsSlipsPrivate() throws Exception {
        String superToken = login(createSuperAdmin());
        long schoolId = createSchool(superToken, "Hillside", "HILL");
        createStaff(superToken, schoolId, "Pay Officer", "PAY", "pay@hill.test", "PAYROLL_OFFICER", null, null);
        createStaff(superToken, schoolId, "Admin One", "ADM", "admin@hill.test", "SCHOOL_ADMIN", null, null);
        createStaff(superToken, schoolId, "Teacher One", "TCH", "teacher@hill.test", "TEACHER", null, null);
        createStaff(superToken, schoolId, "Staff One", "STF", "staff@hill.test", "STAFF", null, null);

        String admin = login("admin@hill.test");
        long vendorId = id(mvc.perform(post("/api/v1/vendors").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"vendorType\":\"COMPANY\",\"name\":\"Clean Co\",\"contactPerson\":\"House Lead\",\"phone\":\"9888888888\",\"address\":\"2 Service Lane\",\"city\":\"Pune\",\"state\":\"MH\",\"pinCode\":\"411002\",\"category\":\"HOUSEKEEPING\"}"))
                .andExpect(status().isOk()).andReturn());
        JsonNode vendorHousekeeper = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Vendor Cleaner", "HK1", "hk@hill.test", "FACILITY_STAFF", "VENDOR", vendorId)))
                .andExpect(status().isOk()).andReturn());
        assertEquals("VENDOR", vendorHousekeeper.get("engagement").asText());

        long staffEmployeeId = findEmployeeId(admin, "staff@hill.test");
        long vendorEmployeeId = vendorHousekeeper.get("id").asLong();

        String payroll = login("pay@hill.test");
        mvc.perform(post("/api/v1/pay-periods/run").header("Authorization", "Bearer " + payroll)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"year\":2026,\"month\":4,\"employeeIds\":[" + vendorEmployeeId + "],\"basicSalary\":20000,\"deductions\":[{\"code\":\"PF\",\"amount\":1000}]}"))
                .andExpect(status().isBadRequest());

        JsonNode period = json(mvc.perform(post("/api/v1/pay-periods/run").header("Authorization", "Bearer " + payroll)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"year\":2026,\"month\":4,\"employeeIds\":[" + staffEmployeeId + "],\"basicSalary\":30000,\"deductions\":[{\"code\":\"PF\",\"amount\":1200}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slipCount").value(1))
                .andReturn());

        JsonNode slips = json(mvc.perform(get("/api/v1/pay-periods/" + period.get("id").asLong() + "/slips")
                .header("Authorization", "Bearer " + payroll)).andExpect(status().isOk()).andReturn());
        assertEquals(1, slips.size());
        assertEquals(staffEmployeeId, slips.get(0).get("employeeId").asLong());
        assertEquals(28800.0, slips.get(0).get("netAmount").asDouble(), 0.01);

        String staff = login("staff@hill.test");
        JsonNode mine = json(mvc.perform(get("/api/v1/me/salary-slips").header("Authorization", "Bearer " + staff))
                .andExpect(status().isOk()).andReturn());
        assertEquals(1, mine.size());
        assertEquals(staffEmployeeId, mine.get(0).get("employeeId").asLong());

        String teacher = login("teacher@hill.test");
        mvc.perform(get("/api/v1/me/salary-slips").header("Authorization", "Bearer " + teacher))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/pay-periods").header("Authorization", "Bearer " + teacher))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/pay-periods/" + period.get("id").asLong() + "/slips").header("Authorization", "Bearer " + teacher))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/v1/me/salary-slips").header("Authorization", "Bearer " + login("hk@hill.test")))
                .andExpect(status().isForbidden());

        assertTrue(slips.get(0).get("lines").isArray());
    }

    private long findEmployeeId(String token, String email) throws Exception {
        JsonNode page = json(mvc.perform(get("/api/v1/employees?page=0&size=100").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn());
        for (JsonNode item : page.get("items")) {
            if (email.equals(item.get("email").asText())) {
                return item.get("id").asLong();
            }
        }
        throw new IllegalStateException("Employee not found: " + email);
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

    private String login(String email) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"ChangeMeLocal1\"}")).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private long createSchool(String token, String name, String code) throws Exception {
        return id(mvc.perform(post("/api/v1/schools").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"code\":\"" + code + "\",\"level\":\"SCHOOL\"}")).andExpect(status().isOk()).andReturn());
    }

    private void createStaff(String token, long schoolId, String name, String code, String email, String role, String engagement, Long vendorId) throws Exception {
        mvc.perform(post("/api/v1/schools/" + schoolId + "/employees").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(staffBody(name, code, email, role, engagement, vendorId))).andExpect(status().isOk());
    }

    private static String staffBody(String name, String code, String email, String role, String engagement, Long vendorId) {
        StringBuilder body = new StringBuilder("{\"name\":\"" + name + "\",\"employeeCode\":\"" + code + "\",\"email\":\"" + email
                + "\",\"password\":\"ChangeMeLocal1\",\"roleCode\":\"" + role + "\"");
        if (engagement != null) {
            body.append(",\"engagement\":\"").append(engagement).append("\"");
        }
        if (vendorId != null) {
            body.append(",\"vendorId\":").append(vendorId);
        }
        body.append("}");
        return body.toString();
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long id(MvcResult result) throws Exception {
        return json(result).get("id").asLong();
    }
}
