package com.c4twilight.clinic.api.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record DeclareAvailabilityRequest(
        @NotNull LocalDate date,
        @NotEmpty List<Integer> startHours
) {
}
