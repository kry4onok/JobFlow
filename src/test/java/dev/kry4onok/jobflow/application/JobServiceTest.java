package dev.kry4onok.jobflow.application;

import dev.kry4onok.jobflow.config.JobFlowProperties;
import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobStatus;
import dev.kry4onok.jobflow.domain.JobType;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JobServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-06-10T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void submit_whenIdempotencyKeyAlreadyExists_shouldReturnExistingJob() {
        FakeJobRepository repository = new FakeJobRepository();
        JobService service = new JobService(repository, clock, new JobFlowProperties());

        SubmitJobCommand command = new SubmitJobCommand(
                JobType.EMAIL,
                null,
                "{\"to\":\"a@b.com\",\"subject\":\"Hi\"}",
                "welcome-email-1",
                3,
                null
        );

        SubmitJobResult first = service.submit(command);
        SubmitJobResult second = service.submit(command);

        assertThat(first.created()).isTrue();
        assertThat(second.created()).isFalse();
        assertThat(second.job().id()).isEqualTo(first.job().id());
    }

    private static class FakeJobRepository implements JobRepository {

        private final Map<UUID, Job> jobs = new LinkedHashMap<>();

        @Override
        public Job insert(Job job) {
            if (job.idempotencyKey() != null && findByIdempotencyKey(job.idempotencyKey()).isPresent()) {
                throw new DuplicateKeyException("Duplicate idempotency key");
            }
            jobs.put(job.id(), job);
            return job;
        }

        @Override
        public Job update(Job job) {
            jobs.put(job.id(), job);
            return job;
        }

        @Override
        public Optional<Job> findById(UUID id) {
            return Optional.ofNullable(jobs.get(id));
        }

        @Override
        public Optional<Job> findByIdempotencyKey(String idempotencyKey) {
            return jobs.values().stream()
                    .filter(job -> idempotencyKey.equals(job.idempotencyKey()))
                    .findFirst();
        }

        @Override
        public List<Job> find(JobStatus status, JobType type, int limit) {
            return jobs.values().stream().limit(limit).toList();
        }

        @Override
        public List<Job> lockDueJobs(String workerId, Instant lockUntil, Instant now, int limit) {
            return List.of();
        }

        @Override
        public int recoverExpiredRunningJobs(Instant now) {
            return 0;
        }

        @Override
        public Map<JobStatus, Long> countByStatus() {
            Map<JobStatus, Long> result = new EnumMap<>(JobStatus.class);
            for (JobStatus status : JobStatus.values()) {
                result.put(status, 0L);
            }
            return result;
        }
    }
}
