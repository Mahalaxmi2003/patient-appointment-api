package com.mahalaxmi.appointment.service;

import com.mahalaxmi.appointment.exception.ResourceNotFoundException;
import com.mahalaxmi.appointment.model.Doctor;
import com.mahalaxmi.appointment.repository.DoctorRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository repository;

    public DoctorService(DoctorRepository repository) {
        this.repository = repository;
    }

    public List<Doctor> getAll(String specialization) {
        if (specialization == null || specialization.isBlank()) {
            return repository.findAll();
        }
        return repository.findBySpecializationIgnoreCase(specialization);
    }

    public Doctor getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id " + id));
    }

    public Doctor add(Doctor doctor) {
        doctor.setId(null);
        return repository.save(doctor);
    }
}
