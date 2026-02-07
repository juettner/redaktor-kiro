# Logging Configuration

## Overview

This document describes the logging configuration implemented for the PDF Redaction Tool backend application. The logging system uses SLF4J with Logback and provides structured JSON logging, correlation IDs for request tracing, and log sanitization to prevent exposure of sensitive data.

## Components

### 1. Logback Configuration (`logback-spring.xml`)

The Logback configuration provides:

- **Structured JSON Logging**: Uses Logstash Logback encoder 7.4 for production-ready JSON format logs
- **Profile-Specific Configuration**: Different logging configurations for dev, test, and production environments
- **Multiple Appenders**: Console and file appenders with async support for better performance
- **Rolling File Policy**: Automatic log rotation based on size and time

#### Profiles

- **dev/local**: Human-readable console output with DEBUG level for application code
- **test**: Minimal logging (WARN level) to reduce noise during tests
- **prod/production**: JSON structured logging with async appenders for performance

#### Log Levels

- Application code (`com.pdfredaction`): INFO (DEBUG in dev)
- Spring Framework: WARN (DEBUG in dev)
- Hibernate SQL: DEBUG in dev only
- AWS SDK: WARN

### 2. Correlation ID Filter (`CorrelationIdFilter.java`)

A servlet filter that adds correlation IDs to all HTTP requests for distributed tracing.

**Features:**
- Generates unique correlation ID (UUID) for each request if not provided
- Accepts correlation ID from `X-Correlation-ID` header
- Adds correlation ID to MDC (Mapped Diagnostic Context) for automatic inclusion in logs
- Adds correlation ID to response header for client-side tracking
- Captures request URI and HTTP method in MDC
- Automatically clears MDC after request processing to prevent memory leaks

**MDC Keys:**
- `correlationId`: Unique identifier for the request
- `requestUri`: The request URI path
- `httpMethod`: HTTP method (GET, POST, etc.)

### 3. Log Sanitizer Utility (`LogSanitizer.java`)

A utility class for sanitizing sensitive data from log messages.

**Sanitization Patterns:**
- Passwords (password, passwd, pwd)
- API keys (api_key, apikey, access_key, secret_key)
- Tokens (token, bearer, authorization)
- Credit card numbers
- Social Security Numbers (SSN)
- Email addresses (optional)

**Methods:**
- `sanitize(String message)`: Sanitizes all sensitive patterns
- `sanitize(String message, boolean maskEmails)`: Optionally masks email addresses
- `mask(String value, int visibleChars)`: Masks a value showing only first/last characters
- `sanitizeFileContent(byte[] content)`: Safely represents file content without exposing data
- `sanitizeException(Throwable throwable)`: Sanitizes exception messages

### 4. Global Exception Handler Updates

The `GlobalExceptionHandler` has been updated to:
- Use correlation IDs from MDC instead of generating new ones
- Ensure consistent correlation IDs across error responses and logs
- Maintain structured error logging with full context

## Usage

### Logging in Application Code

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MyService {
    private static final Logger logger = LoggerFactory.getLogger(MyService.class);
    
    public void myMethod() {
        // Correlation ID is automatically included from MDC
        logger.info("Processing request");
        logger.debug("Detailed information");
        logger.error("Error occurred", exception);
    }
}
```

### Sanitizing Sensitive Data

```java
import com.pdfredaction.util.LogSanitizer;

// Sanitize log messages
String sanitized = LogSanitizer.sanitize("password=secret123");
logger.info(sanitized); // Logs: "password=[REDACTED]"

// Sanitize file content
byte[] content = file.getBytes();
logger.info("Uploaded file: {}", LogSanitizer.sanitizeFileContent(content));
// Logs: "Uploaded file: [Binary content: 1024 bytes]"

// Mask identifiers
String masked = LogSanitizer.mask("1234567890", 2);
logger.info("ID: {}", masked); // Logs: "ID: 12****90"
```

### Correlation ID Tracking

The correlation ID is automatically:
1. Generated or extracted from request header by `CorrelationIdFilter`
2. Added to MDC for automatic inclusion in all logs
3. Included in error responses
4. Added to response headers for client tracking

**Example Log Output (JSON):**
```json
{
  "@timestamp": "2024-02-06T22:00:00.000Z",
  "level": "INFO",
  "logger_name": "com.pdfredaction.service.UploadService",
  "message": "PDF uploaded successfully",
  "application": "pdf-redaction-tool",
  "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "requestUri": "/api/pdfs/upload",
  "httpMethod": "POST"
}
```

## Configuration

### Environment Variables

- `LOG_FILE`: Path to log file (default: `/tmp/spring.log`)
- `LOG_PATH`: Directory for log files
- `LOG_TEMP`: Temporary directory for logs
- `SPRING_PROFILES_ACTIVE`: Active Spring profile (dev, test, prod)

### Log File Rotation

- **Max File Size**: 10MB
- **Max History**: 30 days
- **Total Size Cap**: 1GB
- **File Pattern**: `spring.log.yyyy-MM-dd.i.gz`

## Testing

### Unit Tests

- **LogSanitizerSpec**: 31 tests covering all sanitization patterns
- **CorrelationIdFilterSpec**: 19 tests covering correlation ID generation, MDC management, and cleanup

### Running Tests

```bash
mvn test -Dtest=LogSanitizerSpec,CorrelationIdFilterSpec
```

## Security Considerations

1. **No Sensitive Data in Logs**: Use `LogSanitizer` for any user input or sensitive data
2. **Correlation IDs**: UUIDs are used to prevent information leakage
3. **Stack Traces**: Shortened and sanitized in production
4. **File Content**: Never log actual file contents, only metadata
5. **Exception Messages**: Sanitized before logging

## Performance

- **Async Appenders**: Used in production to prevent logging from blocking application threads
- **Queue Size**: 512 messages
- **Discarding Threshold**: 0 (no messages discarded)
- **Caller Data**: Disabled in production for performance

## Compliance

This logging configuration supports:
- **Requirement 10.4**: Error logging with sufficient detail for debugging
- **Structured Logging**: JSON format for easy parsing and analysis
- **Correlation IDs**: Request tracing across distributed systems
- **Log Sanitization**: Prevention of sensitive data exposure

## Future Enhancements

Potential improvements:
1. Integration with centralized logging systems (ELK, Splunk, CloudWatch)
2. Log aggregation and analysis dashboards
3. Alerting based on log patterns
4. Performance metrics logging
5. Audit trail logging for compliance
