package dev.kry4onok.jobflow.presentation.dto;

import com.fasterxml.jackson.databind.JsonNode;
import dev.kry4onok.jobflow.domain.JobPriority;
import dev.kry4onok.jobflow.domain.JobStatus;
import dev.kry4onok.jobflow.domain.JobType;

import java.time.Instant;
import java.util.UUID;

public record JobResponse(
        UUID id,
        JobType type,
        JobPriority priority,
        JsonNode payload,
        String idempotencyKey,
        int maxAttempts,
        int attempts,
        JobStatus status,
        Instant scheduledAt,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        String lockedBy,
        Instant lockedUntil,
        String lastError
) {
}
