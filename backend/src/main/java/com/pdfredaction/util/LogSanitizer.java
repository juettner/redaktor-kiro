package com.pdfredaction.util;

import java.util.regex.Pattern;

/**
 * Utility class for sanitizing sensitive data from log messages
 * Validates: Requirement 10.4 - Log sanitization to prevent exposure of sensitive data
 */
public class LogSanitizer {
    
    // Patterns for detecting sensitive data
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "(password|passwd|pwd)[\"']?\\s*[:=]\\s*[\"']?([^\\s\"',}\\)]+)",
            Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern API_KEY_PATTERN = Pattern.compile(
            "(api[_-]?key|apikey|access[_-]?key|secret[_-]?key)[\"']?\\s*[:=]\\s*[\"']?([^\\s\"',}\\)]+)",
            Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "(token|authorization)[\"']?\\s*[:=]\\s*[\"']?([^\\s\"',}\\)]+)",
            Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern BEARER_PATTERN = Pattern.compile(
            "(bearer)\\s+([^\\s\"',}\\)]+)",
            Pattern.CASE_INSENSITIVE
    );
    
    private static final Pattern CREDIT_CARD_PATTERN = Pattern.compile(
            "\\b\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}\\b"
    );
    
    private static final Pattern SSN_PATTERN = Pattern.compile(
            "\\b\\d{3}-\\d{2}-\\d{4}\\b"
    );
    
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}\\b"
    );
    
    private static final String REDACTED = "[REDACTED]";
    
    /**
     * Sanitize a log message by removing or masking sensitive data
     * 
     * @param message The original log message
     * @return Sanitized log message with sensitive data removed
     */
    public static String sanitize(String message) {
        if (message == null || message.isEmpty()) {
            return message;
        }
        
        String sanitized = message;
        
        // Sanitize passwords
        sanitized = PASSWORD_PATTERN.matcher(sanitized).replaceAll("$1=" + REDACTED);
        
        // Sanitize API keys
        sanitized = API_KEY_PATTERN.matcher(sanitized).replaceAll("$1=" + REDACTED);
        
        // Sanitize tokens
        sanitized = TOKEN_PATTERN.matcher(sanitized).replaceAll("$1=" + REDACTED);
        
        // Sanitize bearer tokens (special case with space separator)
        sanitized = BEARER_PATTERN.matcher(sanitized).replaceAll("$1=" + REDACTED);
        
        // Sanitize credit card numbers
        sanitized = CREDIT_CARD_PATTERN.matcher(sanitized).replaceAll(REDACTED);
        
        // Sanitize SSNs
        sanitized = SSN_PATTERN.matcher(sanitized).replaceAll(REDACTED);
        
        return sanitized;
    }
    
    /**
     * Sanitize a log message and optionally mask email addresses
     * 
     * @param message The original log message
     * @param maskEmails Whether to mask email addresses
     * @return Sanitized log message
     */
    public static String sanitize(String message, boolean maskEmails) {
        String sanitized = sanitize(message);
        
        if (maskEmails) {
            sanitized = EMAIL_PATTERN.matcher(sanitized).replaceAll(REDACTED);
        }
        
        return sanitized;
    }
    
    /**
     * Mask a string value, showing only the first and last few characters
     * Useful for logging identifiers that need partial visibility
     * 
     * @param value The value to mask
     * @param visibleChars Number of characters to show at start and end
     * @return Masked string
     */
    public static String mask(String value, int visibleChars) {
        if (value == null || value.length() <= visibleChars * 2) {
            return REDACTED;
        }
        
        String start = value.substring(0, visibleChars);
        String end = value.substring(value.length() - visibleChars);
        int maskedLength = value.length() - (visibleChars * 2);
        
        return start + "*".repeat(Math.min(maskedLength, 8)) + end;
    }
    
    /**
     * Sanitize file content information to prevent logging of PDF contents
     * 
     * @param content The content to sanitize
     * @return A safe representation showing only metadata
     */
    public static String sanitizeFileContent(byte[] content) {
        if (content == null) {
            return "null";
        }
        return String.format("[Binary content: %d bytes]", content.length);
    }
    
    /**
     * Sanitize exception messages that might contain sensitive data
     * 
     * @param throwable The exception to sanitize
     * @return Sanitized exception message
     */
    public static String sanitizeException(Throwable throwable) {
        if (throwable == null) {
            return "null";
        }
        
        String message = throwable.getMessage();
        if (message == null) {
            return throwable.getClass().getSimpleName();
        }
        
        return sanitize(message);
    }
}
