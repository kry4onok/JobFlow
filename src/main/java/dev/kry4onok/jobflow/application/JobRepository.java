package dev.kry4onok.jobflow.application;

import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobStatus;
import dev.kry4onok.jobflow.domain.JobType;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface JobRepository {

    Job insert(Job job);

    Job update(Job job);

    Optional<Job> findById(UUID id);

    Optional<Job> findByIdempotencyKey(String idempotencyKey);

    List<Job> find(JobStatus status, JobType type, int limit);

    List<Job> lockDueJobs(String workerId, Instant lockUntil, Instant now, int limit);

    int recoverExpiredRunningJobs(Instant now);

    Map<JobStatus, Long> countByStatus();
}
