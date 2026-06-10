package dev.kry4onok.jobflow.presentation;

import dev.kry4onok.jobflow.application.JobService;
import dev.kry4onok.jobflow.application.SubmitJobResult;
import dev.kry4onok.jobflow.domain.JobStatus;
import dev.kry4onok.jobflow.domain.JobType;
import dev.kry4onok.jobflow.presentation.dto.CreateJobRequest;
import dev.kry4onok.jobflow.presentation.dto.JobResponse;
import dev.kry4onok.jobflow.presentation.dto.JobStatsResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final JobDtoMapper mapper;

    public JobController(JobService jobService, JobDtoMapper mapper) {
        this.jobService = jobService;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<JobResponse> submit(@Valid @RequestBody CreateJobRequest request) {
        SubmitJobResult result = jobService.submit(mapper.toCommand(request));
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(mapper.toResponse(result.job()));
    }

    @GetMapping
    public List<JobResponse> find(
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) JobType type,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return jobService.find(status, type, limit).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @GetMapping("/{jobId}")
    public JobResponse get(@PathVariable UUID jobId) {
        return mapper.toResponse(jobService.get(jobId));
    }

    @PatchMapping("/{jobId}/cancel")
    public JobResponse cancel(@PathVariable UUID jobId) {
        return mapper.toResponse(jobService.cancel(jobId));
    }

    @PatchMapping("/{jobId}/retry")
    public JobResponse retry(@PathVariable UUID jobId) {
        return mapper.toResponse(jobService.retry(jobId));
    }

    @GetMapping("/stats")
    public JobStatsResponse stats() {
        return new JobStatsResponse(jobService.stats());
    }
}
