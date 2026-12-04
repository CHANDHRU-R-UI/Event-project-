package com.eventms;

import com.eventms.dto.request.RegistrationRequest;
import com.eventms.entity.Event;
import com.eventms.entity.QrToken;
import com.eventms.entity.Registration;
import com.eventms.entity.User;
import com.eventms.entity.enums.EventRegistrationStatus;
import com.eventms.entity.enums.RegistrationStatus;
import com.eventms.entity.enums.Role;
import com.eventms.repository.AttendanceRepository;
import com.eventms.repository.EventRepository;
import com.eventms.repository.FeedbackRepository;
import com.eventms.repository.QrTokenRepository;
import com.eventms.repository.RegistrationRepository;
import com.eventms.repository.UserRepository;
import com.eventms.service.RegistrationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private QrTokenRepository qrTokenRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User organizerA;
    private User organizerB;

    @BeforeEach
    void cleanAndSeed() {
        feedbackRepository.deleteAll();
        attendanceRepository.deleteAll();
        qrTokenRepository.deleteAll();
        registrationRepository.deleteAll();
        eventRepository.deleteAll();

        organizerA = userRepository.findByEmailIgnoreCase("org.a@eventms.local")
            .orElseGet(() -> userRepository.save(new User(
                "Organizer A",
                "org.a@eventms.local",
                passwordEncoder.encode("OrgPass@123"),
                Role.ROLE_ORGANIZER
            )));

        organizerB = userRepository.findByEmailIgnoreCase("org.b@eventms.local")
            .orElseGet(() -> userRepository.save(new User(
                "Organizer B",
                "org.b@eventms.local",
                passwordEncoder.encode("OrgPass@123"),
                Role.ROLE_ORGANIZER
            )));
    }

    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk())
            .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private Event createSampleEvent(User owner, int capacity) {
        Event evt = new Event();
        evt.setEventName("Tech Summit 2026");
        evt.setDescription("Annual college software engineering summit.");
        evt.setEventDate(LocalDate.now().plusDays(10));
        evt.setStartTime(LocalTime.of(10, 0));
        evt.setEndTime(LocalTime.of(16, 0));
        evt.setVenue("Main Auditorium");
        evt.setCapacity(capacity);
        evt.setRegistrationStatus(EventRegistrationStatus.OPEN);
        evt.setCreatedBy(owner);
        return eventRepository.save(evt);
    }

    @Test
    void fullEndToEndWorkflowWorksAndEnforcesSecurity() throws Exception {
        MockHttpSession session = loginAs("org.a@eventms.local", "OrgPass@123");

        // 1. Organizer creates an event with capacity 2
        String createPayload = """
            {
              "eventName": "AI Workshop",
              "description": "Hands-on machine learning workshop",
              "eventDate": "2026-12-20",
              "startTime": "09:30",
              "endTime": "12:30",
              "venue": "Lab 101",
              "capacity": 2
            }
            """;

        MvcResult createResult = mockMvc.perform(post("/api/events")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.eventName").value("AI Workshop"))
            .andExpect(jsonPath("$.availableSeats").value(2))
            .andReturn();

        long eventId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // 2. Public users can view available events without authentication
        mockMvc.perform(get("/api/public/events"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].eventName").value("AI Workshop"));

        // 3. Student registers -> record created + unique QR token generated (stored hashed)
        String reg1Payload = """
            {
              "fullName": "Aarav Sharma",
              "email": "aarav@example.edu",
              "mobile": "9876543210",
              "organization": "CS Department"
            }
            """;

        MvcResult reg1Result = mockMvc.perform(post("/api/public/events/" + eventId + "/registrations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(reg1Payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.registrationCode").isNotEmpty())
            .andExpect(jsonPath("$.qrToken").isNotEmpty())
            .andExpect(jsonPath("$.qrImageBase64").value(containsString("data:image/png;base64,")))
            .andReturn();

        JsonNode reg1Json = objectMapper.readTree(reg1Result.getResponse().getContentAsString());
        String reg1Code = reg1Json.get("registrationCode").asText();
        String qrToken1 = reg1Json.get("qrToken").asText();

        QrToken storedToken = qrTokenRepository.findByRegistrationId(
            registrationRepository.findByRegistrationCodeIgnoreCase(reg1Code).orElseThrow().getId()
        ).orElseThrow();
        assertThat(storedToken.getTokenHash()).hasSize(64);
        assertThat(storedToken.getTokenHash()).isNotEqualTo(qrToken1);

        // 4. Duplicate registration (same email or mobile) is rejected
        mockMvc.perform(post("/api/public/events/" + eventId + "/registrations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(reg1Payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(containsString("already registered")));

        // 5. Public ticket endpoint masks private email and mobile
        mockMvc.perform(get("/api/public/registrations/" + reg1Code + "/ticket"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.maskedEmail").value("a***@example.edu"))
            .andExpect(jsonPath("$.maskedMobile").value("******3210"))
            .andExpect(content().string(not(containsString("aarav@example.edu"))))
            .andExpect(content().string(not(containsString("9876543210"))));

        // 6. Second student fills capacity (2/2), marking event FULL
        String reg2Payload = """
            {
              "fullName": "Priya Nair",
              "email": "priya@example.edu",
              "mobile": "9123456780"
            }
            """;

        MvcResult reg2Result = mockMvc.perform(post("/api/public/events/" + eventId + "/registrations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(reg2Payload))
            .andExpect(status().isCreated())
            .andReturn();

        String reg2Code = objectMapper.readTree(reg2Result.getResponse().getContentAsString())
            .get("registrationCode").asText();

        // 7. Third registration is rejected because event capacity is full
        String reg3Payload = """
            {
              "fullName": "Rohan Verma",
              "email": "rohan@example.edu",
              "mobile": "9000011111"
            }
            """;

        mockMvc.perform(post("/api/public/events/" + eventId + "/registrations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(reg3Payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(containsString("full capacity")));

        // 8. Valid QR code marks attendance successfully
        mockMvc.perform(post("/api/attendance/scan")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"qrToken\":\"" + qrToken1 + "\",\"eventId\":" + eventId + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.attendanceStatus").value("PRESENT"))
            .andExpect(jsonPath("$.participantName").value("Aarav Sharma"));

        // 9. Repeated QR scan is rejected
        mockMvc.perform(post("/api/attendance/scan")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"qrToken\":\"" + qrToken1 + "\",\"eventId\":" + eventId + "}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(containsString("already checked in")));

        // 10. Invalid QR code is rejected
        mockMvc.perform(post("/api/attendance/scan")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"qrToken\":\"totally-fake-token\",\"eventId\":" + eventId + "}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(containsString("Invalid or inactive QR code")));

        // 11. Manual check-in works for second participant
        mockMvc.perform(post("/api/attendance/manual")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"eventId\":" + eventId + ",\"identifier\":\"9123456780\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.registrationCode").value(reg2Code))
            .andExpect(jsonPath("$.attendanceStatus").value("PRESENT"));

        // 12. CSV export contains both participants and PRESENT status
        mockMvc.perform(get("/api/events/" + eventId + "/attendance/export").session(session))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", containsString("text/csv")))
            .andExpect(content().string(containsString("Aarav Sharma")))
            .andExpect(content().string(containsString("Priya Nair")))
            .andExpect(content().string(containsString("PRESENT")));

        // 13. Certificate PDF and QR Pass PDF download work cleanly
        mockMvc.perform(get("/api/public/registrations/" + reg1Code + "/certificate"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        mockMvc.perform(post("/api/public/registrations/" + reg1Code + "/pass-pdf")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"qrToken\":\"" + qrToken1 + "\"}"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // 14. Feedback works once and rejects duplicate submission
        mockMvc.perform(post("/api/public/feedback")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"registrationCode\":\"" + reg1Code + "\",\"rating\":5,\"comments\":\"Great session!\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.rating").value(5));

        mockMvc.perform(post("/api/public/feedback")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"registrationCode\":\"" + reg1Code + "\",\"rating\":4,\"comments\":\"Duplicate\"}"))
            .andExpect(status().isBadRequest());

        // 15. Dashboard summary reflects 2 registered, 2 present, 100%
        mockMvc.perform(get("/api/dashboard/summary").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalEvents").value(1))
            .andExpect(jsonPath("$.totalRegistrations").value(2))
            .andExpect(jsonPath("$.totalPresent").value(2))
            .andExpect(jsonPath("$.overallAttendancePercentage").value(100.0));
    }

    @Test
    void organizerCannotAccessAnotherOrganizersEventOrParticipants_IDORProtection() throws Exception {
        Event eventOfA = createSampleEvent(organizerA, 10);
        MockHttpSession sessionB = loginAs("org.b@eventms.local", "OrgPass@123");

        // Unauthenticated cannot access organizer APIs
        mockMvc.perform(get("/api/events/" + eventOfA.getId() + "/registrations"))
            .andExpect(status().isUnauthorized());

        // Organizer B cannot manage Organizer A's event or export its attendance
        mockMvc.perform(get("/api/events/" + eventOfA.getId()).session(sessionB))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/events/" + eventOfA.getId() + "/registrations").session(sessionB))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/events/" + eventOfA.getId() + "/status")
                .with(csrf())
                .session(sessionB)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"registrationStatus\":\"CLOSED\"}"))
            .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/events/" + eventOfA.getId())
                .with(csrf())
                .session(sessionB)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"eventName\":\"Hijacked\",\"description\":\"x\",\"eventDate\":\"2026-12-20\",\"startTime\":\"10:00\",\"endTime\":\"11:00\",\"venue\":\"V\",\"capacity\":10}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void simultaneousRegistrationsNeverExceedEventCapacity() throws Exception {
        int capacity = 3;
        int totalThreads = 10;
        Event event = createSampleEvent(organizerA, capacity);

        ExecutorService pool = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch readyLatch = new CountDownLatch(totalThreads);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        for (int i = 0; i < totalThreads; i++) {
            final int idx = i;
            Callable<Boolean> task = () -> {
                readyLatch.countDown();
                startLatch.await();
                RegistrationRequest req = new RegistrationRequest();
                req.setFullName("Student " + idx);
                req.setEmail("student" + idx + "@college.edu");
                req.setMobile("98000000" + String.format("%02d", idx));
                req.setOrganization("CS");
                try {
                    registrationService.registerForEvent(event.getId(), req);
                    return true;
                } catch (Exception ex) {
                    return false;
                }
            };
            futures.add(pool.submit(task));
        }

        readyLatch.await();
        startLatch.countDown();

        int successes = 0;
        for (Future<Boolean> future : futures) {
            if (Boolean.TRUE.equals(future.get())) {
                successes++;
            }
        }
        pool.shutdown();

        long persisted = registrationRepository.countByEventIdAndRegistrationStatus(
            event.getId(), RegistrationStatus.CONFIRMED
        );
        Event reloaded = eventRepository.findById(event.getId()).orElseThrow();

        assertThat(successes).isEqualTo(capacity);
        assertThat(persisted).isEqualTo(capacity);
        assertThat(reloaded.getRegistrationStatus()).isEqualTo(EventRegistrationStatus.FULL);
    }

    @Test
    void qrReissueInvalidatesOldTokenAndParticipantSearchFiltersWork() throws Exception {
        MockHttpSession session = loginAs("org.a@eventms.local", "OrgPass@123");
        Event event = createSampleEvent(organizerA, 5);

        // Register a participant
        MvcResult regResult = mockMvc.perform(post("/api/public/events/" + event.getId() + "/registrations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Meera Iyer\",\"email\":\"meera@college.edu\",\"mobile\":\"9988776655\"}"))
            .andExpect(status().isCreated())
            .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String regCode = regJson.get("registrationCode").asText();
        String oldToken = regJson.get("qrToken").asText();

        // Wrong verification fails
        mockMvc.perform(post("/api/public/registrations/" + regCode + "/reissue-qr")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"verification\":\"wrong@college.edu\"}"))
            .andExpect(status().isBadRequest());

        // Correct verification re-issues fresh token
        MvcResult reissueResult = mockMvc.perform(post("/api/public/registrations/" + regCode + "/reissue-qr")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"verification\":\"meera@college.edu\"}"))
            .andExpect(status().isOk())
            .andReturn();

        String newToken = objectMapper.readTree(reissueResult.getResponse().getContentAsString())
            .get("qrToken").asText();
        assertThat(newToken).isNotEqualTo(oldToken);

        // Old token is rejected
        mockMvc.perform(post("/api/attendance/scan")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"qrToken\":\"" + oldToken + "\",\"eventId\":" + event.getId() + "}"))
            .andExpect(status().isBadRequest());

        // Participant appears in NOT_CHECKED_IN filter before scan
        mockMvc.perform(get("/api/events/" + event.getId() + "/registrations")
                .param("search", "Meera")
                .param("status", "NOT_CHECKED_IN")
                .session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));

        // New token succeeds
        mockMvc.perform(post("/api/attendance/scan")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"qrToken\":\"" + newToken + "\",\"eventId\":" + event.getId() + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.attendanceStatus").value("PRESENT"));

        // Participant now appears under PRESENT filter
        mockMvc.perform(get("/api/events/" + event.getId() + "/registrations")
                .param("status", "PRESENT")
                .session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));

        // Closing event prevents further registrations
        mockMvc.perform(patch("/api/events/" + event.getId() + "/status")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"registrationStatus\":\"CLOSED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.registrationStatus").value("CLOSED"));

        mockMvc.perform(post("/api/public/events/" + event.getId() + "/registrations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Late User\",\"email\":\"late@college.edu\",\"mobile\":\"9111222333\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(containsString("closed")));
    }

    @Test
    void newOrganizerCanSelfRegisterSignInAndManageOwnEvents() throws Exception {
        String registerPayload = """
            {
              "name": "Dr. Kiran Patel",
              "organization": "State Engineering College",
              "managementId": "ECE-SYMPOSIUM",
              "email": "kiran.patel@sec.edu",
              "password": "OrganizerPass@2026"
            }
            """;

        mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("ROLE_ORGANIZER"))
            .andExpect(jsonPath("$.organization").value("State Engineering College"));

        // Duplicate registration with same email is rejected
        mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerPayload))
            .andExpect(status().isBadRequest());

        // New organizer logs in with chosen credentials and creates an event
        MockHttpSession session = loginAs("kiran.patel@sec.edu", "OrganizerPass@2026");

        mockMvc.perform(post("/api/events")
                .with(csrf())
                .session(session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"eventName\":\"Robotics Expo\",\"description\":\"Annual robotics showcase\",\"eventDate\":\"2026-12-28\",\"startTime\":\"10:00\",\"endTime\":\"15:00\",\"venue\":\"Hall B\",\"capacity\":50}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.createdByName").value("Dr. Kiran Patel"));
    }

    @Test
    void adminCanPerformFullCrudOnOrganizersAndNonAdminIsBlocked() throws Exception {
        MockHttpSession organizerSession = loginAs("org.a@eventms.local", "OrgPass@123");
        MockHttpSession adminSession = loginAs("admin@eventms.local", "TestAdmin@123");

        // 1. Regular organizer cannot access admin organizer CRUD endpoints or page
        mockMvc.perform(get("/api/admin/organizers").session(organizerSession))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin-organizers.html").session(organizerSession))
            .andExpect(status().isForbidden());

        // 2. Admin creates a new organizer
        String createOrgPayload = """
            {
              "name": "Prof. Meenakshi",
              "organization": "City Tech Institute",
              "managementId": "IT-CLUB",
              "email": "meenakshi@cti.edu",
              "password": "InitialPass@123"
            }
            """;

        MvcResult createRes = mockMvc.perform(post("/api/admin/organizers")
                .with(csrf())
                .session(adminSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createOrgPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("ROLE_ORGANIZER"))
            .andExpect(jsonPath("$.enabled").value(true))
            .andReturn();

        long createdOrgId = objectMapper.readTree(createRes.getResponse().getContentAsString())
            .get("id").asLong();

        // 3. Admin reads/searches organizers
        mockMvc.perform(get("/api/admin/organizers")
                .param("search", "City Tech")
                .session(adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].email").value("meenakshi@cti.edu"));

        // 4. Admin updates organizer details & password
        String updateOrgPayload = """
            {
              "name": "Prof. Meenakshi S",
              "organization": "City Tech University",
              "managementId": "IT-DEPT",
              "email": "meenakshi@cti.edu",
              "newPassword": "UpdatedPass@456",
              "enabled": true
            }
            """;

        mockMvc.perform(put("/api/admin/organizers/" + createdOrgId)
                .with(csrf())
                .session(adminSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateOrgPayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.organization").value("City Tech University"));

        // Verify organizer can log in with the new password set by Admin
        loginAs("meenakshi@cti.edu", "UpdatedPass@456");

        // 5. Admin disables organizer -> login is blocked
        mockMvc.perform(patch("/api/admin/organizers/" + createdOrgId + "/status")
                .with(csrf())
                .session(adminSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"enabled\":false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(false));

        mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"meenakshi@cti.edu\",\"password\":\"UpdatedPass@456\"}"))
            .andExpect(status().isForbidden());

        // 6. Organizer with existing event cannot be hard-deleted; organizer without events can be deleted
        createSampleEvent(organizerA, 20);
        mockMvc.perform(delete("/api/admin/organizers/" + organizerA.getId())
                .with(csrf())
                .session(adminSession))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(containsString("Cannot delete organizer")));

        mockMvc.perform(delete("/api/admin/organizers/" + createdOrgId)
                .with(csrf())
                .session(adminSession))
            .andExpect(status().isOk());

        assertThat(userRepository.findById(createdOrgId)).isEmpty();
    }
}
