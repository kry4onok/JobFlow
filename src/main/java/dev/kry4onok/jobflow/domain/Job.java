package dev.kry4onok.jobflow.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Job {

    private final UUID id;
    private final JobType type;
    private final JobPriority priority;
    private final String payload;
    private final String idempotencyKey;
    private final int maxAttempts;
    private final Instant createdAt;
    private int attempts;
    private JobStatus status;
    private Instant scheduledAt;
    private Instant startedAt;
    private Instant finishedAt;
    private String lockedBy;
    private Instant lockedUntil;
    private String lastError;

    public Job(
            UUID id,
            JobType type,
            JobPriority priority,
            String payload,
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
        this.id = Objects.requireNonNull(id, "id cannot be null");
        this.type = Objects.requireNonNull(type, "type cannot be null");
        this.priority = Objects.requireNonNull(priority, "priority cannot be null");
        this.payload = requirePayload(payload);
        this.idempotencyKey = normalize(idempotencyKey);
        this.maxAttempts = requirePositive(maxAttempts, "maxAttempts");
        this.attempts = requireNonNegative(attempts, "attempts");
        this.status = Objects.requireNonNull(status, "status cannot be null");
        this.scheduledAt = Objects.requireNonNull(scheduledAt, "scheduledAt cannot be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.lockedBy = normalize(lockedBy);
        this.lockedUntil = lockedUntil;
        this.lastError = normalize(lastError);

        if (attempts > maxAttempts) {
            throw new DomainException("attempts cannot exceed maxAttempts");
        }
    }

    public static Job create(
            JobType type,
            JobPriority priority,
            String payload,
            String idempotencyKey,
            int maxAttempts,
            Instant scheduledAt,
            Instant now
    ) {
        return new Job(
                UUID.randomUUID(),
                type,
                priority == null ? JobPriority.NORMAL : priority,
                payload,
                idempotencyKey,
                maxAttempts,
                0,
                JobStatus.QUEUED,
                scheduledAt == null ? now : scheduledAt,
                now,
                null,
                null,
                null,
                null,
                null
        );
    }

    public void markStarted(String workerId, Instant lockedUntil, Instant now) {
        if (status != JobStatus.QUEUED && status != JobStatus.RETRY_SCHEDULED) {
            throw new DomainException("Only queued jobs can be started");
        }
        this.status = JobStatus.RUNNING;
        this.lockedBy = Objects.requireNonNull(workerId, "workerId cannot be null");
        this.lockedUntil = Objects.requireNonNull(lockedUntil, "lockedUntil cannot be null");
        if (startedAt == null) {
            this.startedAt = now;
        }
    }

    public void markCompleted(Instant now) {
        requireStatus(JobStatus.RUNNING, "complete");
        this.status = JobStatus.COMPLETED;
        this.finishedAt = Objects.requireNonNull(now, "now cannot be null");
        this.lockedBy = null;
        this.lockedUntil = null;
        this.lastError = null;
    }

    public void markFailed(String error, RetryPolicy retryPolicy, Instant now) {
        requireStatus(JobStatus.RUNNING, "fail");
        Objects.requireNonNull(retryPolicy, "retryPolicy cannot be null");
        Objects.requireNonNull(now, "now cannot be null");

        attempts++;
        lastError = truncate(error);
        lockedBy = null;
        lockedUntil = null;

        if (attempts >= maxAttempts) {
            status = JobStatus.DEAD_LETTER;
            finishedAt = now;
            return;
        }

        status = JobStatus.RETRY_SCHEDULED;
        scheduledAt = now.plus(retryPolicy.delayForAttempt(attempts));
    }

    public void cancel(Instant now) {
        if (status == JobStatus.COMPLETED || status == JobStatus.DEAD_LETTER) {
            throw new DomainException("Finished jobs cannot be cancelled");
        }
        this.status = JobStatus.CANCELLED;
        this.finishedAt = Objects.requireNonNull(now, "now cannot be null");
        this.lockedBy = null;
        this.lockedUntil = null;
    }

    public void retryFromDeadLetter(Instant now) {
        requireStatus(JobStatus.DEAD_LETTER, "retry");
        this.status = JobStatus.QUEUED;
        this.scheduledAt = Objects.requireNonNull(now, "now cannot be null");
        this.finishedAt = null;
        this.lockedBy = null;
        this.lockedUntil = null;
        this.lastError = null;
    }

    public UUID id() {
        return id;
    }

    public JobType type() {
        return type;
    }

    public JobPriority priority() {
        return priority;
    }

    public String payload() {
        return payload;
    }

    public String idempotencyKey() {
        return idempotencyKey;
    }

    public int maxAttempts() {
        return maxAttempts;
    }

    public int attempts() {
        return attempts;
    }

    public JobStatus status() {
        return status;
    }

    public Instant scheduledAt() {
        return scheduledAt;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public Instant finishedAt() {
        return finishedAt;
    }

    public String lockedBy() {
        return lockedBy;
    }

    public Instant lockedUntil() {
        return lockedUntil;
    }

    public String lastError() {
        return lastError;
    }

    private void requireStatus(JobStatus expected, String action) {
        if (status != expected) {
            throw new DomainException("Cannot " + action + " job with status " + status);
        }
    }

    private static String requirePayload(String payload) {
        String value = normalize(payload);
        if (value == null) {
            throw new DomainException("payload cannot be blank");
        }
        if (value.length() > 16_000) {
            throw new DomainException("payload is too large");
        }
        return value;
    }

    private static int requirePositive(int value, String name) {
        if (value < 1) {
            throw new DomainException(name + " must be positive");
        }
        return value;
    }

    private static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new DomainException(name + " cannot be negative");
        }
        return value;
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static String truncate(String value) {
        String normalized = normalize(value);
        if (normalized == null) {
            return "Unknown job failure";
        }
        return normalized.length() > 2_000 ? normalized.substring(0, 2_000) : normalized;
    }
}
