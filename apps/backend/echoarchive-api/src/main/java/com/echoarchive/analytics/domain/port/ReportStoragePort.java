package com.echoarchive.analytics.domain.port;

import com.echoarchive.analytics.domain.model.AnalyticsModels.ReportFile;

import java.util.Optional;
import java.util.UUID;

public interface ReportStoragePort {

    ReportFile store(ReportFile file);

    Optional<ReportFile> loadByReportJobId(UUID reportJobId);

    int deleteExpiredReports();
}
