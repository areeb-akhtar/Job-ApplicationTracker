package com.jobtracker.controller;

import com.jobtracker.application.JobStatus;
import com.jobtracker.dto.JobApplicationsRequest;
import com.jobtracker.dto.JobApplicationsResponse;
import com.jobtracker.error.GlobalExceptionHandler;
import com.jobtracker.error.NotFoundException;
import com.jobtracker.service.JobApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobApplicationController.class)
@Import(GlobalExceptionHandler.class)
class JobApplicationControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobApplicationService service;

    @Test
    void createReturnsCreated() throws Exception {
        when(service.create(any(JobApplicationsRequest.class)))
                .thenReturn(response(12L, LocalDate.now(), "Initial notes"));

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "company": "Example Co",
                                  "position": "Engineer",
                                  "notes": "Initial notes"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.notes").value("Initial notes"));
    }

    @Test
    void updateReturnsOk() throws Exception {
        when(service.update(eq(12L), any(JobApplicationsRequest.class)))
                .thenReturn(response(12L, LocalDate.of(2024, 2, 1), "Updated notes"));

        mockMvc.perform(put("/api/applications/12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "company": "Example Co",
                                  "position": "Engineer",
                                  "appliedDate": "2024-02-01",
                                  "notes": "Updated notes"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appliedDate").value("2024-02-01"))
                .andExpect(jsonPath("$.notes").value("Updated notes"));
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

    private JobApplicationsResponse response(Long id, LocalDate appliedDate, String notes) {
        return new JobApplicationsResponse(
                id,
                "Example Co",
                "Engineer",
                JobStatus.APPLIED,
                appliedDate,
                "https://example.test/job",
                notes
        );
    }
}
