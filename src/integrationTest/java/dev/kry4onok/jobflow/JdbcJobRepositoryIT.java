package dev.kry4onok.jobflow;

import dev.kry4onok.jobflow.application.JobRepository;
import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobPriority;
import dev.kry4onok.jobflow.domain.JobStatus;
import dev.kry4onok.jobflow.domain.JobType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(properties = "jobflow.worker.enabled=false")
class JdbcJobRepositoryIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("jobflow_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    JobRepository jobRepository;

    @Test
    void lockDueJobs_shouldPickDueJobsByPriorityAndMarkThemRunning() {
        Instant now = Instant.parse("2026-06-10T10:00:00Z");
        Job low = Job.create(JobType.EMAIL, JobPriority.LOW, "{\"to\":\"low@example.com\",\"subject\":\"Low\"}", null, 3, now, now);
        Job high = Job.create(JobType.REPORT, JobPriority.CRITICAL, "{\"reportName\":\"critical\"}", null, 3, now, now);

        jobRepository.insert(low);
        jobRepository.insert(high);

        List<Job> locked = jobRepository.lockDueJobs("worker-it", now.plusSeconds(60), now, 1);

        assertThat(locked).hasSize(1);
        assertThat(locked.getFirst().id()).isEqualTo(high.id());
        assertThat(locked.getFirst().status()).isEqualTo(JobStatus.RUNNING);
        assertThat(locked.getFirst().lockedBy()).isEqualTo("worker-it");

        List<Job> remaining = jobRepository.lockDueJobs("worker-it-2", now.plusSeconds(60), now, 10);
        assertThat(remaining).extracting(Job::id).containsExactly(low.id());
    }
}
