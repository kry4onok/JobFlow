package dev.kry4onok.jobflow.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class EmailJobHandler extends AbstractJsonJobHandler {

    private static final Logger log = LoggerFactory.getLogger(EmailJobHandler.class);

    EmailJobHandler(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public JobType type() {
        return JobType.EMAIL;
    }

    @Override
    public void handle(Job job) {
        JsonNode payload = payload(job);
        String to = requiredText(payload, "to");
        String subject = requiredText(payload, "subject");
        log.info("Sent email job {} to={} subject={}", job.id(), to, subject);
    }
}
