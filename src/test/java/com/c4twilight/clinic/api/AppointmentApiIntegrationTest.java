package com.c4twilight.clinic.api;

import com.c4twilight.clinic.repository.AppointmentRepository;
import com.c4twilight.clinic.repository.DoctorAvailabilitySlotRepository;
import com.c4twilight.clinic.repository.DoctorRepository;
import com.c4twilight.clinic.repository.PatientRepository;
import com.c4twilight.clinic.repository.WaitlistRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AppointmentApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private DoctorAvailabilitySlotRepository slotRepository;

    @Autowired
    private WaitlistRepository waitlistRepository;

    @BeforeEach
    void setup() {
        appointmentRepository.deleteAll();
        waitlistRepository.deleteAll();
        slotRepository.deleteAll();
        patientRepository.deleteAll();
        doctorRepository.deleteAll();
    }

    @Test
    void shouldRejectInvalidDoctorRegistrationPayload() throws Exception {
        String invalidRequest = """
                {
                  "name": "",
                  "specialization": "Cardiology"
                }
                """;

        mockMvc.perform(post("/api/doctors/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("name")));
    }

    @Test
    void shouldExecuteEndToEndFlowViaRestApis() throws Exception {
        long doctorId = registerDoctor("DrFlow", "Cardiology");
        long patientId = registerPatient("PatientFlow");

        mockMvc.perform(post("/api/doctors/{doctorId}/availability", doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "2026-04-06",
                                  "startHours": [12]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slotsAdded").value(1));

        mockMvc.perform(get("/api/slots/available").param("date", "2026-04-06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        MvcResult bookingResult = mockMvc.perform(post("/api/appointments/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "patientId": %d,
                                  "doctorId": %d,
                                  "date": "2026-04-06",
                                  "startHour": 12,
                                  "joinWaitlist": false
                                }
                                """.formatted(patientId, doctorId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("BOOKED"))
                .andReturn();

        long bookingId = readLong(bookingResult.getResponse().getContentAsString(), "$.bookingId");

        mockMvc.perform(get("/api/appointments/search")
                        .param("doctorName", "DrFlow")
                        .param("patientName", "PatientFlow"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(post("/api/appointments/{bookingId}/cancel", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reassignedToWaitlist").value(false));

        mockMvc.perform(get("/api/appointments/search")
                        .param("doctorName", "DrFlow")
                        .param("patientName", "PatientFlow"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void shouldReturnBadRequestForOutOfRangeSlotHour() throws Exception {
        long doctorId = registerDoctor("DrBounds", "Neurology");
        long patientId = registerPatient("PatientBounds");

        mockMvc.perform(post("/api/appointments/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "patientId": %d,
                                  "doctorId": %d,
                                  "date": "2026-04-06",
                                  "startHour": 8,
                                  "joinWaitlist": false
                                }
                                """.formatted(patientId, doctorId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Start hour must be between 9 and 20")));
    }

    private long registerDoctor(String name, String specialization) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/doctors/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "specialization": "%s"
                                }
                                """.formatted(name, specialization)))
                .andExpect(status().isCreated())
                .andReturn();

        return readLong(result.getResponse().getContentAsString(), "$.doctorId");
    }

    private long registerPatient(String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/patients/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s"
                                }
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn();

        return readLong(result.getResponse().getContentAsString(), "$.patientId");
    }

    private long readLong(String json, String path) {
        Number number = JsonPath.read(json, path);
        return number.longValue();
    }
}
