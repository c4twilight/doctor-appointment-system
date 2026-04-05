package com.c4twilight.clinic.api.request;

import jakarta.validation.constraints.NotBlank;

public record RegisterPatientRequest(
        @NotBlank String name
) {
}
