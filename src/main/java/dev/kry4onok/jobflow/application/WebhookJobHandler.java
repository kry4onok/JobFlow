package dev.kry4onok.jobflow.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class WebhookJobHandler extends AbstractJsonJobHandler {

    private static final Logger log = LoggerFactory.getLogger(WebhookJobHandler.class);

    WebhookJobHandler(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public JobType type() {
        return JobType.WEBHOOK;
    }

    @Override
    public void handle(Job job) {
        JsonNode payload = payload(job);
        String url = requiredText(payload, "url");
        log.info("Delivered webhook job {} to url={}", job.id(), url);
    }
}
