package com.c4twilight.clinic.api.request;

import jakarta.validation.constraints.NotBlank;

public record RegisterDoctorRequest(
        @NotBlank String name,
        @NotBlank String specialization
) {
}
