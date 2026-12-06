package com.jobtracker.service;

import org.springframework.stereotype.Service;

import com.jobtracker.application.JobApplication;
import com.jobtracker.application.JobStatus;
import com.jobtracker.dto.JobApplicationsRequest;
import com.jobtracker.dto.JobApplicationsResponse;
import com.jobtracker.error.InvalidStatusTransitionException;
import com.jobtracker.error.NotFoundException;
import com.jobtracker.repository.JobApplicationRepository;

import java.time.LocalDate;
import java.util.List;

/*
 * Service layer:
 * - holds business logic
 * - talks to repositories
 * - used by controllers
 */
@Service
public class JobApplicationService {

    // Repository handles all DB operations
    private final JobApplicationRepository repository;

    // Constructor injection by Spring
    public JobApplicationService(JobApplicationRepository repository) {
        this.repository = repository;
    }

    // Create a new job application
    public JobApplicationsResponse create(JobApplicationsRequest req) {

        JobApplication app = new JobApplication();

        // Copy validated input into entity
        app.setCompany(req.getCompany().trim());
        app.setPosition(req.getPosition().trim());

        // Default values for new applications
        app.setStatus(JobStatus.APPLIED);
        app.setAppliedDate(req.getAppliedDate() == null ? LocalDate.now() : req.getAppliedDate());
        app.setJobUrl(req.getJobUrl());
        app.setNotes(req.getNotes());

        // Persist to database
        JobApplication saved = repository.save(app);

        return toResponse(saved);
    }

    // Fetch all applications
    public List<JobApplicationsResponse> findAll() {
        List<JobApplication> apps = repository.findAll();
        // Convert entities to response DTOs
        return apps.stream()
                .map(this::toResponse)
                .toList();
    }

    // Fetch a single application by ID
    public JobApplicationsResponse findById(Long id) {

        JobApplication app = repository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException("Job application", id)
                );

        return toResponse(app);
    }

    public JobApplicationsResponse update(Long id, JobApplicationsRequest req) {
        JobApplication app = repository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException("Job application", id)
                );

        app.setCompany(req.getCompany().trim());
        app.setPosition(req.getPosition().trim());
        app.setJobUrl(req.getJobUrl());
        app.setNotes(req.getNotes());
        if (req.getAppliedDate() != null) {
            app.setAppliedDate(req.getAppliedDate());
        }

        return toResponse(repository.save(app));
    }

    public JobApplicationsResponse updateStatus(Long id, JobStatus newStatus) {
        JobApplication app = repository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException("Job application", id)
                );

        JobStatus currentStatus = app.getStatus();
        boolean allowed = switch (currentStatus) {
            case APPLIED -> newStatus == JobStatus.INTERVIEW || newStatus == JobStatus.REJECTED;
            case INTERVIEW -> newStatus == JobStatus.OFFER || newStatus == JobStatus.REJECTED;
            case OFFER, REJECTED -> false;
        };
        if (!allowed) {
            throw new InvalidStatusTransitionException(
                    "Status transition from " + currentStatus + " to " + newStatus + " is not allowed"
            );
        }

        app.setStatus(newStatus);
        return toResponse(repository.save(app));
    }

    // Delete an application
    public void delete(Long id) {

        if (!repository.existsById(id)) {
            throw new NotFoundException("Job application", id);
        }

        repository.deleteById(id);
    }

    // Map entity to response DTO
    private JobApplicationsResponse toResponse(JobApplication a) {
        return new JobApplicationsResponse(
                a.getId(),
                a.getCompany(),
                a.getPosition(),
                a.getStatus(),
                a.getAppliedDate(),
                a.getJobUrl(),
                a.getNotes()
        );
    }
}
