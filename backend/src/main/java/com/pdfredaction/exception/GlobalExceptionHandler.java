package com.pdfredaction.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Global exception handler for all REST controllers
 * Provides consistent error responses and logging
 * Validates: Requirements 10.1, 10.2, 10.3, 10.4, 10.5
 */
@ControllerAdvice
public class GlobalExceptionHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    
    /**
     * Handle UploadException - file upload related errors
     * Validates: Requirements 10.1, 10.2, 10.3
     */
    @ExceptionHandler(UploadException.class)
    public ResponseEntity<Map<String, Object>> handleUploadException(UploadException ex) {
        String correlationId = getOrCreateCorrelationId();
        
        // Log error with full context (Requirement 10.4)
        logger.error("Upload error [correlationId={}]: errorCode={}, message={}", 
                correlationId, ex.getErrorCode(), ex.getMessage(), ex);
        
        // Determine HTTP status based on error code
        HttpStatus status = determineHttpStatus(ex.getErrorCode());
        
        // Create user-friendly error response (Requirements 10.1, 10.5)
        Map<String, Object> errorResponse = createErrorResponse(
                correlationId,
                "UPLOAD_ERROR",
                getUserFriendlyMessage(ex),
                ex.getErrorCode().toString()
        );
        
        return ResponseEntity.status(status).body(errorResponse);
    }
    
    /**
     * Handle RedactionException - PDF redaction processing errors
     * Validates: Requirements 10.1, 10.2, 10.3
     */
    @ExceptionHandler(RedactionException.class)
    public ResponseEntity<Map<String, Object>> handleRedactionException(RedactionException ex) {
        String correlationId = getOrCreateCorrelationId();
        
        // Log error with full context (Requirement 10.4)
        logger.error("Redaction error [correlationId={}]: errorCode={}, message={}", 
                correlationId, ex.getErrorCode(), ex.getMessage(), ex);
        
        // Determine HTTP status based on error code
        HttpStatus status = determineHttpStatus(ex.getErrorCode());
        
        // Create user-friendly error response (Requirements 10.1, 10.5)
        Map<String, Object> errorResponse = createErrorResponse(
                correlationId,
                "REDACTION_ERROR",
                getUserFriendlyMessage(ex),
                ex.getErrorCode().toString()
        );
        
        return ResponseEntity.status(status).body(errorResponse);
    }
    
    /**
     * Handle LinkNotFoundException - shareable link not found errors
     * Validates: Requirements 10.1, 10.2, 10.3
     */
    @ExceptionHandler(LinkNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleLinkNotFoundException(LinkNotFoundException ex) {
        String correlationId = getOrCreateCorrelationId();
        
        // Log error with full context (Requirement 10.4)
        logger.error("Link not found error [correlationId={}]: errorCode={}, message={}", 
                correlationId, ex.getErrorCode(), ex.getMessage(), ex);
        
        // Create user-friendly error response (Requirements 10.1, 10.5)
        Map<String, Object> errorResponse = createErrorResponse(
                correlationId,
                "LINK_NOT_FOUND",
                getUserFriendlyMessage(ex),
                ex.getErrorCode().toString()
        );
        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }
    
    /**
     * Handle StorageException - S3 and database storage errors
     * Validates: Requirements 10.1, 10.2, 10.3
     */
    @ExceptionHandler(StorageException.class)
    public ResponseEntity<Map<String, Object>> handleStorageException(StorageException ex) {
        String correlationId = getOrCreateCorrelationId();
        
        // Log error with full context (Requirement 10.4)
        logger.error("Storage error [correlationId={}]: errorCode={}, message={}", 
                correlationId, ex.getErrorCode(), ex.getMessage(), ex);
        
        // Determine HTTP status based on error code
        HttpStatus status = determineHttpStatus(ex.getErrorCode());
        
        // Create user-friendly error response (Requirements 10.1, 10.5)
        Map<String, Object> errorResponse = createErrorResponse(
                correlationId,
                "STORAGE_ERROR",
                getUserFriendlyMessage(ex),
                ex.getErrorCode().toString()
        );
        
        return ResponseEntity.status(status).body(errorResponse);
    }
    
    /**
     * Handle MaxUploadSizeExceededException - file size limit exceeded
     * Validates: Requirements 10.1, 10.2
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex) {
        String correlationId = getOrCreateCorrelationId();
        
        // Log error (Requirement 10.4)
        logger.error("File size limit exceeded [correlationId={}]: {}", correlationId, ex.getMessage());
        
        // Create user-friendly error response (Requirements 10.1, 10.5)
        Map<String, Object> errorResponse = createErrorResponse(
                correlationId,
                "FILE_TOO_LARGE",
                "File size exceeds 50MB limit. Please select a smaller file.",
                "FILE_TOO_LARGE"
        );
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
    
    /**
     * Handle generic exceptions - catch-all for unexpected errors
     * Validates: Requirements 10.1, 10.2, 10.4, 10.5
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        String correlationId = getOrCreateCorrelationId();
        
        // Log error with full stack trace (Requirement 10.4)
        logger.error("Unexpected error [correlationId={}]: {}", correlationId, ex.getMessage(), ex);
        
        // Create generic user-friendly error response (Requirements 10.1, 10.5)
        // Never expose internal details like stack traces
        Map<String, Object> errorResponse = createErrorResponse(
                correlationId,
                "SERVER_ERROR",
                "An unexpected error occurred. Please try again later.",
                "INTERNAL_SERVER_ERROR"
        );
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }
    
    /**
     * Get correlation ID from MDC or create a new one
     * Validates: Requirement 10.4
     */
    private String getOrCreateCorrelationId() {
        String correlationId = MDC.get("correlationId");
        if (correlationId == null || correlationId.trim().isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }
        return correlationId;
    }
    
    /**
     * Create standardized error response structure
     * Validates: Requirements 10.1, 10.5
     */
    private Map<String, Object> createErrorResponse(String correlationId, String error, 
                                                     String message, String errorCode) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("timestamp", Instant.now().toString());
        errorResponse.put("correlationId", correlationId);
        errorResponse.put("error", error);
        errorResponse.put("message", message);
        errorResponse.put("errorCode", errorCode);
        return errorResponse;
    }
    
    /**
     * Determine appropriate HTTP status code based on error code
     * Validates: Requirement 10.2
     */
    private HttpStatus determineHttpStatus(Enum<?> errorCode) {
        String code = errorCode.toString();
        
        // Validation errors - 400 Bad Request
        if (code.contains("INVALID") || code.equals("FILE_TOO_LARGE")) {
            return HttpStatus.BAD_REQUEST;
        }
        
        // Not found errors - 404 Not Found
        if (code.contains("NOT_FOUND")) {
            return HttpStatus.NOT_FOUND;
        }
        
        // Permission errors - 403 Forbidden
        if (code.contains("PERMISSION")) {
            return HttpStatus.FORBIDDEN;
        }
        
        // Network errors - 503 Service Unavailable
        if (code.contains("NETWORK")) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        
        // Default to 500 Internal Server Error for processing/storage failures
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }
    
    /**
     * Get user-friendly error message based on exception
     * Validates: Requirements 10.1, 10.3, 10.5
     */
    private String getUserFriendlyMessage(UploadException ex) {
        switch (ex.getErrorCode()) {
            case INVALID_FILE_TYPE:
                return "Please select a PDF file. Other file types are not supported.";
            case FILE_TOO_LARGE:
                return "File size exceeds 50MB limit. Please select a smaller file.";
            case INVALID_FILE_CONTENT:
                return "The selected file appears to be corrupted or is not a valid PDF. Please try another file.";
            case S3_UPLOAD_FAILED:
                return "Upload failed due to a storage error. Please try again.";
            case DATABASE_ERROR:
                return "Upload failed due to a system error. Please try again later.";
            default:
                return "Upload failed. Please try again.";
        }
    }
    
    /**
     * Get user-friendly error message for redaction exceptions
     * Validates: Requirements 10.1, 10.3, 10.5
     */
    private String getUserFriendlyMessage(RedactionException ex) {
        switch (ex.getErrorCode()) {
            case PDF_NOT_FOUND:
                return "The PDF file could not be found. Please upload the file again.";
            case INVALID_REDACTION_AREAS:
                return "Invalid redaction areas detected. Please redraw your redactions and try again.";
            case PDF_PROCESSING_FAILED:
                return "Redaction processing failed. Your original PDF is safe. Please try again.";
            case S3_STORAGE_FAILED:
                return "Failed to save the redacted PDF. Please try again.";
            default:
                return "Redaction failed. Please try again.";
        }
    }
    
    /**
     * Get user-friendly error message for link not found exceptions
     * Validates: Requirements 10.1, 10.3, 10.5
     */
    private String getUserFriendlyMessage(LinkNotFoundException ex) {
        switch (ex.getErrorCode()) {
            case LINK_NOT_FOUND:
            case INVALID_LINK_TOKEN:
                return "This link is invalid or has expired.";
            case EXPIRED_LINK:
                return "This link has expired.";
            case PDF_NOT_FOUND:
                return "The requested PDF could not be found.";
            default:
                return "The requested link could not be found.";
        }
    }
    
    /**
     * Get user-friendly error message for storage exceptions
     * Validates: Requirements 10.1, 10.2, 10.3, 10.5
     */
    private String getUserFriendlyMessage(StorageException ex) {
        switch (ex.getErrorCode()) {
            case S3_OBJECT_NOT_FOUND:
                return "The requested file could not be found.";
            case BUCKET_NOT_FOUND:
                return "Storage service is temporarily unavailable. Please try again later.";
            case PERMISSION_ERROR:
                return "Access to the requested file was denied.";
            case NETWORK_ERROR:
                return "Network error occurred. Please check your connection and try again.";
            case DATABASE_ERROR:
                return "A system error occurred. Please try again later.";
            case S3_UPLOAD_FAILED:
                return "File upload failed. Please try again.";
            case S3_DOWNLOAD_FAILED:
                return "File download failed. Please try again.";
            default:
                return "A storage error occurred. Please try again.";
        }
    }
}
