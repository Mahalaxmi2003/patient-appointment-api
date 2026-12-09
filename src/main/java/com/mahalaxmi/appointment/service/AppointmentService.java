package com.mahalaxmi.appointment.service;

import com.mahalaxmi.appointment.dto.AppointmentRequest;
import com.mahalaxmi.appointment.exception.BookingConflictException;
import com.mahalaxmi.appointment.exception.InvalidAppointmentException;
import com.mahalaxmi.appointment.exception.ResourceNotFoundException;
import com.mahalaxmi.appointment.model.Appointment;
import com.mahalaxmi.appointment.model.AppointmentStatus;
import com.mahalaxmi.appointment.model.Doctor;
import com.mahalaxmi.appointment.model.Patient;
import com.mahalaxmi.appointment.repository.AppointmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Booking rules:
 * 1. Appointments must be in the future.
 * 2. Slots are 30 minutes long and start on the hour or half hour (10:00, 10:30 ...).
 * 3. Clinic hours are 09:00 to 17:00, so the last slot starts at 16:30.
 * 4. A doctor cannot be double-booked for the same slot.
 * 5. A patient cannot have two appointments at the same time.
 */
@Service
public class AppointmentService {

    static final LocalTime OPENING_TIME = LocalTime.of(9, 0);
    static final LocalTime LAST_SLOT = LocalTime.of(16, 30);
    private static final Long NO_ID = -1L;

    private final AppointmentRepository appointmentRepository;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointmentRepository, PatientService patientService,
                              DoctorService doctorService, Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.clock = clock;
    }

    public Appointment getById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id " + id));
    }

    @Transactional
    public Appointment book(AppointmentRequest request) {
        Patient patient = patientService.getById(request.patientId());
        Doctor doctor = doctorService.getById(request.doctorId());
        validateSlot(doctor.getId(), patient.getId(), request.appointmentTime(), NO_ID);

        Appointment appointment = new Appointment(patient, doctor, request.appointmentTime(), request.reason());
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment reschedule(Long appointmentId, LocalDateTime newTime) {
        Appointment appointment = getById(appointmentId);
        requireBooked(appointment, "rescheduled");
        validateSlot(appointment.getDoctor().getId(), appointment.getPatient().getId(), newTime, appointment.getId());

        appointment.setAppointmentTime(newTime);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment cancel(Long appointmentId) {
        Appointment appointment = getById(appointmentId);
        requireBooked(appointment, "cancelled");

        appointment.setStatus(AppointmentStatus.CANCELLED);
        return appointmentRepository.save(appointment);
    }

    public List<Appointment> getDoctorSchedule(Long doctorId, LocalDate date) {
        doctorService.getById(doctorId); // 404 if the doctor does not exist
        return appointmentRepository.findByDoctorIdAndAppointmentTimeBetweenOrderByAppointmentTime(
                doctorId, date.atStartOfDay(), date.atTime(LocalTime.MAX));
    }

    public List<Appointment> getPatientAppointments(Long patientId) {
        patientService.getById(patientId);
        return appointmentRepository.findByPatientIdOrderByAppointmentTime(patientId);
    }

    private void validateSlot(Long doctorId, Long patientId, LocalDateTime time, Long excludeId) {
        if (!time.isAfter(LocalDateTime.now(clock))) {
            throw new InvalidAppointmentException("Appointment time must be in the future");
        }
        if ((time.getMinute() != 0 && time.getMinute() != 30) || time.getSecond() != 0 || time.getNano() != 0) {
            throw new InvalidAppointmentException("Appointments start on the hour or half hour, e.g. 10:00 or 10:30");
        }
        LocalTime start = time.toLocalTime();
        if (start.isBefore(OPENING_TIME) || start.isAfter(LAST_SLOT)) {
            throw new InvalidAppointmentException("Appointments are available between 09:00 and 17:00");
        }
        if (appointmentRepository.existsByDoctorIdAndAppointmentTimeAndStatusAndIdNot(
                doctorId, time, AppointmentStatus.BOOKED, excludeId)) {
            throw new BookingConflictException("The doctor is already booked at " + time);
        }
        if (appointmentRepository.existsByPatientIdAndAppointmentTimeAndStatusAndIdNot(
                patientId, time, AppointmentStatus.BOOKED, excludeId)) {
            throw new BookingConflictException("The patient already has an appointment at " + time);
        }
    }

    private void requireBooked(Appointment appointment, String action) {
        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new InvalidAppointmentException(
                    "Only booked appointments can be " + action + "; this one is " + appointment.getStatus());
        }
    }
}
