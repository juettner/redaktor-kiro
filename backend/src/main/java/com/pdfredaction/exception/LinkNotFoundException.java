package com.pdfredaction.exception;

/**
 * Exception thrown when a shareable link cannot be found or is invalid
 * Validates: Requirements 10.1, 10.2, 10.3
 */
public class LinkNotFoundException extends RuntimeException {
    
    private final ErrorCode errorCode;
    
    public enum ErrorCode {
        LINK_NOT_FOUND,
        INVALID_LINK_TOKEN,
        EXPIRED_LINK,
        PDF_NOT_FOUND
    }
    
    public LinkNotFoundException(String message, ErrorCode errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public LinkNotFoundException(String message, ErrorCode errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
