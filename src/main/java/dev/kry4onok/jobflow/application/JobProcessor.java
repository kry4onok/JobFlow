package dev.kry4onok.jobflow.application;

import dev.kry4onok.jobflow.config.JobFlowProperties;
import dev.kry4onok.jobflow.domain.Job;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "jobflow.worker", name = "enabled", havingValue = "true", matchIfMissing = true)
public class JobProcessor {

    private static final Logger log = LoggerFactory.getLogger(JobProcessor.class);

    private final JobRepository jobRepository;
    private final JobHandlerRegistry handlerRegistry;
    private final JobFlowProperties properties;
    private final Clock clock;
    private final JobService jobService;
    private final Counter processedCounter;
    private final Counter failedCounter;

    public JobProcessor(
            JobRepository jobRepository,
            JobHandlerRegistry handlerRegistry,
            JobFlowProperties properties,
            Clock clock,
            JobService jobService,
            MeterRegistry meterRegistry
    ) {
        this.jobRepository = jobRepository;
        this.handlerRegistry = handlerRegistry;
        this.properties = properties;
        this.clock = clock;
        this.jobService = jobService;
        this.processedCounter = Counter.builder("jobflow.jobs.processed").register(meterRegistry);
        this.failedCounter = Counter.builder("jobflow.jobs.failed").register(meterRegistry);
    }

    @Scheduled(fixedDelayString = "#{@jobFlowProperties.worker.pollDelay.toMillis()}")
    public void poll() {
        recoverExpiredJobs();

        Instant now = clock.instant();
        Instant lockedUntil = now.plus(properties.getWorker().getLockDuration());
        List<Job> jobs = jobRepository.lockDueJobs(
                properties.getWorker().getWorkerId(),
                lockedUntil,
                now,
                properties.getWorker().getBatchSize()
        );

        for (Job job : jobs) {
            process(job);
        }
    }

    @Transactional
    void recoverExpiredJobs() {
        int recovered = jobRepository.recoverExpiredRunningJobs(clock.instant());
        if (recovered > 0) {
            log.warn("Recovered {} expired running jobs", recovered);
        }
    }

    @Transactional
    void process(Job job) {
        try {
            handlerRegistry.handlerFor(job.type()).handle(job);
            job.markCompleted(clock.instant());
            processedCounter.increment();
        } catch (Exception ex) {
            job.markFailed(ex.getMessage(), jobService.retryPolicy(), clock.instant());
            failedCounter.increment();
            log.warn("Job {} failed with status {}", job.id(), job.status(), ex);
        }

        jobRepository.update(job);
    }
}
