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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
class Phase2AcceptanceTest {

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
    @Autowired private JdbcTemplate jdbc;

    @Test
    void phase2KeepsTheSixChecks() throws Exception {
        String superToken = login(createSuperAdmin());
        long schoolA = createSchool(superToken, "Riverdale", "RIVER");
        long schoolB = createSchool(superToken, "Hillside", "HILL");
        createStaff(superToken, schoolA, "Vikram Joshi", "PRIN", "vikram@river.test", "PRINCIPAL", null);
        createStaff(superToken, schoolA, "Meera Kulkarni", "ADMIN", "meera@river.test", "SCHOOL_ADMIN", null);
        createStaff(superToken, schoolA, "Asha Rao", "ADM", "asha@river.test", "ADMISSION_OFFICER", null);
        createStaff(superToken, schoolB, "Hill Principal", "PRIN", "prin@hill.test", "PRINCIPAL", null);

        String admin = login("meera@river.test");
        long departmentId = id(mvc.perform(post("/api/v1/departments").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Science\"}")).andExpect(status().isOk()).andReturn());
        long otherDepartment = id(mvc.perform(post("/api/v1/departments").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Arts\"}")).andExpect(status().isOk()).andReturn());
        JsonNode hod = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Leela Nair", "HOD1", "leela@river.test", "HOD", departmentId)))
                .andExpect(status().isOk()).andReturn());
        JsonNode teacher = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Anita Rao", "TCH", "anita@river.test", "TEACHER", departmentId)))
                .andExpect(status().isOk()).andReturn());
        assertEquals(hod.get("id").asLong(), teacher.get("reportsToEmployeeId").asLong());
        JsonNode otherHod = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Omar Khan", "HOD2", "omar@river.test", "HOD", otherDepartment)))
                .andExpect(status().isOk()).andReturn());
        long otherTeacher = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Ravi Shah", "TCH2", "ravi@river.test", "TEACHER", null)))
                .andExpect(status().isOk()).andReturn()).get("id").asLong();
        long classTeacher = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Nita Shah", "CT1", "nita@river.test", "CLASS_TEACHER", null)))
                .andExpect(status().isOk()).andReturn()).get("id").asLong();
        createStaff(superToken, schoolA, "Exam Lead", "EXM", "exam@river.test", "EXAM_COORDINATOR", null);
        createStaff(superToken, schoolA, "Librarian", "LIB", "lib@river.test", "LIBRARIAN", null);
        createStaff(superToken, schoolA, "HR Lead", "HR1", "hr@river.test", "HR_MANAGER", null);
        JsonNode staffA = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Staff One", "ST1", "one@river.test", "STAFF", null)))
                .andExpect(status().isOk()).andReturn());
        JsonNode staffB = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Staff Two", "ST2", "two@river.test", "STAFF", null)))
                .andExpect(status().isOk()).andReturn());

        long yearId = id(mvc.perform(post("/api/v1/academic-years").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"2026-27\",\"startDate\":\"2026-04-01\",\"endDate\":\"2027-03-31\"}")).andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/academic-years/" + yearId + "/activate").header("Authorization", "Bearer " + admin)).andExpect(status().isOk());
        long classId = id(mvc.perform(post("/api/v1/classes").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Class 6\",\"sequence\":6}")).andExpect(status().isOk()).andReturn());
        long sectionId = id(mvc.perform(post("/api/v1/sections").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + classId + ",\"name\":\"A\"}")).andExpect(status().isOk()).andReturn());
        mvc.perform(put("/api/v1/sections/" + sectionId + "/class-teacher").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"employeeId\":" + classTeacher + "}")).andExpect(status().isOk());
        long mathId = id(mvc.perform(post("/api/v1/subjects").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Mathematics\"}")).andExpect(status().isOk()).andReturn());
        long scienceId = id(mvc.perform(post("/api/v1/subjects").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Science\"}")).andExpect(status().isOk()).andReturn());
        long mathOffering = id(mvc.perform(post("/api/v1/offerings").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"academicYearId\":" + yearId + ",\"subjectId\":" + mathId + ",\"sectionId\":" + sectionId + ",\"teacherEmployeeId\":" + teacher.get("id").asLong() + "}"))
                .andExpect(status().isOk()).andReturn());
        long scienceOffering = id(mvc.perform(post("/api/v1/offerings").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"academicYearId\":" + yearId + ",\"subjectId\":" + scienceId + ",\"sectionId\":" + sectionId + ",\"teacherEmployeeId\":" + otherTeacher + "}"))
                .andExpect(status().isOk()).andReturn());
        long programId = id(mvc.perform(post("/api/v1/programs").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"departmentId\":" + departmentId + ",\"name\":\"BSc\"}")).andExpect(status().isOk()).andReturn());
        long semesterId = id(mvc.perform(post("/api/v1/semesters").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"programId\":" + programId + ",\"academicYearId\":" + yearId + ",\"number\":1,\"startDate\":\"2026-06-01\",\"endDate\":\"2026-12-01\"}"))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(put("/api/v1/subjects/" + mathId + "/department").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"departmentId\":" + departmentId + ",\"credits\":4}")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/offerings/" + mathOffering + "/semester").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"id\":" + semesterId + "}")).andExpect(status().isOk());

        String officer = login("asha@river.test");
        String principal = login("vikram@river.test");
        long studentId = enroll(officer, principal, yearId, sectionId, "Aarav", "A100", "aarav@river.test", "parent@river.test");
        mvc.perform(post("/api/v1/course-enrollments").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"offeringId\":" + mathOffering + "}")).andExpect(status().isOk());

        String closedOpen = OffsetDateTime.now().plusDays(2).toString();
        String closedEnd = OffsetDateTime.now().plusDays(3).toString();
        long scheduleId = id(mvc.perform(post("/api/v1/exam-schedules").header("Authorization", "Bearer " + login("exam@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"academicYearId\":" + yearId + ",\"name\":\"Midterm week\",\"startDate\":\"2026-09-01\",\"endDate\":\"2026-09-10\",\"marksOpenAt\":\"" + closedOpen + "\",\"marksCloseAt\":\"" + closedEnd + "\"}"))
                .andExpect(status().isOk()).andReturn());
        String teacherToken = login("anita@river.test");
        long midtermId = id(mvc.perform(post("/api/v1/assessments").header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"offeringId\":" + mathOffering + ",\"name\":\"Midterm\",\"maxMarks\":100,\"examScheduleId\":" + scheduleId + "}"))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/assessments/" + midtermId + "/scores").header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"scores\":[{\"studentId\":" + studentId + ",\"marks\":80}]}"))
                .andExpect(status().isBadRequest());
        String open = OffsetDateTime.now().minusHours(1).toString();
        String close = OffsetDateTime.now().plusDays(1).toString();
        mvc.perform(put("/api/v1/exam-schedules/" + scheduleId).header("Authorization", "Bearer " + login("exam@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"marksOpenAt\":\"" + open + "\",\"marksCloseAt\":\"" + close + "\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/assessments/" + midtermId + "/scores").header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"scores\":[{\"studentId\":" + studentId + ",\"marks\":80}]}"))
                .andExpect(status().isNoContent());

        String student = login("aarav@river.test");
        String before = mvc.perform(get("/api/v1/students/" + studentId + "/results").header("Authorization", "Bearer " + student))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertFalse(before.contains("Midterm"));
        mvc.perform(post("/api/v1/assessments/" + midtermId + "/release").header("Authorization", "Bearer " + login("nita@river.test")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/assessments/" + midtermId + "/release").header("Authorization", "Bearer " + login("exam@river.test")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/students/" + studentId + "/results").header("Authorization", "Bearer " + student))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Midterm"));

        String otherToken = login("ravi@river.test");
        mvc.perform(post("/api/v1/assessments").header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"offeringId\":" + mathOffering + ",\"name\":\"Wrong class\",\"maxMarks\":10}"))
                .andExpect(status().isNotFound());
        long classTest = id(mvc.perform(post("/api/v1/assessments").header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"offeringId\":" + scienceOffering + ",\"name\":\"Class test\",\"maxMarks\":20}"))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/assessments/" + classTest + "/scores").header("Authorization", "Bearer " + otherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"scores\":[{\"studentId\":" + studentId + ",\"marks\":15}]}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/assessments/" + classTest + "/release").header("Authorization", "Bearer " + login("nita@river.test")))
                .andExpect(status().isOk());
        String overview = mvc.perform(get("/api/v1/sections/" + sectionId + "/overview").header("Authorization", "Bearer " + login("nita@river.test")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(overview.contains("Mathematics"));
        assertTrue(overview.contains("Science"));
        mvc.perform(get("/api/v1/sections/" + sectionId + "/overview").header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/departments/" + departmentId + "/results").header("Authorization", "Bearer " + login("prin@hill.test")))
                .andExpect(status().isNotFound());

        long bookId = id(mvc.perform(post("/api/v1/books").header("Authorization", "Bearer " + login("lib@river.test"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Algebra\",\"author\":\"Ada\"}")).andExpect(status().isOk()).andReturn());
        long copyId = id(mvc.perform(post("/api/v1/books/" + bookId + "/copies").header("Authorization", "Bearer " + login("lib@river.test"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"copyCode\":\"ALG-1\"}")).andExpect(status().isOk()).andReturn());
        long loanId = id(mvc.perform(post("/api/v1/loans").header("Authorization", "Bearer " + login("lib@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"copyId\":" + copyId + ",\"studentId\":" + studentId + "}")).andExpect(status().isOk()).andReturn());
        jdbc.update("UPDATE book_loans SET due_on = CURRENT_DATE - 1 WHERE id = ?", loanId);
        mvc.perform(get("/api/v1/students/" + studentId + "/library").header("Authorization", "Bearer " + student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Algebra"))
                .andExpect(jsonPath("$[0].fine").value(org.hamcrest.Matchers.greaterThan(0.0)));

        long leaveA = id(mvc.perform(post("/api/v1/leave-requests").header("Authorization", "Bearer " + login("one@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fromDate\":\"2026-10-01\",\"toDate\":\"2026-10-02\",\"reason\":\"Family visit\"}")).andExpect(status().isOk()).andReturn());
        long leaveB = id(mvc.perform(post("/api/v1/leave-requests").header("Authorization", "Bearer " + login("two@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fromDate\":\"2026-10-03\",\"toDate\":\"2026-10-03\",\"reason\":\"Clinic\"}")).andExpect(status().isOk()).andReturn());
        JsonNode ownLeave = json(mvc.perform(get("/api/v1/leave-requests").header("Authorization", "Bearer " + login("one@river.test")))
                .andExpect(status().isOk()).andReturn());
        assertTrue(containsId(ownLeave, leaveA));
        assertFalse(containsId(ownLeave, leaveB));
        JsonNode queue = json(mvc.perform(get("/api/v1/leave-requests").header("Authorization", "Bearer " + login("hr@river.test")))
                .andExpect(status().isOk()).andReturn());
        assertTrue(containsId(queue, leaveA));
        assertTrue(containsId(queue, leaveB));

        long teacherLeave = id(mvc.perform(post("/api/v1/leave-requests").header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fromDate\":\"2026-11-01\",\"toDate\":\"2026-11-01\",\"reason\":\"Conference\"}")).andExpect(status().isOk()).andReturn());
        JsonNode hodQueue = json(mvc.perform(get("/api/v1/leave-requests").header("Authorization", "Bearer " + login("leela@river.test")))
                .andExpect(status().isOk()).andReturn());
        assertTrue(containsId(hodQueue, teacherLeave));
        JsonNode otherQueue = json(mvc.perform(get("/api/v1/leave-requests").header("Authorization", "Bearer " + login("omar@river.test")))
                .andExpect(status().isOk()).andReturn());
        assertFalse(containsId(otherQueue, teacherLeave));
        assertTrue(staffA.get("id").asLong() > 0);
        assertTrue(staffB.get("id").asLong() > 0);
    }

    private boolean containsId(JsonNode rows, long id) {
        for (JsonNode row : rows) {
            if (row.get("id").asLong() == id) {
                return true;
            }
        }
        return false;
    }

    private long enroll(String officer, String principal, long yearId, long sectionId, String name, String admissionNo, String studentEmail, String parentEmail) throws Exception {
        long applicationId = id(mvc.perform(post("/api/v1/applications").header("Authorization", "Bearer " + officer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"applicantName\":\"" + name + "\",\"academicYearId\":" + yearId + ",\"sectionId\":" + sectionId + "}")).andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/applications/" + applicationId + "/accept").header("Authorization", "Bearer " + principal)).andExpect(status().isOk());
        return id(mvc.perform(post("/api/v1/applications/" + applicationId + "/enroll").header("Authorization", "Bearer " + officer)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"admissionNo\":\"" + admissionNo + "\",\"email\":\"" + studentEmail + "\",\"password\":\"ChangeMeLocal1\",\"parents\":[{\"name\":\"Parent One\",\"email\":\"" + parentEmail + "\",\"password\":\"ChangeMeLocal1\",\"relation\":\"Mother\",\"primary\":true}]}"))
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
                .content("{\"email\":\"" + email + "\",\"password\":\"ChangeMeLocal1\"}")).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private long createSchool(String token, String name, String code) throws Exception {
        return id(mvc.perform(post("/api/v1/schools").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"code\":\"" + code + "\",\"level\":\"BOTH\"}")).andExpect(status().isOk()).andReturn());
    }

    private void createStaff(String token, long schoolId, String name, String code, String email, String role, Long departmentId) throws Exception {
        mvc.perform(post("/api/v1/schools/" + schoolId + "/employees").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(staffBody(name, code, email, role, departmentId))).andExpect(status().isOk());
    }

    private static String staffBody(String name, String code, String email, String role, Long departmentId) {
        String department = departmentId == null ? "" : ",\"departmentId\":" + departmentId;
        return "{\"name\":\"" + name + "\",\"employeeCode\":\"" + code + "\",\"email\":\"" + email + "\",\"password\":\"ChangeMeLocal1\",\"roleCode\":\"" + role + "\"" + department + "}";
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long id(MvcResult result) throws Exception {
        return json(result).get("id").asLong();
    }
}
