package com.mahalaxmi.appointment.repository;

import com.mahalaxmi.appointment.model.Appointment;
import com.mahalaxmi.appointment.model.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** Is the doctor already booked at this time? (excludeId skips the appointment being rescheduled) */
    boolean existsByDoctorIdAndAppointmentTimeAndStatusAndIdNot(
            Long doctorId, LocalDateTime appointmentTime, AppointmentStatus status, Long excludeId);

    /** Does the patient already have another appointment at this time? */
    boolean existsByPatientIdAndAppointmentTimeAndStatusAndIdNot(
            Long patientId, LocalDateTime appointmentTime, AppointmentStatus status, Long excludeId);

    List<Appointment> findByDoctorIdAndAppointmentTimeBetweenOrderByAppointmentTime(
            Long doctorId, LocalDateTime start, LocalDateTime end);

    List<Appointment> findByPatientIdOrderByAppointmentTime(Long patientId);
}
