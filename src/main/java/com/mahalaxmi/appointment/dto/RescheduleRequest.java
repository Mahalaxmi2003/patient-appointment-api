package com.mahalaxmi.appointment.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record RescheduleRequest(
        @NotNull(message = "newTime is required") LocalDateTime newTime) {
}
