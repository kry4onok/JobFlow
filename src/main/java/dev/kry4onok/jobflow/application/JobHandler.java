package dev.kry4onok.jobflow.application;

import dev.kry4onok.jobflow.domain.Job;
import dev.kry4onok.jobflow.domain.JobType;

public interface JobHandler {

    JobType type();

    void handle(Job job);
}
