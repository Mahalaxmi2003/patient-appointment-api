package com.mahalaxmi.appointment.controller;

import com.mahalaxmi.appointment.model.Appointment;
import com.mahalaxmi.appointment.model.Doctor;
import com.mahalaxmi.appointment.service.AppointmentService;
import com.mahalaxmi.appointment.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;
    private final AppointmentService appointmentService;

    public DoctorController(DoctorService doctorService, AppointmentService appointmentService) {
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Doctor add(@Valid @RequestBody Doctor doctor) {
        return doctorService.add(doctor);
    }

    // GET /api/doctors  or  /api/doctors?specialization=Cardiology
    @GetMapping
    public List<Doctor> getAll(@RequestParam(required = false) String specialization) {
        return doctorService.getAll(specialization);
    }

    @GetMapping("/{id}")
    public Doctor getById(@PathVariable Long id) {
        return doctorService.getById(id);
    }

    // GET /api/doctors/1/schedule?date=2026-06-02
    @GetMapping("/{id}/schedule")
    public List<Appointment> getSchedule(@PathVariable Long id,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return appointmentService.getDoctorSchedule(id, date);
    }
}
