package com.jobtracker.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.jobtracker.dto.JobApplicationsRequest;
import com.jobtracker.dto.JobApplicationsResponse;
import com.jobtracker.dto.StatusHistoryResponse;
import com.jobtracker.dto.UpdateStatusRequest;
import com.jobtracker.service.JobApplicationService;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

@RestController
@RequestMapping("/api/applications")
public class JobApplicationController {

    private final JobApplicationService service;

    public JobApplicationController(JobApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobApplicationsResponse create(@Valid @RequestBody JobApplicationsRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<JobApplicationsResponse> getAll(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appliedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate appliedTo
    ) {
        if (appliedFrom == null && appliedTo == null) {
            return service.findAll(status, company, sort);
        }
        return service.findAll(status, company, sort, appliedFrom, appliedTo);
    }

    @GetMapping("/{id}")
    public JobApplicationsResponse getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/{id}/history")
    public List<StatusHistoryResponse> getStatusHistory(@PathVariable Long id) {
        return service.getStatusHistory(id);
    }

    @PutMapping("/{id}")
    public JobApplicationsResponse update(
            @PathVariable Long id,
            @Valid @RequestBody JobApplicationsRequest request
    ) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public JobApplicationsResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request
    ) {
        return service.updateStatus(id, request.getStatus());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
