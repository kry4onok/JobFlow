package dev.kry4onok.jobflow.application;

import dev.kry4onok.jobflow.domain.Job;

public record SubmitJobResult(
        Job job,
        boolean created
) {
}
