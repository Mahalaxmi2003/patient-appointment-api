package com.mahalaxmi.appointment.controller;

import com.mahalaxmi.appointment.dto.AppointmentRequest;
import com.mahalaxmi.appointment.exception.BookingConflictException;
import com.mahalaxmi.appointment.exception.ResourceNotFoundException;
import com.mahalaxmi.appointment.model.Appointment;
import com.mahalaxmi.appointment.model.Doctor;
import com.mahalaxmi.appointment.model.Patient;
import com.mahalaxmi.appointment.service.AppointmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AppointmentController.class)
class AppointmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AppointmentService service;

    private static final String BOOKING_JSON = """
            { "patientId": 1, "doctorId": 10, "appointmentTime": "2026-06-02T10:30:00", "reason": "Check-up" }
            """;

    @Test
    void bookingReturns201() throws Exception {
        Patient patient = new Patient("Anita Sharma", "anita@example.com", "9876543210", LocalDate.of(1995, 5, 20));
        Doctor doctor = new Doctor("Dr. Rao", "Cardiology");
        Appointment appointment = new Appointment(patient, doctor, LocalDateTime.of(2026, 6, 2, 10, 30), "Check-up");
        appointment.setId(7L);
        when(service.book(any(AppointmentRequest.class))).thenReturn(appointment);

        mockMvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content(BOOKING_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.doctor.name").value("Dr. Rao"));
    }

    @Test
    void doubleBookingReturns409() throws Exception {
        when(service.book(any(AppointmentRequest.class)))
                .thenThrow(new BookingConflictException("The doctor is already booked at 2026-06-02T10:30"));

        mockMvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content(BOOKING_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The doctor is already booked at 2026-06-02T10:30"));
    }

    @Test
    void missingFieldsReturn400() throws Exception {
        mockMvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.patientId").value("patientId is required"))
                .andExpect(jsonPath("$.fieldErrors.appointmentTime").value("appointmentTime is required"));
    }

    @Test
    void cancellingUnknownAppointmentReturns404() throws Exception {
        when(service.cancel(99L)).thenThrow(new ResourceNotFoundException("Appointment not found with id 99"));

        mockMvc.perform(put("/api/appointments/99/cancel"))
                .andExpect(status().isNotFound());
    }
}
