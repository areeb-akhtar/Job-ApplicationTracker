package com.jobtracker.application;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "status_history")
public class StatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private JobApplication application;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20)
    private JobStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 20)
    private JobStatus toStatus;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    public StatusHistory() {}

    public Long getId() { return id; }
    public JobApplication getApplication() { return application; }
    public JobStatus getFromStatus() { return fromStatus; }
    public JobStatus getToStatus() { return toStatus; }
    public Instant getChangedAt() { return changedAt; }

    public void setId(Long id) { this.id = id; }
    public void setApplication(JobApplication application) { this.application = application; }
    public void setFromStatus(JobStatus fromStatus) { this.fromStatus = fromStatus; }
    public void setToStatus(JobStatus toStatus) { this.toStatus = toStatus; }
    public void setChangedAt(Instant changedAt) { this.changedAt = changedAt; }
}
