package com.mahalaxmi.appointment.service;

import com.mahalaxmi.appointment.exception.BookingConflictException;
import com.mahalaxmi.appointment.exception.ResourceNotFoundException;
import com.mahalaxmi.appointment.model.Patient;
import com.mahalaxmi.appointment.repository.PatientRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PatientService {

    private final PatientRepository repository;

    public PatientService(PatientRepository repository) {
        this.repository = repository;
    }

    public List<Patient> getAll() {
        return repository.findAll();
    }

    public Patient getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id " + id));
    }

    public Patient register(Patient patient) {
        if (repository.existsByEmailIgnoreCase(patient.getEmail())) {
            throw new BookingConflictException("A patient with email " + patient.getEmail() + " is already registered");
        }
        patient.setId(null);
        return repository.save(patient);
    }
}
