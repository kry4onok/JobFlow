package dev.kry4onok.jobflow.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class ReportJobHandler extends AbstractJsonJobHandler {

    private static final Logger log = LoggerFactory.getLogger(ReportJobHandler.class);

    ReportJobHandler(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public JobType type() {
        return JobType.REPORT;
    }

    @Override
    public void handle(Job job) {
        JsonNode payload = payload(job);
        String reportName = requiredText(payload, "reportName");
        log.info("Generated report job {} reportName={}", job.id(), reportName);
    }
}
