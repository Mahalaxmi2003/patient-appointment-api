package com.mahalaxmi.appointment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

@SpringBootApplication
public class PatientAppointmentApplication {

    public static void main(String[] args) {
        SpringApplication.run(PatientAppointmentApplication.class, args);
    }

    /**
     * A Clock bean lets tests use a fixed "current time" instead of the real one.
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
