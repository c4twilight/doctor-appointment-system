package com.c4twilight.clinic.service.dto;

public record BookingOutcome(
        String result,
        Long bookingId,
        String message
) {
}
