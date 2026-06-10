package dev.kry4onok.jobflow.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JobTest {

    private final Instant now = Instant.parse("2026-06-10T10:00:00Z");
    private final RetryPolicy retryPolicy = new RetryPolicy(Duration.ofSeconds(10), Duration.ofMinutes(5));

    @Test
    void markFailed_whenAttemptsRemain_shouldScheduleRetry() {
        Job job = Job.create(JobType.EMAIL, JobPriority.HIGH, "{\"to\":\"a@b.com\",\"subject\":\"Hi\"}", null, 3, null, now);
        job.markStarted("worker-1", now.plusSeconds(30), now);

        job.markFailed("SMTP unavailable", retryPolicy, now);

        assertThat(job.status()).isEqualTo(JobStatus.RETRY_SCHEDULED);
        assertThat(job.attempts()).isEqualTo(1);
        assertThat(job.scheduledAt()).isEqualTo(now.plusSeconds(10));
        assertThat(job.lastError()).isEqualTo("SMTP unavailable");
        assertThat(job.lockedBy()).isNull();
    }

    @Test
    void markFailed_whenAttemptsAreExhausted_shouldMoveToDeadLetter() {
        Job job = Job.create(JobType.WEBHOOK, JobPriority.NORMAL, "{\"url\":\"https://example.com\"}", null, 1, null, now);
        job.markStarted("worker-1", now.plusSeconds(30), now);

        job.markFailed("Timeout", retryPolicy, now);

        assertThat(job.status()).isEqualTo(JobStatus.DEAD_LETTER);
        assertThat(job.finishedAt()).isEqualTo(now);
    }

    @Test
    void retryFromDeadLetter_whenJobIsNotDeadLetter_shouldThrow() {
        Job job = Job.create(JobType.REPORT, JobPriority.NORMAL, "{\"reportName\":\"daily\"}", null, 3, null, now);

        assertThatThrownBy(() -> job.retryFromDeadLetter(now))
                .isInstanceOf(DomainException.class);
    }
}
