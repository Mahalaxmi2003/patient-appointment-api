package com.mahalaxmi.appointment.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end test of the main booking flow on an in-memory H2 database.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AppointmentApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private Integer createAndGetId(String url, String json) throws Exception {
        String body = mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void bookDoubleBookCancelAndRebook() throws Exception {
        Integer patientId = createAndGetId("/api/patients", """
                { "fullName": "Rahul Verma", "email": "rahul@example.com", "phone": "9123456780", "dateOfBirth": "1990-02-14" }
                """);
        Integer otherPatientId = createAndGetId("/api/patients", """
                { "fullName": "Sunita Rao", "email": "sunita@example.com", "phone": "9988776655", "dateOfBirth": "1985-09-01" }
                """);
        Integer doctorId = createAndGetId("/api/doctors", """
                { "name": "Dr. Iyer", "specialization": "Dermatology" }
                """);

        String slot = LocalDate.now().plusDays(1) + "T10:00:00";
        String booking = """
                { "patientId": %d, "doctorId": %d, "appointmentTime": "%s", "reason": "Skin rash" }
                """.formatted(patientId, doctorId, slot);
        String otherBooking = """
                { "patientId": %d, "doctorId": %d, "appointmentTime": "%s", "reason": "Allergy" }
                """.formatted(otherPatientId, doctorId, slot);

        // 1. First booking succeeds
        Integer appointmentId = createAndGetId("/api/appointments", booking);

        // 2. Another patient cannot take the same doctor and slot
        mockMvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content(otherBooking))
                .andExpect(status().isConflict());

        // 3. The doctor's schedule shows the appointment
        mockMvc.perform(get("/api/doctors/{id}/schedule", doctorId).param("date", LocalDate.now().plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patient.fullName").value("Rahul Verma"));

        // 4. After cancelling, the slot is free again
        mockMvc.perform(put("/api/appointments/{id}/cancel", appointmentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mockMvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content(otherBooking))
                .andExpect(status().isCreated());
    }
}
