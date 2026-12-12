package com.echoarchive.governance.security;

import com.echoarchive.governance.config.HardeningProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Hardens archive & media upload boundaries against path traversal,
 * disallowed file extensions/MIME types, malware scanning integration seams, and ZIP bombs.
 */
@Component
public class UploadSecurityValidator {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
        "application/pdf", "image/jpeg", "image/png", "image/tiff", "image/webp",
        "audio/mpeg", "audio/wav", "audio/flac", "audio/ogg",
        "video/mp4", "video/webm", "text/plain", "application/zip"
    );

    private final HardeningProperties properties;
    private final MalwareScannerPort malwareScanner;

    public UploadSecurityValidator(HardeningProperties properties, MalwareScannerPort malwareScanner) {
        this.properties = properties;
        this.malwareScanner = malwareScanner;
    }

    public String sanitizeFilename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Filename is required");
        }
        String trimmed = originalFilename.trim();
        if (trimmed.indexOf('\0') >= 0 || trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\") || trimmed.contains(":")) {
            throw new SecurityException("Disallowed path traversal or control character in filename");
        }
        return trimmed;
    }

    public void validateUploadMetadata(String originalFilename, String contentType, long sizeBytes) {
        sanitizeFilename(originalFilename);
        if (sizeBytes <= 0) {
            throw new IllegalArgumentException("Uploaded file size must be positive");
        }
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT).trim())) {
            throw new IllegalArgumentException("Disallowed upload MIME content type: " + contentType);
        }
        malwareScanner.inspectMetadata(originalFilename, contentType, sizeBytes);
    }

    public void validateZipArchiveSafety(InputStream zipBytesStream) throws IOException {
        long maxUncompressed = properties.getRequestValidation().getMaxZipUncompressedBytes();
        int maxEntries = properties.getRequestValidation().getMaxZipEntries();
        int maxRatio = properties.getRequestValidation().getMaxZipCompressionRatio();

        long totalUncompressed = 0L;
        int entryCount = 0;
        byte[] buffer = new byte[8192];

        try (ZipInputStream zis = new ZipInputStream(zipBytesStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entryCount++;
                if (entryCount > maxEntries) {
                    throw new SecurityException("ZIP archive exceeded maximum allowed entry count: " + maxEntries);
                }
                String name = entry.getName();
                if (name == null || name.contains("..") || name.startsWith("/") || name.startsWith("\\")) {
                    throw new SecurityException("Zip-Slip path traversal entry detected: " + name);
                }
                long entryBytes = 0L;
                int read;
                while ((read = zis.read(buffer)) != -1) {
                    entryBytes += read;
                    totalUncompressed += read;
                    if (totalUncompressed > maxUncompressed) {
                        throw new SecurityException("ZIP archive exceeded maximum uncompressed byte threshold (" + maxUncompressed + ")");
                    }
                }
                long compressed = entry.getCompressedSize();
                if (compressed > 0 && (entryBytes / compressed) > maxRatio) {
                    throw new SecurityException("Suspected ZIP bomb compression ratio exceeded: " + maxRatio + ":1");
                }
                zis.closeEntry();
            }
        }
    }

    public interface MalwareScannerPort {
        void inspectMetadata(String filename, String contentType, long sizeBytes);
    }
}
