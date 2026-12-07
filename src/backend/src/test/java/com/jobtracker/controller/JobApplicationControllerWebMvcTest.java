package com.jobtracker.controller;

import com.jobtracker.application.JobStatus;
import com.jobtracker.dto.JobApplicationsRequest;
import com.jobtracker.dto.JobApplicationsResponse;
import com.jobtracker.dto.RemindersResponse;
import com.jobtracker.dto.StatusHistoryResponse;
import com.jobtracker.error.GlobalExceptionHandler;
import com.jobtracker.error.InvalidStatusTransitionException;
import com.jobtracker.error.NotFoundException;
import com.jobtracker.service.JobApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({JobApplicationController.class, ReminderController.class})
@Import(GlobalExceptionHandler.class)
class JobApplicationControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobApplicationService service;

    @Test
    void createReturnsCreated() throws Exception {
        when(service.create(any(JobApplicationsRequest.class)))
                .thenReturn(response(12L, LocalDate.now(), LocalDate.of(2026, 12, 10), "Initial notes"));

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "company": "Example Co",
                                  "position": "Engineer",
                                  "notes": "Initial notes",
                                  "followUpDate": "2026-12-10"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.notes").value("Initial notes"))
                .andExpect(jsonPath("$.followUpDate").value("2026-12-10"));

        ArgumentCaptor<JobApplicationsRequest> requestCaptor =
                ArgumentCaptor.forClass(JobApplicationsRequest.class);
        verify(service).create(requestCaptor.capture());
        assertThat(requestCaptor.getValue().getFollowUpDate()).isEqualTo(LocalDate.of(2026, 12, 10));
    }

    @Test
    void updateReturnsOk() throws Exception {
        when(service.update(eq(12L), any(JobApplicationsRequest.class)))
                .thenReturn(response(
                        12L,
                        LocalDate.of(2024, 2, 1),
                        LocalDate.of(2024, 2, 15),
                        "Updated notes"
                ));

        mockMvc.perform(put("/api/applications/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "company": "Example Co",
                                  "position": "Engineer",
                                  "appliedDate": "2024-02-01",
                                  "notes": "Updated notes",
                                  "followUpDate": "2024-02-15"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appliedDate").value("2024-02-01"))
                .andExpect(jsonPath("$.notes").value("Updated notes"))
                .andExpect(jsonPath("$.followUpDate").value("2024-02-15"));
    }

    @Test
    void invalidInputReturnsBadRequestWithFieldErrors() throws Exception {
        String invalidRequest = """
                {
                  "company": "",
                  "position": "Engineer",
                  "appliedDate": "2999-01-01",
                  "notes": "%s"
                }
                """.formatted("n".repeat(1001));

        mockMvc.perform(put("/api/applications/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.company").exists())
                .andExpect(jsonPath("$.fieldErrors.appliedDate").exists())
                .andExpect(jsonPath("$.fieldErrors.notes").exists());
    }

    @Test
    void updateMissingApplicationReturnsNotFound() throws Exception {
        when(service.update(eq(99L), any(JobApplicationsRequest.class)))
                .thenThrow(new NotFoundException("Job application", 99L));

        mockMvc.perform(put("/api/applications/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "company": "Example Co",
                                  "position": "Engineer"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Job application with id 99 not found"));
    }

    @Test
    void getAllWithStatusFilterReturnsMatchingApplications() throws Exception {
        when(service.findAll("INTERVIEW", null, null))
                .thenReturn(List.of(response(12L, JobStatus.INTERVIEW, LocalDate.now(), null)));

        mockMvc.perform(get("/api/applications").param("status", "INTERVIEW"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("INTERVIEW"));
    }

    @Test
    void getAllWithCompanySearchReturnsMatchingApplications() throws Exception {
        when(service.findAll(null, "example", null))
                .thenReturn(List.of(response(12L, LocalDate.now(), null)));

        mockMvc.perform(get("/api/applications").param("company", "example"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].company").value("Example Co"));
    }

    @Test
    void getAllWithSortKeepsPrototypeOrder() throws Exception {
        when(service.findAll(null, null, "company,desc"))
                .thenReturn(List.of(
                        response(12L, LocalDate.now(), null),
                        response(13L, LocalDate.now(), null)
                ));

        mockMvc.perform(get("/api/applications").param("sort", "company,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(12))
                .andExpect(jsonPath("$[1].id").value(13));
    }

    @Test
    void getAllCombinesStatusCompanyAndSortParameters() throws Exception {
        when(service.findAll("INTERVIEW", "Example", "appliedDate,desc"))
                .thenReturn(List.of(response(12L, JobStatus.INTERVIEW, LocalDate.now(), null)));

        mockMvc.perform(get("/api/applications")
                        .param("status", "INTERVIEW")
                        .param("company", "Example")
                        .param("sort", "appliedDate,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("INTERVIEW"));
    }

    @Test
    void getAllPassesInclusiveDateParametersAlongsideExistingFilters() throws Exception {
        LocalDate appliedFrom = LocalDate.of(2024, 1, 1);
        LocalDate appliedTo = LocalDate.of(2024, 1, 31);
        when(service.findAll("INTERVIEW", "Example", "appliedDate,desc", appliedFrom, appliedTo))
                .thenReturn(List.of(response(12L, JobStatus.INTERVIEW, appliedFrom, null)));

        mockMvc.perform(get("/api/applications")
                        .param("status", "INTERVIEW")
                        .param("company", "Example")
                        .param("sort", "appliedDate,desc")
                        .param("appliedFrom", appliedFrom.toString())
                        .param("appliedTo", appliedTo.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].appliedDate").value("2024-01-01"));
    }

    @Test
    void getAllWithInvalidAppliedDateReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/applications").param("appliedFrom", "not-a-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'appliedFrom'"));
    }

    @Test
    void getAllWithReversedDateRangeReturnsBadRequest() throws Exception {
        when(service.findAll(
                null,
                null,
                null,
                LocalDate.of(2024, 2, 1),
                LocalDate.of(2024, 1, 1)
        )).thenThrow(new IllegalArgumentException("appliedFrom must be on or before appliedTo"));

        mockMvc.perform(get("/api/applications")
                        .param("appliedFrom", "2024-02-01")
                        .param("appliedTo", "2024-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("appliedFrom must be on or before appliedTo"));
    }

    @Test
    void getRemindersSeparatesOverdueAndUpcomingApplications() throws Exception {
        LocalDate today = LocalDate.now();
        when(service.getReminders()).thenReturn(new RemindersResponse(
                List.of(response(12L, today.minusDays(1), today.minusDays(1), null)),
                List.of(response(13L, today, today, null))
        ));

        mockMvc.perform(get("/api/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdue.length()").value(1))
                .andExpect(jsonPath("$.overdue[0].followUpDate").value(today.minusDays(1).toString()))
                .andExpect(jsonPath("$.upcoming.length()").value(1))
                .andExpect(jsonPath("$.upcoming[0].followUpDate").value(today.toString()));
    }

    @Test
    void getAllWithInvalidStatusReturnsBadRequest() throws Exception {
        when(service.findAll("IN_PROGRESS", null, null))
                .thenThrow(new IllegalArgumentException("No enum constant JobStatus.IN_PROGRESS"));

        mockMvc.perform(get("/api/applications").param("status", "IN_PROGRESS"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchStatusReturnsUpdatedStatus() throws Exception {
        when(service.updateStatus(12L, JobStatus.INTERVIEW))
                .thenReturn(response(12L, JobStatus.INTERVIEW, LocalDate.now(), "Initial notes"));

        mockMvc.perform(patch("/api/applications/12/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "INTERVIEW"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INTERVIEW"));
    }

    @Test
    void patchStatusDisallowedTransitionReturnsConflict() throws Exception {
        when(service.updateStatus(12L, JobStatus.OFFER))
                .thenThrow(new InvalidStatusTransitionException(
                        "Status transition from APPLIED to OFFER is not allowed"
                ));

        mockMvc.perform(patch("/api/applications/12/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "OFFER"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Status transition from APPLIED to OFFER is not allowed"
                ));
    }

    @Test
    void patchStatusMissingValueReturnsBadRequest() throws Exception {
        mockMvc.perform(patch("/api/applications/12/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.status").exists());
    }

    @Test
    void patchStatusMissingApplicationReturnsNotFound() throws Exception {
        when(service.updateStatus(99L, JobStatus.INTERVIEW))
                .thenThrow(new NotFoundException("Job application", 99L));

        mockMvc.perform(patch("/api/applications/99/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "INTERVIEW"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Job application with id 99 not found"));
    }

    @Test
    void getStatusHistoryReturnsEntriesOldestFirst() throws Exception {
        when(service.getStatusHistory(12L)).thenReturn(List.of(
                new StatusHistoryResponse(
                        null,
                        JobStatus.APPLIED,
                        Instant.parse("2024-01-01T10:00:00Z"),
                        3
                ),
                new StatusHistoryResponse(
                        JobStatus.APPLIED,
                        JobStatus.INTERVIEW,
                        Instant.parse("2024-01-04T10:00:00Z"),
                        5
                )
        ));

        mockMvc.perform(get("/api/applications/12/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].fromStatus").value(nullValue()))
                .andExpect(jsonPath("$[0].toStatus").value("APPLIED"))
                .andExpect(jsonPath("$[0].changedAt").value("2024-01-01T10:00:00Z"))
                .andExpect(jsonPath("$[0].daysInStatus").value(3))
                .andExpect(jsonPath("$[1].fromStatus").value("APPLIED"))
                .andExpect(jsonPath("$[1].toStatus").value("INTERVIEW"));
    }

    @Test
    void getStatusHistoryMissingApplicationReturnsNotFound() throws Exception {
        when(service.getStatusHistory(404L))
                .thenThrow(new NotFoundException("Job application", 404L));

        mockMvc.perform(get("/api/applications/404/history"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Job application with id 404 not found"));
    }

    private JobApplicationsResponse response(Long id, LocalDate appliedDate, String notes) {
        return response(id, JobStatus.APPLIED, appliedDate, notes);
    }

    private JobApplicationsResponse response(
            Long id,
            LocalDate appliedDate,
            LocalDate followUpDate,
            String notes
    ) {
        return new JobApplicationsResponse(
                id,
                "Example Co",
                "Engineer",
                JobStatus.APPLIED,
                appliedDate,
                followUpDate,
                "https://example.test/job",
                notes
        );
    }

    private JobApplicationsResponse response(
            Long id,
            JobStatus status,
            LocalDate appliedDate,
            String notes
    ) {
        return new JobApplicationsResponse(
                id,
                "Example Co",
                "Engineer",
                status,
                appliedDate,
                "https://example.test/job",
                notes
        );
    }
}
