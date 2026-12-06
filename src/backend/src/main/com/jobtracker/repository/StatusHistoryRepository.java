package com.jobtracker.repository;

import com.jobtracker.application.StatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {
    List<StatusHistory> findByApplication_IdOrderByChangedAtAscIdAsc(Long applicationId);

    void deleteByApplication_Id(Long applicationId);
}
