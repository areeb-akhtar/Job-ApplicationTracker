package com.jobtracker.dto;

import com.jobtracker.application.JobStatus;

import java.time.Instant;

public class StatusHistoryResponse {
    private final JobStatus fromStatus;
    private final JobStatus toStatus;
    private final Instant changedAt;
    private final long daysInStatus;

    public StatusHistoryResponse(
            JobStatus fromStatus,
            JobStatus toStatus,
            Instant changedAt,
            long daysInStatus
    ) {
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedAt = changedAt;
        this.daysInStatus = daysInStatus;
    }

    public JobStatus getFromStatus() { return fromStatus; }
    public JobStatus getToStatus() { return toStatus; }
    public Instant getChangedAt() { return changedAt; }
    public long getDaysInStatus() { return daysInStatus; }
}
