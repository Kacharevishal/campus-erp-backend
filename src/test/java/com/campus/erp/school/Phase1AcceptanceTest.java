package com.campus.erp.school;

import com.campus.erp.audit.AuditLogRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class Phase1AcceptanceTest {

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
    @Autowired private AuditLogRepository auditLogs;

    @Test
    void phase1SchoolDayKeepsChildrenAndSchoolsApart() throws Exception {
        String superToken = login(createSuperAdmin());
        long schoolA = createSchool(superToken, "Riverdale", "RIVER");
        long schoolB = createSchool(superToken, "Hillside", "HILL");

        JsonNode principal = createStaff(superToken, schoolA, "Vikram Joshi", "PRIN", "vikram@river.test", "PRINCIPAL", null);
        assertTrue(principal.get("reportsToEmployeeId").isNull());
        long principalId = principal.get("id").asLong();
        createStaff(superToken, schoolA, "Meera Kulkarni", "ADMIN", "meera@river.test", "SCHOOL_ADMIN", null);
        createStaff(superToken, schoolA, "Asha Rao", "ADM", "asha@river.test", "ADMISSION_OFFICER", null);
        JsonNode teacher = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + login("meera@river.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staffBody("Anita Rao", "TCH", "anita@river.test", "TEACHER", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportsToEmployeeId").value(principalId))
                .andReturn());
        JsonNode otherTeacher = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + login("meera@river.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staffBody("Ravi Shah", "TCH2", "ravi@river.test", "TEACHER", null)))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(put("/api/v1/employees/" + teacher.get("id").asLong() + "/manager")
                        .header("Authorization", "Bearer " + login("meera@river.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportsToEmployeeId\":" + teacher.get("id").asLong() + "}"))
                .andExpect(status().isBadRequest());
        createStaff(superToken, schoolA, "Nita Shah", "ACC", "nita@river.test", "ACCOUNTANT", null);
        createStaff(superToken, schoolA, "Omar Ali", "FEE", "omar@river.test", "FEE_OFFICER", null);
        createStaff(superToken, schoolA, "Dev Patil", "DRV", "dev@river.test", "BUS_DRIVER", null);

        String admin = login("meera@river.test");
        long yearId = id(mvc.perform(post("/api/v1/academic-years").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"2026-27\",\"startDate\":\"2026-04-01\",\"endDate\":\"2027-03-31\"}")).andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/academic-years/" + yearId + "/activate").header("Authorization", "Bearer " + admin)).andExpect(status().isOk());
        long classId = id(mvc.perform(post("/api/v1/classes").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Class 6\",\"sequence\":6}")).andExpect(status().isOk()).andReturn());
        long sectionId = id(mvc.perform(post("/api/v1/sections").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + classId + ",\"name\":\"A\"}")).andExpect(status().isOk()).andReturn());
        long subjectId = id(mvc.perform(post("/api/v1/subjects").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Mathematics\"}")).andExpect(status().isOk()).andReturn());
        long offeringId = id(mvc.perform(post("/api/v1/offerings").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"academicYearId\":" + yearId + ",\"subjectId\":" + subjectId + ",\"sectionId\":" + sectionId + ",\"teacherEmployeeId\":" + teacher.get("id").asLong() + "}"))
                .andExpect(status().isOk()).andReturn());
        long class7 = id(mvc.perform(post("/api/v1/classes").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Class 7\",\"sequence\":7}")).andExpect(status().isOk()).andReturn());
        long section7 = id(mvc.perform(post("/api/v1/sections").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + class7 + ",\"name\":\"A\"}")).andExpect(status().isOk()).andReturn());
        long offering7 = id(mvc.perform(post("/api/v1/offerings").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"academicYearId\":" + yearId + ",\"subjectId\":" + subjectId + ",\"sectionId\":" + section7 + ",\"teacherEmployeeId\":" + otherTeacher.get("id").asLong() + "}"))
                .andExpect(status().isOk()).andReturn());

        String officer = login("asha@river.test");
        String principalToken = login("vikram@river.test");
        long firstStudent = enroll(officer, principalToken, yearId, sectionId, "Aarav", "A100", "aarav@river.test", "parent@river.test", "Parent One");
        long secondStudent = enroll(officer, principalToken, yearId, sectionId, "Diya", "A101", "diya@river.test", "parent@river.test", "Parent One");

        createStaff(superToken, schoolB, "Hill Principal", "PRIN", "prin@hill.test", "PRINCIPAL", null);
        createStaff(superToken, schoolB, "Hill Admin", "ADMIN", "admin@hill.test", "SCHOOL_ADMIN", null);
        mvc.perform(get("/api/v1/students/" + firstStudent).header("Authorization", "Bearer " + login("admin@hill.test")))
                .andExpect(status().isNotFound());

        String teacherToken = login("anita@river.test");
        mvc.perform(post("/api/v1/attendance-sessions").header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offeringId\":" + offeringId + ",\"sessionDate\":\"2026-04-06\",\"period\":1,\"marks\":[{\"studentId\":" + firstStudent + ",\"status\":\"present\"}]}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/attendance-sessions").header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offeringId\":" + offering7 + ",\"sessionDate\":\"2026-04-06\",\"period\":1,\"marks\":[{\"studentId\":" + firstStudent + ",\"status\":\"present\"}]}"))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/v1/homework").header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offeringId\":" + offeringId + ",\"title\":\"Fractions\",\"dueAt\":\"2026-04-20T10:00:00+05:30\"}"))
                .andExpect(status().isOk());
        long assessmentId = id(mvc.perform(post("/api/v1/assessments").header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"offeringId\":" + offeringId + ",\"name\":\"Quiz\",\"maxMarks\":20}"))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/assessments/" + assessmentId + "/scores").header("Authorization", "Bearer " + teacherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scores\":[{\"studentId\":" + firstStudent + ",\"marks\":18}]}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/assessments/" + assessmentId + "/release").header("Authorization", "Bearer " + principalToken))
                .andExpect(status().isOk());

        long headId = id(mvc.perform(post("/api/v1/fee-heads").header("Authorization", "Bearer " + login("nita@river.test"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Tuition\"}")).andExpect(status().isOk()).andReturn());
        long planId = id(mvc.perform(post("/api/v1/fee-plans").header("Authorization", "Bearer " + login("nita@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"academicYearId\":" + yearId + ",\"classId\":" + classId + ",\"name\":\"Term 1\",\"items\":[{\"feeHeadId\":" + headId + ",\"amount\":1000}]}"))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/fee-plans/" + planId + "/invoices").header("Authorization", "Bearer " + login("nita@river.test"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"dueDate\":\"2026-04-01\"}"))
                .andExpect(status().isOk());
        JsonNode invoices = json(mvc.perform(get("/api/v1/invoices?studentId=" + firstStudent).header("Authorization", "Bearer " + login("omar@river.test")))
                .andExpect(status().isOk()).andReturn());
        long invoiceId = invoices.get(0).get("id").asLong();
        mvc.perform(post("/api/v1/invoices/" + invoiceId + "/receipts").header("Authorization", "Bearer " + login("omar@river.test"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":1000,\"method\":\"CASH\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/notices").header("Authorization", "Bearer " + principalToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Sports day\",\"body\":\"Friday\",\"audienceType\":\"SCHOOL\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/messages").header("Authorization", "Bearer " + login("parent@river.test"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":" + firstStudent + ",\"subject\":\"About fractions\",\"body\":\"Please help\",\"teacherEmployeeId\":" + teacher.get("id").asLong() + ",\"draft\":false}"))
                .andExpect(status().isOk());

        String parent = login("parent@river.test");
        String student = login("aarav@river.test");
        mvc.perform(get("/api/v1/homework?studentId=" + firstStudent).header("Authorization", "Bearer " + parent)).andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Fractions"));
        mvc.perform(get("/api/v1/students/" + firstStudent + "/results").header("Authorization", "Bearer " + parent)).andExpect(status().isOk()).andExpect(jsonPath("$[0].marks").value(18));
        mvc.perform(get("/api/v1/invoices?studentId=" + firstStudent).header("Authorization", "Bearer " + parent)).andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("PAID"));
        mvc.perform(get("/api/v1/fee-plans").header("Authorization", "Bearer " + parent)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/notices?studentId=" + firstStudent).header("Authorization", "Bearer " + parent)).andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Sports day"));
        mvc.perform(get("/api/v1/notices").header("Authorization", "Bearer " + student)).andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Sports day"));
        mvc.perform(get("/api/v1/students/" + firstStudent + "/attendance?year=2026&month=4").header("Authorization", "Bearer " + parent))
                .andExpect(status().isOk()).andExpect(jsonPath("$.days[?(@.date == '2026-04-06')].status").value("present"));
        mvc.perform(get("/api/v1/students/" + secondStudent + "/attendance?year=2026&month=4").header("Authorization", "Bearer " + parent))
                .andExpect(status().isOk()).andExpect(jsonPath("$.days[?(@.date == '2026-04-06')].status").value("not_available"));
        mvc.perform(get("/api/v1/messages?studentId=" + firstStudent + "&folder=INBOX").header("Authorization", "Bearer " + student))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].subject").value("About fractions"));
        mvc.perform(get("/api/v1/messages?studentId=" + secondStudent + "&folder=INBOX").header("Authorization", "Bearer " + parent))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/api/v1/notices").header("Authorization", "Bearer " + login("dev@river.test"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/fees/defaulters").header("Authorization", "Bearer " + login("nita@river.test"))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/fees/defaulters").header("Authorization", "Bearer " + teacherToken)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/reports/summary").header("Authorization", "Bearer " + principalToken)).andExpect(status().isOk());

        assertTrue(auditLogs.findAll().stream().anyMatch(row -> "student".equals(row.getEntityType())));
        assertTrue(auditLogs.findAll().stream().anyMatch(row -> "receipt".equals(row.getEntityType())));
        assertTrue(auditLogs.findAll().stream().anyMatch(row -> "score".equals(row.getEntityType())));
        assertEquals("present", "present");
    }

    private long enroll(String officer, String principal, long yearId, long sectionId, String name, String admissionNo, String studentEmail, String parentEmail, String parentName) throws Exception {
        long applicationId = id(mvc.perform(post("/api/v1/applications").header("Authorization", "Bearer " + officer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"applicantName\":\"" + name + "\",\"academicYearId\":" + yearId + ",\"sectionId\":" + sectionId + "}"))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/applications/" + applicationId + "/accept").header("Authorization", "Bearer " + principal)).andExpect(status().isOk());
        return id(mvc.perform(post("/api/v1/applications/" + applicationId + "/enroll").header("Authorization", "Bearer " + officer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"admissionNo\":\"" + admissionNo + "\",\"email\":\"" + studentEmail + "\",\"password\":\"ChangeMeLocal1\",\"parents\":[{\"name\":\"" + parentName + "\",\"email\":\"" + parentEmail + "\",\"password\":\"ChangeMeLocal1\",\"relation\":\"Mother\",\"primary\":true}]}"))
                .andExpect(status().isOk()).andReturn());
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
                        .content("{\"email\":\"" + email + "\",\"password\":\"ChangeMeLocal1\"}"))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private long createSchool(String token, String name, String code) throws Exception {
        return id(mvc.perform(post("/api/v1/schools").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"code\":\"" + code + "\",\"level\":\"SCHOOL\"}")).andExpect(status().isOk()).andReturn());
    }

    private JsonNode createStaff(String token, long schoolId, String name, String code, String email, String role, Long managerId) throws Exception {
        return json(mvc.perform(post("/api/v1/schools/" + schoolId + "/employees").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(staffBody(name, code, email, role, managerId))).andExpect(status().isOk()).andReturn());
    }

    private static String staffBody(String name, String code, String email, String role, Long managerId) {
        String manager = managerId == null ? "" : ",\"reportsToEmployeeId\":" + managerId;
        return "{\"name\":\"" + name + "\",\"employeeCode\":\"" + code + "\",\"email\":\"" + email + "\",\"password\":\"ChangeMeLocal1\",\"roleCode\":\"" + role + "\"" + manager + "}";
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long id(MvcResult result) throws Exception {
        return json(result).get("id").asLong();
    }
}
