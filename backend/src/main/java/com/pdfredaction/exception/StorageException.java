package com.pdfredaction.exception;

/**
 * Exception thrown when storage operations fail
 * Validates: Requirements 10.1, 10.2
 */
public class StorageException extends RuntimeException {
    
    private final ErrorCode errorCode;
    
    public enum ErrorCode {
        S3_UPLOAD_FAILED,
        S3_DOWNLOAD_FAILED,
        S3_OBJECT_NOT_FOUND,
        DATABASE_ERROR,
        NETWORK_ERROR,
        PERMISSION_ERROR,
        BUCKET_NOT_FOUND
    }
    
    public StorageException(String message) {
        super(message);
        this.errorCode = ErrorCode.S3_UPLOAD_FAILED;
    }
    
    public StorageException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = determineErrorCode(cause);
    }
    
    public StorageException(String message, ErrorCode errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public StorageException(String message, Throwable cause, ErrorCode errorCode) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public ErrorCode getErrorCode() {
        return errorCode;
    }
    
    /**
     * Determine error code from the underlying exception
     */
    private static ErrorCode determineErrorCode(Throwable cause) {
        if (cause == null) {
            return ErrorCode.S3_UPLOAD_FAILED;
        }
        
        String message = cause.getMessage();
        if (message != null) {
            if (message.contains("NoSuchKey") || message.contains("not found")) {
                return ErrorCode.S3_OBJECT_NOT_FOUND;
            } else if (message.contains("NoSuchBucket")) {
                return ErrorCode.BUCKET_NOT_FOUND;
            } else if (message.contains("Access Denied") || message.contains("Forbidden")) {
                return ErrorCode.PERMISSION_ERROR;
            } else if (message.contains("network") || message.contains("timeout")) {
                return ErrorCode.NETWORK_ERROR;
            } else if (message.contains("database") || message.contains("SQL")) {
                return ErrorCode.DATABASE_ERROR;
            }
        }
        
        return ErrorCode.S3_UPLOAD_FAILED;
    }
}
