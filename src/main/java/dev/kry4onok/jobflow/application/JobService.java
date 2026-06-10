package dev.kry4onok.jobflow.application;

import dev.kry4onok.jobflow.config.JobFlowProperties;
import dev.kry4onok.jobflow.domain.DomainException;
import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobNotFoundException;
import dev.kry4onok.jobflow.domain.JobPriority;
import dev.kry4onok.jobflow.domain.JobStatus;
import dev.kry4onok.jobflow.domain.RetryPolicy;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final Clock clock;
    private final RetryPolicy retryPolicy;

    public JobService(JobRepository jobRepository, Clock clock, JobFlowProperties properties) {
        this.jobRepository = Objects.requireNonNull(jobRepository, "jobRepository cannot be null");
        this.clock = Objects.requireNonNull(clock, "clock cannot be null");
        this.retryPolicy = new RetryPolicy(properties.getRetry().getBaseDelay(), properties.getRetry().getMaxDelay());
    }

    @Transactional
    public SubmitJobResult submit(SubmitJobCommand command) {
        Objects.requireNonNull(command, "command cannot be null");

        if (command.type() == null) {
            throw new DomainException("type cannot be null");
        }

        if (command.idempotencyKey() != null && !command.idempotencyKey().isBlank()) {
            var existing = jobRepository.findByIdempotencyKey(command.idempotencyKey());
            if (existing.isPresent()) {
                return new SubmitJobResult(existing.get(), false);
            }
        }

        int maxAttempts = command.maxAttempts() == null ? 3 : command.maxAttempts();
        Job job = Job.create(
                command.type(),
                command.priority() == null ? JobPriority.NORMAL : command.priority(),
                command.payload(),
                command.idempotencyKey(),
                maxAttempts,
                command.scheduledAt(),
                clock.instant()
        );

        try {
            return new SubmitJobResult(jobRepository.insert(job), true);
        } catch (DuplicateKeyException ex) {
            return new SubmitJobResult(
                    jobRepository.findByIdempotencyKey(command.idempotencyKey())
                            .orElseThrow(() -> ex),
                    false
            );
        }
    }

    @Transactional(readOnly = true)
    public Job get(UUID id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Job> find(JobStatus status, dev.kry4onok.jobflow.domain.JobType type, int limit) {
        return jobRepository.find(status, type, new JobQuery(status, type, limit).limit());
    }

    @Transactional
    public Job cancel(UUID id) {
        Job job = get(id);
        job.cancel(clock.instant());
        return jobRepository.update(job);
    }

    @Transactional
    public Job retry(UUID id) {
        Job job = get(id);
        job.retryFromDeadLetter(clock.instant());
        return jobRepository.update(job);
    }

    @Transactional(readOnly = true)
    public Map<JobStatus, Long> stats() {
        return jobRepository.countByStatus();
    }

    RetryPolicy retryPolicy() {
        return retryPolicy;
    }
}
