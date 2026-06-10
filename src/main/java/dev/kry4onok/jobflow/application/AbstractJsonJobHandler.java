package dev.kry4onok.jobflow.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kry4onok.jobflow.domain.DomainException;
import dev.kry4onok.jobflow.domain.Job;

import java.io.IOException;
import java.util.Objects;

abstract class AbstractJsonJobHandler implements JobHandler {

    private final ObjectMapper objectMapper;

    protected AbstractJsonJobHandler(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper cannot be null");
    }

    protected JsonNode payload(Job job) {
        try {
            JsonNode node = objectMapper.readTree(job.payload());
            if (node.path("simulateFailure").asBoolean(false)) {
                throw new DomainException("Simulated failure requested by payload");
            }
            return node;
        } catch (IOException ex) {
            throw new DomainException("Payload must be valid JSON");
        }
    }

    protected String requiredText(JsonNode payload, String field) {
        JsonNode value = payload.path(field);
        if (!value.isTextual() || value.asText().isBlank()) {
            throw new DomainException("Payload field '" + field + "' is required");
        }
        return value.asText();
    }
}
