package com.mahalaxmi.appointment.service;

import com.mahalaxmi.appointment.dto.AppointmentRequest;
import com.mahalaxmi.appointment.exception.BookingConflictException;
import com.mahalaxmi.appointment.exception.InvalidAppointmentException;
import com.mahalaxmi.appointment.model.Appointment;
import com.mahalaxmi.appointment.model.AppointmentStatus;
import com.mahalaxmi.appointment.model.Doctor;
import com.mahalaxmi.appointment.model.Patient;
import com.mahalaxmi.appointment.repository.AppointmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    // "Now" is fixed at 1 June 2026, 10:00 so the tests never depend on the real date
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final Clock FIXED_CLOCK =
            Clock.fixed(LocalDateTime.of(2026, 6, 1, 10, 0).atZone(ZONE).toInstant(), ZONE);
    private static final LocalDate TOMORROW = LocalDate.of(2026, 6, 2);

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private PatientService patientService;
    @Mock private DoctorService doctorService;

    private AppointmentService service;
    private Patient patient;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(appointmentRepository, patientService, doctorService, FIXED_CLOCK);
        patient = new Patient("Anita Sharma", "anita@example.com", "9876543210", LocalDate.of(1995, 5, 20));
        patient.setId(1L);
        doctor = new Doctor("Dr. Rao", "Cardiology");
        doctor.setId(10L);
    }

    private void patientAndDoctorExist() {
        when(patientService.getById(1L)).thenReturn(patient);
        when(doctorService.getById(10L)).thenReturn(doctor);
    }

    private AppointmentRequest requestAt(LocalDateTime time) {
        return new AppointmentRequest(1L, 10L, time, "Chest pain follow-up");
    }

    @Test
    void booksAValidSlot() {
        patientAndDoctorExist();
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        Appointment booked = service.book(requestAt(TOMORROW.atTime(10, 30)));

        assertThat(booked.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
        assertThat(booked.getDoctor().getName()).isEqualTo("Dr. Rao");
    }

    @Test
    void rejectsTimeInThePast() {
        patientAndDoctorExist();

        assertThatThrownBy(() -> service.book(requestAt(LocalDateTime.of(2026, 6, 1, 9, 0))))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("future");
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void rejectsTimeThatIsNotOnTheHalfHour() {
        patientAndDoctorExist();

        assertThatThrownBy(() -> service.book(requestAt(TOMORROW.atTime(10, 15))))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("half hour");
    }

    @ParameterizedTest
    @ValueSource(strings = {"08:30", "17:00", "20:00"})
    void rejectsTimeOutsideClinicHours(String time) {
        patientAndDoctorExist();

        assertThatThrownBy(() -> service.book(requestAt(TOMORROW.atTime(java.time.LocalTime.parse(time)))))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("09:00 and 17:00");
    }

    @Test
    void preventsDoubleBookingTheDoctor() {
        patientAndDoctorExist();
        LocalDateTime slot = TOMORROW.atTime(11, 0);
        when(appointmentRepository.existsByDoctorIdAndAppointmentTimeAndStatusAndIdNot(
                10L, slot, AppointmentStatus.BOOKED, -1L)).thenReturn(true);

        assertThatThrownBy(() -> service.book(requestAt(slot)))
                .isInstanceOf(BookingConflictException.class)
                .hasMessageContaining("doctor is already booked");
    }

    @Test
    void preventsPatientHavingTwoAppointmentsAtOnce() {
        patientAndDoctorExist();
        LocalDateTime slot = TOMORROW.atTime(11, 0);
        when(appointmentRepository.existsByPatientIdAndAppointmentTimeAndStatusAndIdNot(
                1L, slot, AppointmentStatus.BOOKED, -1L)).thenReturn(true);

        assertThatThrownBy(() -> service.book(requestAt(slot)))
                .isInstanceOf(BookingConflictException.class)
                .hasMessageContaining("patient already has an appointment");
    }

    @Test
    void rescheduleIgnoresTheAppointmentItself() {
        Appointment existing = new Appointment(patient, doctor, TOMORROW.atTime(10, 0), "Check-up");
        existing.setId(5L);
        LocalDateTime newTime = TOMORROW.atTime(14, 30);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(appointmentRepository.save(existing)).thenReturn(existing);

        Appointment moved = service.reschedule(5L, newTime);

        assertThat(moved.getAppointmentTime()).isEqualTo(newTime);
        verify(appointmentRepository).existsByDoctorIdAndAppointmentTimeAndStatusAndIdNot(
                eq(10L), eq(newTime), eq(AppointmentStatus.BOOKED), eq(5L));
    }

    @Test
    void cancelsABookedAppointment() {
        Appointment existing = new Appointment(patient, doctor, TOMORROW.atTime(10, 0), "Check-up");
        existing.setId(5L);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(appointmentRepository.save(existing)).thenReturn(existing);

        assertThat(service.cancel(5L).getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
    }

    @Test
    void cannotCancelTwice() {
        Appointment existing = new Appointment(patient, doctor, TOMORROW.atTime(10, 0), "Check-up");
        existing.setId(5L);
        existing.setStatus(AppointmentStatus.CANCELLED);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.cancel(5L))
                .isInstanceOf(InvalidAppointmentException.class)
                .hasMessageContaining("Only booked appointments");
    }
}
