package com.echoarchive.analytics.infrastructure.export;

import com.echoarchive.analytics.domain.model.AnalyticsModels.ReportFile;
import com.echoarchive.analytics.domain.port.ReportStoragePort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class DatabaseReportStorageAdapter implements ReportStoragePort {

    private final JdbcTemplate jdbc;

    public DatabaseReportStorageAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public ReportFile store(ReportFile file) {
        jdbc.update(
            """
            INSERT INTO analytics_report_files (
                id, report_job_id, filename, content_type, byte_size, checksum_sha256,
                storage_backend, storage_key, payload_bytes, expires_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (report_job_id) DO UPDATE SET
                filename = EXCLUDED.filename,
                content_type = EXCLUDED.content_type,
                byte_size = EXCLUDED.byte_size,
                checksum_sha256 = EXCLUDED.checksum_sha256,
                payload_bytes = EXCLUDED.payload_bytes,
                expires_at = EXCLUDED.expires_at
            """,
            file.id(), file.reportJobId(), file.filename(), file.contentType(), file.byteSize(),
            file.checksumSha256(), file.storageBackend(), file.storageKey(), file.payloadBytes(),
            Timestamp.from(file.expiresAt())
        );
        return file;
    }

    @Override
    public Optional<ReportFile> loadByReportJobId(UUID reportJobId) {
        List<ReportFile> rows = jdbc.query(
            """
            SELECT id, report_job_id, filename, content_type, byte_size, checksum_sha256,
                   storage_backend, storage_key, payload_bytes, created_at, expires_at
            FROM analytics_report_files
            WHERE report_job_id = ? AND expires_at > NOW()
            """,
            (rs, idx) -> new ReportFile(
                UUID.fromString(rs.getString("id")),
                UUID.fromString(rs.getString("report_job_id")),
                rs.getString("filename"),
                rs.getString("content_type"),
                rs.getLong("byte_size"),
                rs.getString("checksum_sha256"),
                rs.getString("storage_backend"),
                rs.getString("storage_key"),
                rs.getBytes("payload_bytes"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("expires_at").toInstant()
            ),
            reportJobId
        );
        return rows.stream().findFirst();
    }

    @Override
    public int deleteExpiredReports() {
        return jdbc.update("DELETE FROM analytics_report_files WHERE expires_at <= ?", Timestamp.from(Instant.now()));
    }
}
