package com.pdfredaction.exception;

/**
 * Exception thrown when upload operations fail
 * Validates: Requirements 10.1, 10.2, 10.3
 */
public class UploadException extends RuntimeException {
    
    private final ErrorCode errorCode;
    
    public enum ErrorCode {
        INVALID_FILE_TYPE,
        FILE_TOO_LARGE,
        S3_UPLOAD_FAILED,
        DATABASE_ERROR,
        INVALID_FILE_CONTENT
    }
    
    public UploadException(String message, ErrorCode errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public UploadException(String message, Throwable cause, ErrorCode errorCode) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
