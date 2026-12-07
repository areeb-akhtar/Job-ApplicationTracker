package com.jobtracker.client;

import java.util.List;

public record RemindersResponse(
        List<JobApplication> overdue,
        List<JobApplication> upcoming
) {
}
