package com.c4twilight.clinic.service.dto;

import java.time.LocalDateTime;

public record AppointmentView(
        Long bookingId,
        Long doctorId,
        String doctorName,
        Long patientId,
        String patientName,
        LocalDateTime startTime,
        LocalDateTime endTime
) {
}
