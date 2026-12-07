package com.jobtracker.dto;

import java.time.LocalDate;

import com.jobtracker.application.JobStatus;

public class JobApplicationsResponse {
    private Long id;
    private String company;
    private String position;
    private JobStatus status;
    private LocalDate appliedDate;
    private LocalDate followUpDate;
    private String jobUrl;
    private String notes;

    public JobApplicationsResponse() {}

    public JobApplicationsResponse(Long id, String company, String position, JobStatus status, LocalDate appliedDate, String jobUrl, String notes) {
        this(id, company, position, status, appliedDate, null, jobUrl, notes);
    }

    public JobApplicationsResponse(
            Long id,
            String company,
            String position,
            JobStatus status,
            LocalDate appliedDate,
            LocalDate followUpDate,
            String jobUrl,
            String notes
    ) {
        this.id = id;
        this.company = company;
        this.position = position;
        this.status = status;
        this.appliedDate = appliedDate;
        this.followUpDate = followUpDate;
        this.jobUrl = jobUrl;
        this.notes = notes;
    }

    public Long getId() { return id; }
    public String getCompany() { return company; }
    public String getPosition() { return position; }
    public JobStatus getStatus() { return status; }
    public LocalDate getAppliedDate() { return appliedDate; }
    public LocalDate getFollowUpDate() { return followUpDate; }
    public String getJobUrl() { return jobUrl; }
    public String getNotes() { return notes; }
}
