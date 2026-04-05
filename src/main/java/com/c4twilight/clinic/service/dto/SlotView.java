package com.c4twilight.clinic.service.dto;

import java.time.LocalDateTime;

public record SlotView(
        Long doctorId,
        String doctorName,
        String specialization,
        LocalDateTime startTime,
        LocalDateTime endTime
) {
}
