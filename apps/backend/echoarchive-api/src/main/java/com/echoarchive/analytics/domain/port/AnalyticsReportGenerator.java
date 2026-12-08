package com.echoarchive.analytics.domain.port;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.ReportFormat;
import com.echoarchive.analytics.domain.model.AnalyticsModels.GeneratedReport;
import com.echoarchive.analytics.domain.model.AnalyticsModels.ReportJob;
import com.echoarchive.analytics.domain.model.AnalyticsModels.ReportPayloadRow;

import java.util.List;

public interface AnalyticsReportGenerator {

    ReportFormat supportedFormat();

    GeneratedReport generate(ReportJob job, List<ReportPayloadRow> rows);
}
