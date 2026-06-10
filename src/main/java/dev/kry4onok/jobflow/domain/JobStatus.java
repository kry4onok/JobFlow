package dev.kry4onok.jobflow.domain;

public enum JobStatus {
    QUEUED,
    RUNNING,
    RETRY_SCHEDULED,
    COMPLETED,
    DEAD_LETTER,
    CANCELLED
}
