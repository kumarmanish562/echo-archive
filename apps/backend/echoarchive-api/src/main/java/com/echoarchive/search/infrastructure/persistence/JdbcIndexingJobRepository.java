package com.echoarchive.search.infrastructure.persistence;

import com.echoarchive.search.domain.model.*;
import com.echoarchive.search.domain.repository.IndexingJobRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcIndexingJobRepository implements IndexingJobRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcIndexingJobRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<IndexingJob> findById(UUID id) {
        return jdbcTemplate.query("SELECT * FROM search_indexing_jobs WHERE id = ?", mapper(), id)
            .stream().findFirst();
    }

    @Override
    public Optional<IndexingJob> findByIdempotencyKey(String idempotencyKey) {
        return jdbcTemplate.query("SELECT * FROM search_indexing_jobs WHERE idempotency_key = ?", mapper(), idempotencyKey)
            .stream().findFirst();
    }

    @Override
    public List<IndexingJob> findRecentJobs(int limit) {
        return jdbcTemplate.query(
            "SELECT * FROM search_indexing_jobs ORDER BY created_at DESC LIMIT ?",
            mapper(),
            Math.max(1, Math.min(limit, 100))
        );
    }

    @Override
    public List<IndexingJob> findRetryableJobs(Instant now) {
        return jdbcTemplate.query(
            "SELECT * FROM search_indexing_jobs WHERE status = 'RETRY_WAIT' AND next_retry_at <= ? ORDER BY next_retry_at ASC",
            mapper(),
            Timestamp.from(now)
        );
    }

    @Override
    @Transactional
    public IndexingJob save(IndexingJob job) {
        UUID id = job.id() != null ? job.id() : UUID.randomUUID();
        jdbcTemplate.update(
            """
            INSERT INTO search_indexing_jobs (
                id, idempotency_key, index_version_id, job_type, source_type, source_id,
                organization_id, status, attempt_count, max_attempts, next_retry_at,
                total_documents, processed_documents, skipped_documents, failed_documents,
                error_message, requested_by, started_at, completed_at, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
            """,
            id,
            job.idempotencyKey(),
            job.indexVersionId(),
            job.jobType().name(),
            job.sourceType() != null ? job.sourceType().name() : null,
            job.sourceId(),
            job.organizationId(),
            job.status().name(),
            job.attemptCount(),
            job.maxAttempts(),
            toTs(job.nextRetryAt()),
            job.totalDocuments(),
            job.processedDocuments(),
            job.skippedDocuments(),
            job.failedDocuments(),
            job.errorMessage(),
            job.requestedBy(),
            toTs(job.startedAt()),
            toTs(job.completedAt())
        );
        return findById(id).orElseThrow();
    }

    @Override
    @Transactional
    public IndexingJob update(IndexingJob job) {
        jdbcTemplate.update(
            """
            UPDATE search_indexing_jobs
            SET index_version_id = ?,
                status = ?,
                attempt_count = ?,
                next_retry_at = ?,
                total_documents = ?,
                processed_documents = ?,
                skipped_documents = ?,
                failed_documents = ?,
                error_message = ?,
                started_at = ?,
                completed_at = ?,
                updated_at = NOW()
            WHERE id = ?
            """,
            job.indexVersionId(),
            job.status().name(),
            job.attemptCount(),
            toTs(job.nextRetryAt()),
            job.totalDocuments(),
            job.processedDocuments(),
            job.skippedDocuments(),
            job.failedDocuments(),
            job.errorMessage(),
            toTs(job.startedAt()),
            toTs(job.completedAt()),
            job.id()
        );
        return findById(job.id()).orElseThrow();
    }

    private RowMapper<IndexingJob> mapper() {
        return (rs, rowNum) -> new IndexingJob(
            UUID.fromString(rs.getString("id")),
            rs.getString("idempotency_key"),
            toUuid(rs.getString("index_version_id")),
            IndexingJobType.valueOf(rs.getString("job_type")),
            rs.getString("source_type") != null ? KnowledgeSourceType.valueOf(rs.getString("source_type")) : null,
            toUuid(rs.getString("source_id")),
            toUuid(rs.getString("organization_id")),
            IndexingJobStatus.valueOf(rs.getString("status")),
            rs.getInt("attempt_count"),
            rs.getInt("max_attempts"),
            toInstant(rs.getTimestamp("next_retry_at")),
            rs.getInt("total_documents"),
            rs.getInt("processed_documents"),
            rs.getInt("skipped_documents"),
            rs.getInt("failed_documents"),
            rs.getString("error_message"),
            toUuid(rs.getString("requested_by")),
            toInstant(rs.getTimestamp("started_at")),
            toInstant(rs.getTimestamp("completed_at")),
            toInstant(rs.getTimestamp("created_at")),
            toInstant(rs.getTimestamp("updated_at"))
        );
    }

    private Timestamp toTs(Instant i) {
        return i != null ? Timestamp.from(i) : null;
    }

    private Instant toInstant(Timestamp ts) {
        return ts != null ? ts.toInstant() : null;
    }

    private UUID toUuid(String raw) {
        return raw != null ? UUID.fromString(raw) : null;
    }
}
