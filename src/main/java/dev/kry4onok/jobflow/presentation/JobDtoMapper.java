package dev.kry4onok.jobflow.presentation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kry4onok.jobflow.application.SubmitJobCommand;
import dev.kry4onok.jobflow.domain.DomainException;
import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobPriority;
import dev.kry4onok.jobflow.presentation.dto.CreateJobRequest;
import dev.kry4onok.jobflow.presentation.dto.JobResponse;
import org.springframework.stereotype.Component;

@Component
class JobDtoMapper {

    private final ObjectMapper objectMapper;

    JobDtoMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    SubmitJobCommand toCommand(CreateJobRequest request) {
        return new SubmitJobCommand(
                request.type(),
                request.priority() == null ? JobPriority.NORMAL : request.priority(),
                writePayload(request.payload()),
                request.idempotencyKey(),
                request.maxAttempts(),
                request.scheduledAt()
        );
    }

    JobResponse toResponse(Job job) {
        return new JobResponse(
                job.id(),
                job.type(),
                job.priority(),
                readPayload(job.payload()),
                job.idempotencyKey(),
                job.maxAttempts(),
                job.attempts(),
                job.status(),
                job.scheduledAt(),
                job.createdAt(),
                job.startedAt(),
                job.finishedAt(),
                job.lockedBy(),
                job.lockedUntil(),
                job.lastError()
        );
    }

    private String writePayload(JsonNode payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            throw new DomainException("Payload must be valid JSON");
        }
    }

    private JsonNode readPayload(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (JsonProcessingException ex) {
            throw new DomainException("Stored payload is not valid JSON");
        }
    }
}
