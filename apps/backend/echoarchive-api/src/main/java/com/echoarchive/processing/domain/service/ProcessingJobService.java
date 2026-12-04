package com.echoarchive.processing.domain.service;

import com.echoarchive.processing.domain.model.ProcessingEvent;
import com.echoarchive.processing.domain.model.ProcessingJob;
import com.echoarchive.processing.domain.model.ProcessingResult;
import com.echoarchive.processing.domain.model.ProcessingStatus;
import com.echoarchive.processing.domain.repository.ProcessingRetryService;
import com.echoarchive.processing.domain.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service for processing job management
 */
@Service
@Transactional
public class ProcessingJobService {
    
    private final ProcessingJobRepository jobRepository;
    private final ProcessingResultRepository resultRepository;
    private final ProcessingArtifactRepository artifactRepository;
    private final ProcessingEventRepository eventRepository;
    private final ProcessedMessageRepository processedMessageRepository;
    private final OutboxRepository outboxRepository;
    private final ProcessingRetryService retryService;
    
    public ProcessingJobService(
        ProcessingJobRepository jobRepository,
        ProcessingResultRepository resultRepository,
        ProcessingArtifactRepository artifactRepository,
        ProcessingEventRepository eventRepository,
        ProcessedMessageRepository processedMessageRepository,
        OutboxRepository outboxRepository,
        ProcessingRetryService retryService
    ) {
        this.jobRepository = jobRepository;
        this.resultRepository = resultRepository;
        this.artifactRepository = artifactRepository;
        this.eventRepository = eventRepository;
        this.processedMessageRepository = processedMessageRepository;
        this.outboxRepository = outboxRepository;
        this.retryService = retryService;
    }
    
    public ProcessingJob createJob(
        UUID organizationId,
        UUID mediaAssetId,
        String processingType,
        String processorVersion
    ) {
        var job = ProcessingJob.builder()
            .organizationId(organizationId)
            .mediaAssetId(mediaAssetId)
            .processingType(com.echoarchive.processing.domain.model.ProcessingType.fromCode(processingType))
            .processorVersion(processorVersion)
            .createdAt(Instant.now())
            .build();
        
        return jobRepository.save(job);
    }
    
    public ProcessingJob getJob(UUID jobId) {
        return jobRepository.findById(jobId)
            .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));
    }
    
    public List<ProcessingJob> getJobsByAssetId(UUID mediaAssetId) {
        return jobRepository.findByMediaAssetId(mediaAssetId);
    }
    
    public List<ProcessingJob> getJobsByOrganization(UUID organizationId) {
        return jobRepository.findByOrganizationId(organizationId);
    }
    
    @Transactional
    public ProcessingJob startJob(UUID jobId) {
        var job = jobRepository.findById(jobId)
            .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));
        
        if (job.getStatus() != ProcessingStatus.QUEUED) {
            throw new IllegalStateException("Job cannot be started from status: " + job.getStatus());
        }
        
        var updatedJob = ProcessingJob.builder()
            .id(job.getId())
            .organizationId(job.getOrganizationId())
            .mediaAssetId(job.getMediaAssetId())
            .processingType(job.getProcessingType())
            .processorVersion(job.getProcessorVersion())
            .status(ProcessingStatus.RUNNING)
            .attemptCount(job.getAttemptCount())
            .maxAttempts(job.getMaxAttempts())
            .startedAt(Instant.now())
            .createdAt(job.getCreatedAt())
            .version(job.getVersion() + 1)
            .build();
        
        var savedJob = jobRepository.save(updatedJob);
        logEvent(savedJob, ProcessingEvent.ProcessingEventType.JOB_STARTED, null, ProcessingStatus.RUNNING);
        
        return savedJob;
    }
    
    @Transactional
    public ProcessingJob completeJob(UUID jobId, Map<String, Object> resultMetadata, String textContent) {
        var job = jobRepository.findById(jobId)
            .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));
        
        if (job.getStatus() != ProcessingStatus.RUNNING) {
            throw new IllegalStateException("Job cannot be completed from status: " + job.getStatus());
        }
        
        var updatedJob = ProcessingJob.builder()
            .id(job.getId())
            .organizationId(job.getOrganizationId())
            .mediaAssetId(job.getMediaAssetId())
            .processingType(job.getProcessingType())
            .processorVersion(job.getProcessorVersion())
            .status(ProcessingStatus.COMPLETED)
            .attemptCount(job.getAttemptCount())
            .maxAttempts(job.getMaxAttempts())
            .startedAt(job.getStartedAt())
            .completedAt(Instant.now())
            .createdAt(job.getCreatedAt())
            .version(job.getVersion() + 1)
            .build();
        
        var savedJob = jobRepository.save(updatedJob);
        logEvent(savedJob, ProcessingEvent.ProcessingEventType.JOB_COMPLETED, ProcessingStatus.RUNNING, ProcessingStatus.COMPLETED);
        
        // Create result
        var result = ProcessingResult.builder()
            .jobId(job.getId())
            .mediaAssetId(job.getMediaAssetId())
            .resultType(job.getProcessingType().getCode())
            .contentJson(resultMetadata)
            .textContent(textContent)
            .metadata(resultMetadata)
            .createdAt(Instant.now())
            .build();
        
        resultRepository.save(result);
        
        return savedJob;
    }
    
    @Transactional
    public ProcessingJob failJob(UUID jobId, String errorCode, String errorMessage) {
        var job = jobRepository.findById(jobId)
            .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));
        
        if (job.getStatus() != ProcessingStatus.RUNNING) {
            throw new IllegalStateException("Job cannot be failed from status: " + job.getStatus());
        }
        
        int nextAttempt = job.getAttemptCount() + 1;
        
        // Check if we should retry
        if (retryService.isRetryable(nextAttempt, job.getMaxAttempts())) {
            var nextRetryAt = retryService.calculateNextRetry(nextAttempt);
            
            var updatedJob = ProcessingJob.builder()
                .id(job.getId())
                .organizationId(job.getOrganizationId())
                .mediaAssetId(job.getMediaAssetId())
                .processingType(job.getProcessingType())
                .processorVersion(job.getProcessorVersion())
                .status(ProcessingStatus.RETRY_WAIT)
                .attemptCount(nextAttempt)
                .maxAttempts(job.getMaxAttempts())
                .startedAt(job.getStartedAt())
                .completedAt(null)
                .nextRetryAt(nextRetryAt)
                .errorCode(errorCode)
                .errorMessage(errorMessage)
                .createdAt(job.getCreatedAt())
                .version(job.getVersion() + 1)
                .build();
            
            var savedJob = jobRepository.save(updatedJob);
            logEvent(savedJob, ProcessingEvent.ProcessingEventType.JOB_FAILED, ProcessingStatus.RUNNING, ProcessingStatus.RETRY_WAIT);
            
            return savedJob;
        }
        
        // Permanently fail
        var updatedJob = ProcessingJob.builder()
            .id(job.getId())
            .organizationId(job.getOrganizationId())
            .mediaAssetId(job.getMediaAssetId())
            .processingType(job.getProcessingType())
            .processorVersion(job.getProcessorVersion())
            .status(ProcessingStatus.FAILED)
            .attemptCount(nextAttempt)
            .maxAttempts(job.getMaxAttempts())
            .startedAt(job.getStartedAt())
            .completedAt(Instant.now())
            .nextRetryAt(null)
            .errorCode(errorCode)
            .errorMessage(errorMessage)
            .createdAt(job.getCreatedAt())
            .version(job.getVersion() + 1)
            .build();
        
        var savedJob = jobRepository.save(updatedJob);
        logEvent(savedJob, ProcessingEvent.ProcessingEventType.JOB_FAILED, ProcessingStatus.RUNNING, ProcessingStatus.FAILED);
        
        return savedJob;
    }
    
    @Transactional
    public ProcessingJob retryJob(UUID jobId) {
        var job = jobRepository.findById(jobId)
            .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));
        
        if (!job.isRetriable()) {
            throw new IllegalStateException("Job is not retryable");
        }
        
        var updatedJob = ProcessingJob.builder()
            .id(job.getId())
            .organizationId(job.getOrganizationId())
            .mediaAssetId(job.getMediaAssetId())
            .processingType(job.getProcessingType())
            .processorVersion(job.getProcessorVersion())
            .status(ProcessingStatus.QUEUED)
            .attemptCount(job.getAttemptCount() + 1)
            .maxAttempts(job.getMaxAttempts())
            .startedAt(null)
            .completedAt(null)
            .nextRetryAt(null)
            .errorCode(null)
            .errorMessage(null)
            .createdAt(job.getCreatedAt())
            .version(job.getVersion() + 1)
            .build();
        
        var savedJob = jobRepository.save(updatedJob);
        logEvent(savedJob, ProcessingEvent.ProcessingEventType.JOB_RETRY, null, ProcessingStatus.QUEUED);
        
        return savedJob;
    }
    
    @Transactional
    public ProcessingJob cancelJob(UUID jobId) {
        var job = jobRepository.findById(jobId)
            .orElseThrow(() -> new IllegalArgumentException("Job not found: " + jobId));
        
        if (job.getStatus() != ProcessingStatus.QUEUED && 
            job.getStatus() != ProcessingStatus.RUNNING) {
            throw new IllegalStateException("Job cannot be cancelled from status: " + job.getStatus());
        }
        
        var updatedJob = ProcessingJob.builder()
            .id(job.getId())
            .organizationId(job.getOrganizationId())
            .mediaAssetId(job.getMediaAssetId())
            .processingType(job.getProcessingType())
            .processorVersion(job.getProcessorVersion())
            .status(ProcessingStatus.CANCELLED)
            .attemptCount(job.getAttemptCount())
            .maxAttempts(job.getMaxAttempts())
            .startedAt(job.getStartedAt())
            .completedAt(Instant.now())
            .createdAt(job.getCreatedAt())
            .version(job.getVersion() + 1)
            .build();
        
        var savedJob = jobRepository.save(updatedJob);
        logEvent(savedJob, ProcessingEvent.ProcessingEventType.JOB_CANCELLED, null, ProcessingStatus.CANCELLED);
        
        return savedJob;
    }
    
    private void logEvent(ProcessingJob job, ProcessingEvent.ProcessingEventType eventType, 
                         ProcessingStatus previousStatus, ProcessingStatus newStatus) {
        var event = ProcessingEvent.builder()
            .jobId(job.getId())
            .eventType(eventType)
            .previousStatus(previousStatus)
            .newStatus(newStatus)
            .createdAt(Instant.now())
            .build();
        
        eventRepository.save(event);
    }
}
