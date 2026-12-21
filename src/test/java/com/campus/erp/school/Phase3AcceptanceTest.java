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

import java.time.LocalDate;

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
class Phase3AcceptanceTest {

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
    void phase3KeepsTransportGateAndHealthRules() throws Exception {
        String superToken = login(createSuperAdmin());
        long schoolA = createSchool(superToken, "Riverdale", "RIVER");
        createStaff(superToken, schoolA, "Vikram Joshi", "PRIN", "vikram@river.test", "PRINCIPAL", null, null);
        createStaff(superToken, schoolA, "Meera Kulkarni", "ADMIN", "meera@river.test", "SCHOOL_ADMIN", null, null);
        createStaff(superToken, schoolA, "Asha Rao", "ADM", "asha@river.test", "ADMISSION_OFFICER", null, null);
        createStaff(superToken, schoolA, "Nita Shah", "ACC", "nita@river.test", "ACCOUNTANT", null, null);
        createStaff(superToken, schoolA, "Anita Rao", "TCH", "anita@river.test", "TEACHER", null, null);
        createStaff(superToken, schoolA, "Trans Manager", "TM1", "tm@river.test", "TRANSPORT_MANAGER", null, null);
        createStaff(superToken, schoolA, "Nurse One", "NUR", "nurse@river.test", "NURSE", null, null);
        createStaff(superToken, schoolA, "Guard One", "SEC", "guard@river.test", "SECURITY_GUARD", null, null);
        createStaff(superToken, schoolA, "Desk One", "RCP", "desk@river.test", "RECEPTIONIST", null, null);

        String admin = login("meera@river.test");
        String tm = login("tm@river.test");
        long vendorId = id(mvc.perform(post("/api/v1/vendors").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"vendorType\":\"COMPANY\",\"name\":\"City Buses\",\"contactPerson\":\"Ops Lead\",\"phone\":\"9999999999\",\"address\":\"1 Depot Road\",\"city\":\"Pune\",\"state\":\"MH\",\"pinCode\":\"411001\",\"category\":\"TRANSPORT\"}"))
                .andExpect(status().isOk()).andReturn());
        long responsibleId = findEmployeeId(admin, "meera@river.test");
        long contractId = id(mvc.perform(post("/api/v1/vendor-contracts").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"vendorId\":" + vendorId + ",\"title\":\"Bus hire 2026\",\"serviceType\":\"TRANSPORT\",\"description\":\"School routes\",\"startDate\":\"2026-04-01\",\"endDate\":\"2027-03-31\",\"hireAmount\":50000,\"responsibleEmployeeId\":" + responsibleId + ",\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk()).andReturn());
        JsonNode vendorDriver = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Dev Patil", "DRV", "dev@river.test", "BUS_DRIVER", null, "VENDOR", vendorId)))
                .andExpect(status().isOk()).andReturn());
        assertEquals("VENDOR", vendorDriver.get("engagement").asText());
        JsonNode otherDriver = json(mvc.perform(post("/api/v1/employees").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(staffBody("Other Driver", "DRV2", "otherdrv@river.test", "BUS_DRIVER", null, null, null)))
                .andExpect(status().isOk()).andReturn());
        createStaff(superToken, schoolA, "Att One", "ATT", "att@river.test", "BUS_ATTENDANT", null, null);

        mvc.perform(post("/api/v1/drivers").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"employeeId\":" + vendorDriver.get("id").asLong() + ",\"licenseNumber\":\"MH12-100\"}")).andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/drivers").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"employeeId\":" + otherDriver.get("id").asLong() + ",\"licenseNumber\":\"MH12-200\"}")).andExpect(status().isNoContent());
        long attEmployeeId = findEmployeeId(admin, "att@river.test");
        mvc.perform(post("/api/v1/attendants").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"employeeId\":" + attEmployeeId + "}")).andExpect(status().isNoContent());

        long vehicleId = id(mvc.perform(post("/api/v1/vehicles").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"registrationNo\":\"MH12AB1001\",\"capacity\":40,\"ownership\":\"VENDOR\",\"contractId\":" + contractId + "}"))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(put("/api/v1/vehicles/" + vehicleId + "/crew").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"driverEmployeeId\":" + vendorDriver.get("id").asLong() + ",\"attendantEmployeeId\":" + attEmployeeId + "}"))
                .andExpect(status().isOk());

        long yearId = id(mvc.perform(post("/api/v1/academic-years").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"2026-27\",\"startDate\":\"2026-04-01\",\"endDate\":\"2027-03-31\"}")).andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/academic-years/" + yearId + "/activate").header("Authorization", "Bearer " + admin)).andExpect(status().isOk());
        long classId = id(mvc.perform(post("/api/v1/classes").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Class 6\",\"sequence\":6}")).andExpect(status().isOk()).andReturn());
        long sectionId = id(mvc.perform(post("/api/v1/sections").header("Authorization", "Bearer " + admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"classId\":" + classId + ",\"name\":\"A\"}")).andExpect(status().isOk()).andReturn());
        String officer = login("asha@river.test");
        String principal = login("vikram@river.test");
        long studentId = enroll(officer, principal, yearId, sectionId, "Aarav", "A100", "aarav@river.test", "parent@river.test");

        long routeId = id(mvc.perform(post("/api/v1/routes").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"North\",\"vehicleId\":" + vehicleId + "}")).andExpect(status().isOk()).andReturn());
        long stopId = id(mvc.perform(post("/api/v1/routes/" + routeId + "/stops").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Gate\",\"sequence\":1}")).andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/student-transport").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"academicYearId\":" + yearId + ",\"routeId\":" + routeId + ",\"pickupStopId\":" + stopId + ",\"dropStopId\":" + stopId + ",\"startDate\":\"2026-04-01\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/student-transport").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"academicYearId\":" + yearId + ",\"routeId\":" + routeId + ",\"pickupStopId\":" + stopId + ",\"dropStopId\":" + stopId + ",\"startDate\":\"2026-04-02\"}"))
                .andExpect(status().isBadRequest());

        long tripId = id(mvc.perform(post("/api/v1/trips").header("Authorization", "Bearer " + tm)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"routeId\":" + routeId + ",\"tripType\":\"PICKUP\"}")).andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/trips/" + tripId + "/start").header("Authorization", "Bearer " + login("otherdrv@river.test")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/trips/" + tripId + "/start").header("Authorization", "Bearer " + login("dev@river.test")))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/trips/" + tripId + "/board").header("Authorization", "Bearer " + login("att@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"stopId\":" + stopId + "}")).andExpect(status().isNoContent());
        mvc.perform(post("/api/v1/trips/" + tripId + "/missing").header("Authorization", "Bearer " + login("att@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"note\":\"Not at stop\"}")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/messages?studentId=" + studentId + "&folder=INBOX").header("Authorization", "Bearer " + login("parent@river.test")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].subject").value("Missing child alert"));
        mvc.perform(post("/api/v1/trip-locations").header("Authorization", "Bearer " + login("dev@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"vehicleId\":" + vehicleId + ",\"tripId\":" + tripId + ",\"lat\":17.4,\"lng\":78.5}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/students/" + studentId + "/bus-location").header("Authorization", "Bearer " + login("parent@river.test")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.lat").value(17.4));

        mvc.perform(post("/api/v1/health-incidents").header("Authorization", "Bearer " + login("nurse@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"description\":\"Fever\",\"notifyParents\":true}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/health-incidents").header("Authorization", "Bearer " + login("anita@river.test")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/students/" + studentId + "/health-incidents").header("Authorization", "Bearer " + login("anita@river.test")))
                .andExpect(status().isNotFound());

        JsonNode parents = json(mvc.perform(get("/api/v1/students/" + studentId + "/guardians").header("Authorization", "Bearer " + login("guard@river.test")))
                .andExpect(status().isOk()).andReturn());
        long parentId = parents.get(0).get("parentId").asLong();
        mvc.perform(post("/api/v1/gate-pickups").header("Authorization", "Bearer " + login("guard@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + "}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/gate-pickups").header("Authorization", "Bearer " + login("guard@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"parentId\":" + parentId + "}")).andExpect(status().isOk());
        long authId = id(mvc.perform(post("/api/v1/pickup-authorizations").header("Authorization", "Bearer " + login("desk@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":" + studentId + ",\"visitorName\":\"Uncle\",\"validOn\":\"" + LocalDate.now() + "\"}"))
                .andExpect(status().isOk()).andReturn());
        assertTrue(authId > 0);

        long invoiceId = id(mvc.perform(post("/api/v1/vendor-contracts/" + contractId + "/invoices").header("Authorization", "Bearer " + login("nita@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"periodStart\":\"2026-04-01\",\"periodEnd\":\"2026-04-30\",\"amount\":50000}"))
                .andExpect(status().isOk()).andReturn());
        mvc.perform(post("/api/v1/contract-invoices/" + invoiceId + "/payments").header("Authorization", "Bearer " + login("nita@river.test"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":50000,\"paidOn\":\"2026-05-01\",\"method\":\"NEFT\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/fee-plans").header("Authorization", "Bearer " + login("guard@river.test")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/invoices").header("Authorization", "Bearer " + login("parent@river.test")))
                .andExpect(status().isOk());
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
                .content("{\"name\":\"" + name + "\",\"code\":\"" + code + "\",\"level\":\"SCHOOL\"}")).andExpect(status().isOk()).andReturn());
    }

    private void createStaff(String token, long schoolId, String name, String code, String email, String role, String engagement, Long vendorId) throws Exception {
        mvc.perform(post("/api/v1/schools/" + schoolId + "/employees").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(staffBody(name, code, email, role, null, engagement, vendorId))).andExpect(status().isOk());
    }

    private static String staffBody(String name, String code, String email, String role, Long departmentId, String engagement, Long vendorId) {
        StringBuilder body = new StringBuilder("{\"name\":\"" + name + "\",\"employeeCode\":\"" + code + "\",\"email\":\"" + email
                + "\",\"password\":\"ChangeMeLocal1\",\"roleCode\":\"" + role + "\"");
        if (departmentId != null) {
            body.append(",\"departmentId\":").append(departmentId);
        }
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
