package com.jobtracker.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public class JobApplicationsRequest {

    @NotBlank(message = "company is required")
    @Size(max = 100, message = "company must be at most 100 characters")
    private String company;

    @NotBlank(message = "position is required")
    @Size(max = 100, message = "position must be at most 100 characters")
    private String position;

    @Size(max = 500, message = "jobUrl must be at most 500 characters")
    private String jobUrl;

    @Size(max = 1000, message = "notes must be at most 1000 characters")
    private String notes;

    @PastOrPresent(message = "appliedDate must be today or earlier")
    private LocalDate appliedDate;

    private LocalDate followUpDate;

    public String getCompany() { return company; }
    public String getPosition() { return position; }
    public String getJobUrl() { return jobUrl; }
    public String getNotes() { return notes; }
    public LocalDate getAppliedDate() { return appliedDate; }
    public LocalDate getFollowUpDate() { return followUpDate; }

    public void setCompany(String company) { this.company = company; }
    public void setPosition(String position) { this.position = position; }
    public void setJobUrl(String jobUrl) { this.jobUrl = jobUrl; }
    public void setNotes(String notes) { this.notes = notes; }
    public void setAppliedDate(LocalDate appliedDate) { this.appliedDate = appliedDate; }
    public void setFollowUpDate(LocalDate followUpDate) { this.followUpDate = followUpDate; }
}
