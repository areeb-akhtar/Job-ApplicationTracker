package com.jobtracker.client;

import java.time.Instant;

public record StatusHistoryEntry(
        String fromStatus,
        String toStatus,
        Instant changedAt,
        long daysInStatus
) {
}
