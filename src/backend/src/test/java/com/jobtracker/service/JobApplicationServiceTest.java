package com.jobtracker.service;

import com.jobtracker.application.JobApplication;
import com.jobtracker.application.JobStatus;
import com.jobtracker.dto.JobApplicationsRequest;
import com.jobtracker.dto.JobApplicationsResponse;
import com.jobtracker.error.InvalidStatusTransitionException;
import com.jobtracker.error.NotFoundException;
import com.jobtracker.repository.JobApplicationRepository;
import com.jobtracker.repository.StatusHistoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

    @Mock
    private JobApplicationRepository repository;

    @Mock
    private StatusHistoryRepository statusHistoryRepository;

    @InjectMocks
    private JobApplicationService service;

    @Test
    void createDefaultsAppliedDateAndMapsNotes() {
        JobApplicationsRequest request = request(null);
        when(repository.save(any(JobApplication.class))).thenAnswer(invocation -> {
            JobApplication application = invocation.getArgument(0);
            application.setId(7L);
            return application;
        });

        JobApplicationsResponse response = service.create(request);

        assertThat(response.getId()).isEqualTo(7L);
        assertThat(response.getCompany()).isEqualTo("Example Co");
        assertThat(response.getAppliedDate()).isEqualTo(LocalDate.now());
        assertThat(response.getNotes()).isEqualTo("Initial notes");
        assertThat(response.getStatus()).isEqualTo(JobStatus.APPLIED);
    }

    @Test
    void updateChangesEditableFieldsAndPreservesStatus() {
        JobApplication existing = application(7L, JobStatus.INTERVIEW, LocalDate.of(2024, 1, 1));
        JobApplicationsRequest request = request(LocalDate.of(2024, 2, 1));
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        JobApplicationsResponse response = service.update(7L, request);

        assertThat(response.getCompany()).isEqualTo("Example Co");
        assertThat(response.getPosition()).isEqualTo("Engineer");
        assertThat(response.getJobUrl()).isEqualTo("https://example.test/job");
        assertThat(response.getNotes()).isEqualTo("Initial notes");
        assertThat(response.getAppliedDate()).isEqualTo(LocalDate.of(2024, 2, 1));
        assertThat(response.getStatus()).isEqualTo(JobStatus.INTERVIEW);
        verify(repository).save(existing);
    }

    @Test
    void updatePreservesAppliedDateWhenOmitted() {
        JobApplication existing = application(7L, JobStatus.APPLIED, LocalDate.of(2024, 1, 1));
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        JobApplicationsResponse response = service.update(7L, request(null));

        assertThat(response.getAppliedDate()).isEqualTo(LocalDate.of(2024, 1, 1));
    }

    @Test
    void updateMissingApplicationThrowsNotFound() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(7L, request(null)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Job application with id 7 not found");
        verify(repository, never()).save(any());
    }

    @Test
    void deleteExistingApplicationDeletesIt() {
        when(repository.existsById(7L)).thenReturn(true);

        service.delete(7L);

        verify(repository).deleteById(7L);
    }

    @Test
    void deleteMissingApplicationThrowsNotFound() {
        when(repository.existsById(7L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(7L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Job application with id 7 not found");
    }

    @Test
    void findMissingApplicationThrowsNotFound() {
        when(repository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(7L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Job application with id 7 not found");
    }

    @ParameterizedTest
    @CsvSource({
            "APPLIED, INTERVIEW",
            "APPLIED, REJECTED",
            "INTERVIEW, OFFER",
            "INTERVIEW, REJECTED"
    })
    void updateStatusAllowsConfiguredTransitions(JobStatus currentStatus, JobStatus newStatus) {
        JobApplication existing = application(7L, currentStatus, LocalDate.of(2024, 1, 1));
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        JobApplicationsResponse response = service.updateStatus(7L, newStatus);

        assertThat(response.getStatus()).isEqualTo(newStatus);
        verify(repository).save(existing);
    }

    @ParameterizedTest
    @CsvSource({
            "APPLIED, OFFER",
            "INTERVIEW, APPLIED",
            "OFFER, REJECTED",
            "REJECTED, INTERVIEW"
    })
    void updateStatusRejectsDisallowedTransitions(JobStatus currentStatus, JobStatus newStatus) {
        JobApplication existing = application(7L, currentStatus, LocalDate.of(2024, 1, 1));
        when(repository.findById(7L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.updateStatus(7L, newStatus))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessage("Status transition from " + currentStatus + " to " + newStatus + " is not allowed");
        verify(repository, never()).save(any(JobApplication.class));
    }

    private JobApplicationsRequest request(LocalDate appliedDate) {
        JobApplicationsRequest request = new JobApplicationsRequest();
        request.setCompany(" Example Co ");
        request.setPosition(" Engineer ");
        request.setJobUrl("https://example.test/job");
        request.setNotes("Initial notes");
        request.setAppliedDate(appliedDate);
        return request;
    }

    private JobApplication application(Long id, JobStatus status, LocalDate appliedDate) {
        JobApplication application = new JobApplication();
        application.setId(id);
        application.setCompany("Old Company");
        application.setPosition("Old Position");
        application.setStatus(status);
        application.setAppliedDate(appliedDate);
        application.setJobUrl("https://old.example/job");
        application.setNotes("Old notes");
        return application;
    }
}
