package dev.kry4onok.jobflow.application;

import dev.kry4onok.jobflow.domain.DomainException;
import dev.kry4onok.jobflow.domain.JobType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class JobHandlerRegistry {

    private final Map<JobType, JobHandler> handlers = new EnumMap<>(JobType.class);

    public JobHandlerRegistry(List<JobHandler> jobHandlers) {
        for (JobHandler handler : jobHandlers) {
            handlers.put(handler.type(), handler);
        }
    }

    public JobHandler handlerFor(JobType type) {
        JobHandler handler = handlers.get(type);
        if (handler == null) {
            throw new DomainException("No handler registered for job type: " + type);
        }
        return handler;
    }
}
