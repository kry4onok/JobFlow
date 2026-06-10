package dev.kry4onok.jobflow.presentation.dto;

import dev.kry4onok.jobflow.domain.JobStatus;

import java.util.Map;

public record JobStatsResponse(
        Map<JobStatus, Long> statuses
) {
}
