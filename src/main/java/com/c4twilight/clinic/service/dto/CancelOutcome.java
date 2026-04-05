package com.c4twilight.clinic.service.dto;

public record CancelOutcome(
        Long cancelledBookingId,
        boolean reassignedToWaitlist
) {
}
