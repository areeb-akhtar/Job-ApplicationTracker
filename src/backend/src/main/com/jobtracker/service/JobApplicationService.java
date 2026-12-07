package com.jobtracker.service;

import org.springframework.stereotype.Service;

import com.jobtracker.application.JobApplication;
import com.jobtracker.application.JobStatus;
import com.jobtracker.application.StatusHistory;
import com.jobtracker.dto.JobApplicationsRequest;
import com.jobtracker.dto.JobApplicationsResponse;
import com.jobtracker.dto.RemindersResponse;
import com.jobtracker.dto.StatusHistoryResponse;
import com.jobtracker.error.InvalidStatusTransitionException;
import com.jobtracker.error.NotFoundException;
import com.jobtracker.repository.JobApplicationRepository;
import com.jobtracker.repository.StatusHistoryRepository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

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
    private final StatusHistoryRepository statusHistoryRepository;

    // Constructor injection by Spring
    public JobApplicationService(
            JobApplicationRepository repository,
            StatusHistoryRepository statusHistoryRepository
    ) {
        this.repository = repository;
        this.statusHistoryRepository = statusHistoryRepository;
    }

    // Create a new job application
    @Transactional
    public JobApplicationsResponse create(JobApplicationsRequest req) {

        JobApplication app = new JobApplication();

        // Copy validated input into entity
        app.setCompany(req.getCompany().trim());
        app.setPosition(req.getPosition().trim());

        // Default values for new applications
        app.setStatus(JobStatus.APPLIED);
        app.setAppliedDate(req.getAppliedDate() == null ? LocalDate.now() : req.getAppliedDate());
        app.setFollowUpDate(req.getFollowUpDate());
        app.setJobUrl(req.getJobUrl());
        app.setNotes(req.getNotes());

        // Persist to database
        JobApplication saved = repository.save(app);
        recordStatusChange(saved, null, JobStatus.APPLIED);

        return toResponse(saved);
    }

    // Fetch all applications
    public List<JobApplicationsResponse> findAll(String status, String company, String sort) {
        return findAll(status, company, sort, null, null);
    }

    public List<JobApplicationsResponse> findAll(
            String status,
            String company,
            String sort,
            LocalDate appliedFrom,
            LocalDate appliedTo
    ) {
        if (appliedFrom != null && appliedTo != null && appliedFrom.isAfter(appliedTo)) {
            throw new IllegalArgumentException("appliedFrom must be on or before appliedTo");
        }

        JobStatus statusFilter = status == null || status.isBlank()
                ? null
                : JobStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        String companyFilter = company == null || company.isBlank() ? null : company.trim();

        List<JobApplication> apps;
        if (statusFilter != null && companyFilter != null) {
            apps = repository.findByStatusAndCompanyContainingIgnoreCase(statusFilter, companyFilter);
        } else if (statusFilter != null) {
            apps = repository.findByStatus(statusFilter);
        } else if (companyFilter != null) {
            apps = repository.findByCompanyContainingIgnoreCase(companyFilter);
        } else {
            apps = repository.findAll();
        }

        // The prototype accepts sort but does not apply it; preserve that behavior.
        // Convert entities to response DTOs
        return apps.stream()
                .filter(app -> appliedFrom == null
                        || (app.getAppliedDate() != null && !app.getAppliedDate().isBefore(appliedFrom)))
                .filter(app -> appliedTo == null
                        || (app.getAppliedDate() != null && !app.getAppliedDate().isAfter(appliedTo)))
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
        if (req.getFollowUpDate() != null) {
            app.setFollowUpDate(req.getFollowUpDate());
        }

        return toResponse(repository.save(app));
    }

    @Transactional(readOnly = true)
    public RemindersResponse getReminders() {
        LocalDate today = LocalDate.now();
        List<JobApplicationsResponse> overdue = repository
                .findByFollowUpDateBeforeOrderByFollowUpDateAsc(today)
                .stream()
                .map(this::toResponse)
                .toList();
        List<JobApplicationsResponse> upcoming = repository
                .findByFollowUpDateGreaterThanEqualOrderByFollowUpDateAsc(today)
                .stream()
                .map(this::toResponse)
                .toList();
        return new RemindersResponse(overdue, upcoming);
    }

    @Transactional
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
        JobApplication saved = repository.save(app);
        recordStatusChange(saved, currentStatus, newStatus);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> getStatusHistory(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Job application", id);
        }

        List<StatusHistory> history = statusHistoryRepository
                .findByApplication_IdOrderByChangedAtAscIdAsc(id);
        Instant now = Instant.now();
        ZoneId zone = ZoneId.systemDefault();

        return IntStream.range(0, history.size())
                .mapToObj(index -> {
                    StatusHistory entry = history.get(index);
                    Instant nextChange = index + 1 < history.size()
                            ? history.get(index + 1).getChangedAt()
                            : now;
                    long daysInStatus = ChronoUnit.DAYS.between(
                            entry.getChangedAt().atZone(zone).toLocalDate(),
                            nextChange.atZone(zone).toLocalDate()
                    );
                    return new StatusHistoryResponse(
                            entry.getFromStatus(),
                            entry.getToStatus(),
                            entry.getChangedAt(),
                            daysInStatus
                    );
                })
                .toList();
    }

    // Delete an application
    @Transactional
    public void delete(Long id) {

        if (!repository.existsById(id)) {
            throw new NotFoundException("Job application", id);
        }

        statusHistoryRepository.deleteByApplication_Id(id);
        repository.deleteById(id);
    }

    private void recordStatusChange(JobApplication application, JobStatus fromStatus, JobStatus toStatus) {
        StatusHistory history = new StatusHistory();
        history.setApplication(application);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setChangedAt(Instant.now());
        statusHistoryRepository.save(history);
    }

    // Map entity to response DTO
    private JobApplicationsResponse toResponse(JobApplication a) {
        return new JobApplicationsResponse(
                a.getId(),
                a.getCompany(),
                a.getPosition(),
                a.getStatus(),
                a.getAppliedDate(),
                a.getFollowUpDate(),
                a.getJobUrl(),
                a.getNotes()
        );
    }
}
