package com.echoarchive.search.domain.repository;

import com.echoarchive.search.domain.model.IndexingJob;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IndexingJobRepository {

    Optional<IndexingJob> findById(UUID id);

    Optional<IndexingJob> findByIdempotencyKey(String idempotencyKey);

    List<IndexingJob> findRecentJobs(int limit);

    List<IndexingJob> findRetryableJobs(Instant now);

    IndexingJob save(IndexingJob job);

    IndexingJob update(IndexingJob job);
}
