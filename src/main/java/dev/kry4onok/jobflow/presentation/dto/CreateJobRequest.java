package dev.kry4onok.jobflow.presentation.dto;

import com.fasterxml.jackson.databind.JsonNode;
import dev.kry4onok.jobflow.domain.JobPriority;
import dev.kry4onok.jobflow.domain.JobType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateJobRequest(
        @NotNull JobType type,
        JobPriority priority,
        @NotNull JsonNode payload,
        @Size(max = 128) String idempotencyKey,
        @Min(1) @Max(25) Integer maxAttempts,
        Instant scheduledAt
) {
}
