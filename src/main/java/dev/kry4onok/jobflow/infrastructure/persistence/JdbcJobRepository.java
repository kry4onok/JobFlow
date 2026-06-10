package dev.kry4onok.jobflow.infrastructure.persistence;

import dev.kry4onok.jobflow.application.JobRepository;
import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobPriority;
import dev.kry4onok.jobflow.domain.JobStatus;
import dev.kry4onok.jobflow.domain.JobType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcJobRepository implements JobRepository {

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<Job> rowMapper = this::mapJob;

    public JdbcJobRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Job insert(Job job) {
        jdbcTemplate.update("""
                INSERT INTO jobs (
                    id, type, priority, priority_score, payload, idempotency_key,
                    max_attempts, attempts, status, scheduled_at, created_at,
                    started_at, finished_at, locked_by, locked_until, last_error
                )
                VALUES (?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                job.id(),
                job.type().name(),
                job.priority().name(),
                job.priority().score(),
                job.payload(),
                job.idempotencyKey(),
                job.maxAttempts(),
                job.attempts(),
                job.status().name(),
                timestamp(job.scheduledAt()),
                timestamp(job.createdAt()),
                timestamp(job.startedAt()),
                timestamp(job.finishedAt()),
                job.lockedBy(),
                timestamp(job.lockedUntil()),
                job.lastError()
        );
        return findById(job.id()).orElseThrow();
    }

    @Override
    public Job update(Job job) {
        jdbcTemplate.update("""
                UPDATE jobs
                SET type = ?,
                    priority = ?,
                    priority_score = ?,
                    payload = CAST(? AS jsonb),
                    idempotency_key = ?,
                    max_attempts = ?,
                    attempts = ?,
                    status = ?,
                    scheduled_at = ?,
                    started_at = ?,
                    finished_at = ?,
                    locked_by = ?,
                    locked_until = ?,
                    last_error = ?
                WHERE id = ?
                """,
                job.type().name(),
                job.priority().name(),
                job.priority().score(),
                job.payload(),
                job.idempotencyKey(),
                job.maxAttempts(),
                job.attempts(),
                job.status().name(),
                timestamp(job.scheduledAt()),
                timestamp(job.startedAt()),
                timestamp(job.finishedAt()),
                job.lockedBy(),
                timestamp(job.lockedUntil()),
                job.lastError(),
                job.id()
        );
        return findById(job.id()).orElseThrow();
    }

    @Override
    public Optional<Job> findById(UUID id) {
        return jdbcTemplate.query("SELECT * FROM jobs WHERE id = ?", rowMapper, id)
                .stream()
                .findFirst();
    }

    @Override
    public Optional<Job> findByIdempotencyKey(String idempotencyKey) {
        return jdbcTemplate.query("SELECT * FROM jobs WHERE idempotency_key = ?", rowMapper, idempotencyKey)
                .stream()
                .findFirst();
    }

    @Override
    public List<Job> find(JobStatus status, JobType type, int limit) {
        StringBuilder sql = new StringBuilder("SELECT * FROM jobs WHERE 1 = 1");
        List<Object> args = new ArrayList<>();

        if (status != null) {
            sql.append(" AND status = ?");
            args.add(status.name());
        }
        if (type != null) {
            sql.append(" AND type = ?");
            args.add(type.name());
        }

        sql.append(" ORDER BY created_at DESC LIMIT ?");
        args.add(limit);

        return jdbcTemplate.query(sql.toString(), rowMapper, args.toArray());
    }

    @Override
    public List<Job> lockDueJobs(String workerId, Instant lockUntil, Instant now, int limit) {
        return jdbcTemplate.query("""
                WITH picked AS (
                    SELECT id
                    FROM jobs
                    WHERE status IN ('QUEUED', 'RETRY_SCHEDULED')
                      AND scheduled_at <= ?
                    ORDER BY priority_score DESC, scheduled_at ASC, created_at ASC
                    LIMIT ?
                    FOR UPDATE SKIP LOCKED
                )
                UPDATE jobs
                SET status = 'RUNNING',
                    locked_by = ?,
                    locked_until = ?,
                    started_at = COALESCE(started_at, ?)
                WHERE id IN (SELECT id FROM picked)
                RETURNING *
                """,
                rowMapper,
                timestamp(now),
                limit,
                workerId,
                timestamp(lockUntil),
                timestamp(now)
        );
    }

    @Override
    public int recoverExpiredRunningJobs(Instant now) {
        return jdbcTemplate.update("""
                UPDATE jobs
                SET attempts = attempts + 1,
                    status = CASE
                        WHEN attempts + 1 >= max_attempts THEN 'DEAD_LETTER'
                        ELSE 'RETRY_SCHEDULED'
                    END,
                    scheduled_at = CASE
                        WHEN attempts + 1 >= max_attempts THEN scheduled_at
                        ELSE ?
                    END,
                    finished_at = CASE
                        WHEN attempts + 1 >= max_attempts THEN ?
                        ELSE finished_at
                    END,
                    locked_by = NULL,
                    locked_until = NULL,
                    last_error = 'Worker lock expired before completion'
                WHERE status = 'RUNNING'
                  AND locked_until < ?
                """,
                timestamp(now),
                timestamp(now),
                timestamp(now)
        );
    }

    @Override
    public Map<JobStatus, Long> countByStatus() {
        Map<JobStatus, Long> result = new EnumMap<>(JobStatus.class);
        for (JobStatus status : JobStatus.values()) {
            result.put(status, 0L);
        }

        jdbcTemplate.queryForList("SELECT status, COUNT(*) AS total FROM jobs GROUP BY status")
                .forEach(row -> result.put(
                        JobStatus.valueOf((String) row.get("status")),
                        ((Number) row.get("total")).longValue()
                ));

        return result;
    }

    private Job mapJob(ResultSet rs, int rowNum) throws SQLException {
        return new Job(
                rs.getObject("id", UUID.class),
                JobType.valueOf(rs.getString("type")),
                JobPriority.valueOf(rs.getString("priority")),
                rs.getString("payload"),
                rs.getString("idempotency_key"),
                rs.getInt("max_attempts"),
                rs.getInt("attempts"),
                JobStatus.valueOf(rs.getString("status")),
                instant(rs, "scheduled_at"),
                instant(rs, "created_at"),
                instant(rs, "started_at"),
                instant(rs, "finished_at"),
                rs.getString("locked_by"),
                instant(rs, "locked_until"),
                rs.getString("last_error")
        );
    }

    private static Timestamp timestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}
