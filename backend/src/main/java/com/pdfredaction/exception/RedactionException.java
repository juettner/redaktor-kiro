package com.pdfredaction.exception;

/**
 * Exception thrown during PDF redaction operations
 * Validates: Requirements 10.1, 10.2, 10.3
 */
public class RedactionException extends RuntimeException {
    
    private final ErrorCode errorCode;
    
    public enum ErrorCode {
        PDF_NOT_FOUND,
        INVALID_REDACTION_AREAS,
        PDF_PROCESSING_FAILED,
        S3_STORAGE_FAILED
    }
    
    public RedactionException(String message, ErrorCode errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public RedactionException(String message, ErrorCode errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
