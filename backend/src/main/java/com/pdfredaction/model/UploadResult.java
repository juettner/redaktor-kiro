package com.pdfredaction.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Result object returned after successful PDF upload
 * Validates: Requirements 1.1, 6.1, 7.1
 */
public class UploadResult {
    
    private final UUID pdfId;
    private final String s3Key;
    private final long fileSize;
    private final Instant uploadTimestamp;
    
    public UploadResult(UUID pdfId, String s3Key, long fileSize, Instant uploadTimestamp) {
        this.pdfId = pdfId;
        this.s3Key = s3Key;
        this.fileSize = fileSize;
        this.uploadTimestamp = uploadTimestamp;
    }
    
    public UUID getPdfId() {
        return pdfId;
    }
    
    public String getS3Key() {
        return s3Key;
    }
    
    public long getFileSize() {
        return fileSize;
    }
    
    public Instant getUploadTimestamp() {
        return uploadTimestamp;
    }
}
