package com.jobtracker.client;

import java.time.LocalDate;

public record CreateApplicationRequest(
        String company,
        String position,
        String jobUrl,
        String notes,
        LocalDate appliedDate,
        LocalDate followUpDate
) {
}
