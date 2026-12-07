package com.jobtracker.dto;

import java.util.List;

public record RemindersResponse(
        List<JobApplicationsResponse> overdue,
        List<JobApplicationsResponse> upcoming
) {
}
