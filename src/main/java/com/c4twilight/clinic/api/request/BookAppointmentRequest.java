package com.c4twilight.clinic.api.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record BookAppointmentRequest(
        @NotNull Long patientId,
        @NotNull Long doctorId,
        @NotNull LocalDate date,
        @Min(0) @Max(23) int startHour,
        boolean joinWaitlist
) {
}
