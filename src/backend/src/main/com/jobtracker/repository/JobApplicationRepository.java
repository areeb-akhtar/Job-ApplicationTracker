package com.jobtracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.jobtracker.application.JobApplication;
import com.jobtracker.application.JobStatus;

import java.util.List;
import java.time.LocalDate;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    List<JobApplication> findByStatus(JobStatus status);

    List<JobApplication> findByCompanyContainingIgnoreCase(String company);

    List<JobApplication> findByStatusAndCompanyContainingIgnoreCase(JobStatus status, String company);

    List<JobApplication> findByFollowUpDateBeforeOrderByFollowUpDateAsc(LocalDate date);

    List<JobApplication> findByFollowUpDateGreaterThanEqualOrderByFollowUpDateAsc(LocalDate date);
}
