package com.echoarchive.analytics.infrastructure.export;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.ReportFormat;
import com.echoarchive.analytics.domain.model.AnalyticsModels.GeneratedReport;
import com.echoarchive.analytics.domain.model.AnalyticsModels.ReportJob;
import com.echoarchive.analytics.domain.model.AnalyticsModels.ReportPayloadRow;
import com.echoarchive.analytics.domain.port.AnalyticsReportGenerator;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * CSV report generator with strict RFC 4180 quoting and spreadsheet formula-injection protection.
 */
@Component
public class CsvAnalyticsReportGenerator implements AnalyticsReportGenerator {

    @Override
    public ReportFormat supportedFormat() {
        return ReportFormat.CSV;
    }

    @Override
    public GeneratedReport generate(ReportJob job, List<ReportPayloadRow> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("section,metric_key,label,value,note\r\n");
        for (ReportPayloadRow r : rows) {
            sb.append(escapeCsv(r.section())).append(',')
              .append(escapeCsv(r.metricKey())).append(',')
              .append(escapeCsv(r.label())).append(',')
              .append(escapeCsv(r.value())).append(',')
              .append(escapeCsv(r.note())).append("\r\n");
        }
        String filename = "echoarchive-" + job.template().name().toLowerCase() + "-" + job.id() + ".csv";
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        return new GeneratedReport(filename, "text/csv; charset=utf-8", bytes, rows.size());
    }

    public String sanitizeFormulaCell(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw;
        if (!trimmed.isEmpty()) {
            char first = trimmed.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                return "'" + trimmed;
            }
        }
        return trimmed;
    }

    private String escapeCsv(String raw) {
        String safe = sanitizeFormulaCell(raw);
        String escaped = safe.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
