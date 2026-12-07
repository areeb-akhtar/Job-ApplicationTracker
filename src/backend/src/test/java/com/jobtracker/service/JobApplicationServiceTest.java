package com.jobtracker.service;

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
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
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
        request.setFollowUpDate(LocalDate.of(2024, 1, 6));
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
        assertThat(response.getFollowUpDate()).isEqualTo(LocalDate.of(2024, 1, 6));

        ArgumentCaptor<StatusHistory> historyCaptor = ArgumentCaptor.forClass(StatusHistory.class);
        verify(statusHistoryRepository).save(historyCaptor.capture());
        assertThat(historyCaptor.getValue().getApplication().getId()).isEqualTo(7L);
        assertThat(historyCaptor.getValue().getFromStatus()).isNull();
        assertThat(historyCaptor.getValue().getToStatus()).isEqualTo(JobStatus.APPLIED);
        assertThat(historyCaptor.getValue().getChangedAt()).isNotNull();
    }

    @Test
    void updateChangesEditableFieldsAndPreservesStatus() {
        JobApplication existing = application(7L, JobStatus.INTERVIEW, LocalDate.of(2024, 1, 1));
        JobApplicationsRequest request = request(LocalDate.of(2024, 2, 1));
        request.setFollowUpDate(LocalDate.of(2024, 2, 15));
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        JobApplicationsResponse response = service.update(7L, request);

        assertThat(response.getCompany()).isEqualTo("Example Co");
        assertThat(response.getPosition()).isEqualTo("Engineer");
        assertThat(response.getJobUrl()).isEqualTo("https://example.test/job");
        assertThat(response.getNotes()).isEqualTo("Initial notes");
        assertThat(response.getAppliedDate()).isEqualTo(LocalDate.of(2024, 2, 1));
        assertThat(response.getFollowUpDate()).isEqualTo(LocalDate.of(2024, 2, 15));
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
    void updatePreservesFollowUpDateWhenOmitted() {
        JobApplication existing = application(7L, JobStatus.APPLIED, LocalDate.of(2024, 1, 1));
        existing.setFollowUpDate(LocalDate.of(2024, 1, 15));
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        JobApplicationsResponse response = service.update(7L, request(null));

        assertThat(response.getFollowUpDate()).isEqualTo(LocalDate.of(2024, 1, 15));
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

        var inOrder = inOrder(repository, statusHistoryRepository);
        inOrder.verify(repository).existsById(7L);
        inOrder.verify(statusHistoryRepository).deleteByApplication_Id(7L);
        inOrder.verify(repository).deleteById(7L);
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

    @Test
    void findAllFiltersByStatusCaseInsensitively() {
        JobApplication application = application(7L, JobStatus.INTERVIEW, LocalDate.of(2024, 1, 1));
        when(repository.findByStatus(JobStatus.INTERVIEW)).thenReturn(List.of(application));

        List<JobApplicationsResponse> response = service.findAll(" interview ", null, null);

        assertThat(response).extracting(JobApplicationsResponse::getId).containsExactly(7L);
        verify(repository).findByStatus(JobStatus.INTERVIEW);
    }

    @Test
    void findAllSearchesCompanyCaseInsensitively() {
        JobApplication application = application(7L, JobStatus.APPLIED, LocalDate.of(2024, 1, 1));
        when(repository.findByCompanyContainingIgnoreCase("Example"))
                .thenReturn(List.of(application));

        List<JobApplicationsResponse> response = service.findAll(null, " Example ", null);

        assertThat(response).extracting(JobApplicationsResponse::getId).containsExactly(7L);
        verify(repository).findByCompanyContainingIgnoreCase("Example");
    }

    @Test
    void findAllCombinesStatusAndCompanyFilters() {
        JobApplication application = application(7L, JobStatus.INTERVIEW, LocalDate.of(2024, 1, 1));
        when(repository.findByStatusAndCompanyContainingIgnoreCase(JobStatus.INTERVIEW, "Example"))
                .thenReturn(List.of(application));

        List<JobApplicationsResponse> response = service.findAll("INTERVIEW", "Example", null);

        assertThat(response).extracting(JobApplicationsResponse::getId).containsExactly(7L);
        verify(repository).findByStatusAndCompanyContainingIgnoreCase(JobStatus.INTERVIEW, "Example");
        verify(repository, never()).findByStatus(JobStatus.INTERVIEW);
        verify(repository, never()).findByCompanyContainingIgnoreCase("Example");
    }

    @Test
    void findAllCombinesExistingFiltersWithInclusiveAppliedDateRange() {
        JobApplication onStartDate = application(7L, JobStatus.INTERVIEW, LocalDate.of(2024, 1, 1));
        onStartDate.setCompany("Example Co");
        JobApplication onEndDate = application(8L, JobStatus.INTERVIEW, LocalDate.of(2024, 1, 31));
        onEndDate.setCompany("Example Co");
        JobApplication beforeRange = application(9L, JobStatus.INTERVIEW, LocalDate.of(2023, 12, 31));
        beforeRange.setCompany("Example Co");
        JobApplication afterRange = application(10L, JobStatus.INTERVIEW, LocalDate.of(2024, 2, 1));
        afterRange.setCompany("Example Co");
        when(repository.findByStatusAndCompanyContainingIgnoreCase(JobStatus.INTERVIEW, "Example"))
                .thenReturn(List.of(onStartDate, onEndDate, beforeRange, afterRange));

        List<JobApplicationsResponse> response = service.findAll(
                "INTERVIEW",
                "Example",
                null,
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 1, 31)
        );

        assertThat(response).extracting(JobApplicationsResponse::getId).containsExactly(7L, 8L);
    }

    @Test
    void findAllRejectsAppliedFromAfterAppliedTo() {
        assertThatThrownBy(() -> service.findAll(
                null,
                null,
                null,
                LocalDate.of(2024, 2, 1),
                LocalDate.of(2024, 1, 1)
        ))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("appliedFrom must be on or before appliedTo");
        verify(repository, never()).findAll();
    }

    @Test
    void findAllIgnoresSortLikeThePrototype() {
        JobApplication first = application(7L, JobStatus.APPLIED, LocalDate.of(2024, 1, 1));
        JobApplication second = application(8L, JobStatus.INTERVIEW, LocalDate.of(2024, 2, 1));
        when(repository.findAll()).thenReturn(List.of(first, second));

        List<JobApplicationsResponse> response = service.findAll(null, null, "company,desc");

        assertThat(response).extracting(JobApplicationsResponse::getId).containsExactly(7L, 8L);
        verify(repository).findAll();
    }

    @Test
    void findAllRejectsInvalidStatus() {
        assertThatThrownBy(() -> service.findAll("IN_PROGRESS", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).findAll();
    }

    @Test
    void getRemindersIncludesTodayAsUpcomingAndExcludesApplicationsWithoutDates() {
        LocalDate today = LocalDate.now();
        JobApplication overdue = application(7L, JobStatus.APPLIED, today.minusDays(1));
        overdue.setFollowUpDate(today.minusDays(1));
        JobApplication dueToday = application(8L, JobStatus.INTERVIEW, today);
        dueToday.setFollowUpDate(today);
        JobApplication future = application(9L, JobStatus.OFFER, today);
        future.setFollowUpDate(today.plusDays(2));
        when(repository.findByFollowUpDateBeforeOrderByFollowUpDateAsc(today))
                .thenReturn(List.of(overdue));
        when(repository.findByFollowUpDateGreaterThanEqualOrderByFollowUpDateAsc(today))
                .thenReturn(List.of(dueToday, future));

        RemindersResponse response = service.getReminders();

        assertThat(response.overdue()).extracting(JobApplicationsResponse::getId).containsExactly(7L);
        assertThat(response.upcoming()).extracting(JobApplicationsResponse::getId).containsExactly(8L, 9L);
        assertThat(response.upcoming())
                .extracting(JobApplicationsResponse::getFollowUpDate)
                .containsExactly(today, today.plusDays(2));
        verify(repository).findByFollowUpDateBeforeOrderByFollowUpDateAsc(today);
        verify(repository).findByFollowUpDateGreaterThanEqualOrderByFollowUpDateAsc(today);
    }

    @Test
    void getStatusHistoryReturnsOldestFirstAndCalculatesCalendarDays() {
        Instant firstChange = Instant.parse("2024-01-01T10:00:00Z");
        Instant secondChange = Instant.parse("2024-01-04T10:00:00Z");
        when(repository.existsById(7L)).thenReturn(true);
        when(statusHistoryRepository.findByApplication_IdOrderByChangedAtAscIdAsc(7L))
                .thenReturn(List.of(
                        history(null, JobStatus.APPLIED, firstChange),
                        history(JobStatus.APPLIED, JobStatus.INTERVIEW, secondChange)
                ));
        LocalDate today = LocalDate.now();

        List<StatusHistoryResponse> response = service.getStatusHistory(7L);

        assertThat(response).hasSize(2);
        assertThat(response.get(0).getFromStatus()).isNull();
        assertThat(response.get(0).getToStatus()).isEqualTo(JobStatus.APPLIED);
        assertThat(response.get(0).getChangedAt()).isEqualTo(firstChange);
        assertThat(response.get(0).getDaysInStatus()).isEqualTo(3);
        assertThat(response.get(1).getFromStatus()).isEqualTo(JobStatus.APPLIED);
        assertThat(response.get(1).getToStatus()).isEqualTo(JobStatus.INTERVIEW);
        assertThat(response.get(1).getDaysInStatus()).isEqualTo(
                ChronoUnit.DAYS.between(
                        secondChange.atZone(ZoneId.systemDefault()).toLocalDate(),
                        today
                )
        );
    }

    @Test
    void getStatusHistoryMissingApplicationThrowsNotFound() {
        when(repository.existsById(404L)).thenReturn(false);

        assertThatThrownBy(() -> service.getStatusHistory(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Job application with id 404 not found");
        verify(statusHistoryRepository, never())
                .findByApplication_IdOrderByChangedAtAscIdAsc(eq(404L));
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
        verify(statusHistoryRepository).save(any(StatusHistory.class));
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
        verify(statusHistoryRepository, never()).save(any(StatusHistory.class));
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

    private StatusHistory history(JobStatus fromStatus, JobStatus toStatus, Instant changedAt) {
        StatusHistory history = new StatusHistory();
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setChangedAt(changedAt);
        return history;
    }
}
