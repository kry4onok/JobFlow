package dev.kry4onok.jobflow.application;

import dev.kry4onok.jobflow.domain.JobPriority;
import dev.kry4onok.jobflow.domain.JobType;

import java.time.Instant;

public record SubmitJobCommand(
        JobType type,
        JobPriority priority,
        String payload,
        String idempotencyKey,
        Integer maxAttempts,
        Instant scheduledAt
) {
}
