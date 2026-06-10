package dev.kry4onok.jobflow.application;

import dev.kry4onok.jobflow.domain.JobStatus;
import dev.kry4onok.jobflow.domain.JobType;

public record JobQuery(
        JobStatus status,
        JobType type,
        int limit
) {
    public JobQuery {
        if (limit < 1) {
            limit = 50;
        }
        if (limit > 200) {
            limit = 200;
        }
    }
}
