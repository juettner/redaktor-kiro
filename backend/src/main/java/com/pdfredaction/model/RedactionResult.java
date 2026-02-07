package com.pdfredaction.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Result of a redaction processing operation
 * Validates: Requirements 4.1, 4.2
 */
public class RedactionResult {
    
    private UUID redactedPdfId;
    private String s3Key;
    private Instant processedTimestamp;
    
    public RedactionResult() {
    }
    
    public RedactionResult(UUID redactedPdfId, String s3Key, Instant processedTimestamp) {
        this.redactedPdfId = redactedPdfId;
        this.s3Key = s3Key;
        this.processedTimestamp = processedTimestamp;
    }
    
    // Getters and Setters
    public UUID getRedactedPdfId() {
        return redactedPdfId;
    }
    
    public void setRedactedPdfId(UUID redactedPdfId) {
        this.redactedPdfId = redactedPdfId;
    }
    
    public String getS3Key() {
        return s3Key;
    }
    
    public void setS3Key(String s3Key) {
        this.s3Key = s3Key;
    }
    
    public Instant getProcessedTimestamp() {
        return processedTimestamp;
    }
    
    public void setProcessedTimestamp(Instant processedTimestamp) {
        this.processedTimestamp = processedTimestamp;
    }
}
