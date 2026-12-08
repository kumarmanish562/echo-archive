package com.echoarchive.analytics.infrastructure.export;

import com.echoarchive.analytics.domain.model.AnalyticsEnums.ReportFormat;
import com.echoarchive.analytics.domain.model.AnalyticsModels.GeneratedReport;
import com.echoarchive.analytics.domain.model.AnalyticsModels.ReportJob;
import com.echoarchive.analytics.domain.model.AnalyticsModels.ReportPayloadRow;
import com.echoarchive.analytics.domain.port.AnalyticsReportGenerator;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Self-contained PDF 1.4 report generator producing sanitized, standard PDF documents
 * without external binary dependencies.
 */
@Component
public class PdfAnalyticsReportGenerator implements AnalyticsReportGenerator {

    @Override
    public ReportFormat supportedFormat() {
        return ReportFormat.PDF;
    }

    @Override
    public GeneratedReport generate(ReportJob job, List<ReportPayloadRow> rows) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n/F1 13 Tf\n48 760 Td\n(")
              .append(sanitizePdfText("EchoArchive Analytics Report: " + job.template().name()))
              .append(") Tj\n0 -20 Td\n/F1 9 Tf\n(")
              .append(sanitizePdfText("Report ID: " + job.id() + " | Scope: " + job.scopeType()))
              .append(") Tj\n0 -18 Td\n");

        int maxLines = Math.min(rows.size(), 42);
        for (int i = 0; i < maxLines; i++) {
            ReportPayloadRow r = rows.get(i);
            String line = String.format("[%s] %s: %s (%s)",
                nullSafe(r.section()), nullSafe(r.label()), nullSafe(r.value()), nullSafe(r.note()));
            if (line.length() > 95) {
                line = line.substring(0, 92) + "...";
            }
            stream.append("0 -14 Td\n(").append(sanitizePdfText(line)).append(") Tj\n");
        }
        stream.append("ET\n");

        byte[] pdfBytes = buildPdf14Bytes(stream.toString());
        String filename = "echoarchive-" + job.template().name().toLowerCase() + "-" + job.id() + ".pdf";
        return new GeneratedReport(filename, "application/pdf", pdfBytes, rows.size());
    }

    public String sanitizePdfText(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            if (ch == '\\' || ch == '(' || ch == ')') {
                out.append('\\').append(ch);
            } else if (ch >= 32 && ch <= 126) {
                out.append(ch);
            } else {
                out.append('?');
            }
        }
        return out.toString();
    }

    private byte[] buildPdf14Bytes(String contentStream) {
        byte[] streamBytes = contentStream.getBytes(StandardCharsets.US_ASCII);
        List<String> objects = List.of(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n",
            "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
            "5 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n" + contentStream + "endstream\nendobj\n"
        );

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writeAscii(out, "%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();
        for (String obj : objects) {
            offsets.add(out.size());
            writeAscii(out, obj);
        }
        int xrefOffset = out.size();
        writeAscii(out, "xref\n0 " + (objects.size() + 1) + "\n");
        writeAscii(out, "0000000000 65535 f \n");
        for (Integer off : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", off));
        }
        writeAscii(out, "trailer\n<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF\n");
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String text) {
        byte[] b = text.getBytes(StandardCharsets.US_ASCII);
        out.write(b, 0, b.length);
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
