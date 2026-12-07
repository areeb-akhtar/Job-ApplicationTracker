package com.jobtracker.client;

import java.time.LocalDate;

public record JobApplication(
        Long id,
        String company,
        String position,
        String status,
        LocalDate appliedDate,
        String jobUrl,
        String notes,
        LocalDate followUpDate
) {
}
