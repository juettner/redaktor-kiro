package com.pdfredaction.exception

import spock.lang.Specification
import spock.lang.Tag

/**
 * Property-based test for error message sanitization
 * **Validates: Requirements 10.5**
 * Property 21: Error Message Sanitization
 * 
 * For any user-facing error message, the text should not contain internal system 
 * details such as stack traces, SQL queries, file paths, or environment variables.
 */
@Tag("pdf-redaction-tool")
@Tag("Property-21")
class ErrorMessageSanitizationSpec extends Specification {
    
    GlobalExceptionHandler handler = new GlobalExceptionHandler()
    
    // Patterns that should NEVER appear in user-facing error messages
    static final List<String> FORBIDDEN_PATTERNS = [
        // Stack trace elements
        'at com.', 'at java.', 'at org.', 'at sun.',
        '.java:', 'Exception in thread',
        'Caused by:', 'Suppressed:',
        
        // File paths
        '/var/', '/usr/', '/home/', '/opt/', '/tmp/',
        'C:\\', 'D:\\', '\\Users\\', '\\Program Files\\',
        '/app/', '/config/', '/etc/',
        
        // SQL queries and database details
        'SELECT ', 'INSERT ', 'UPDATE ', 'DELETE ',
        'FROM ', 'WHERE ', 'JOIN ',
        'SQLException', 'JDBC', 'Hibernate',
        'constraint violation', 'foreign key',
        
        // Environment variables and configuration
        'AWS_ACCESS_KEY', 'AWS_SECRET', 'DATABASE_URL',
        'PASSWORD=', 'SECRET=', 'TOKEN=',
        'application.properties', 'application.yml',
        
        // Internal class names and packages
        'com.pdfredaction.', 'org.springframework.',
        'java.lang.', 'java.io.', 'java.sql.',
        
        // Stack trace keywords
        'stack trace', 'stacktrace', 'printStackTrace',
        
        // Internal error details
        'NullPointerException', 'ArrayIndexOutOfBoundsException',
        'ClassNotFoundException', 'NoSuchMethodException',
        
        // Server details
        'Tomcat', 'Jetty', 'port 8080', 'localhost:',
        
        // AWS internal details
        's3.amazonaws.com', 'rds.amazonaws.com',
        'bucket-name', 'arn:aws:',
        
        // Database connection strings
        'jdbc:', 'postgresql://', 'mysql://',
        
        // Internal method names
        'uploadPdf(', 'processRedactions(', 'saveToS3(',
        
        // Debug information
        'DEBUG', 'TRACE', 'thread-', 'Thread[',
        
        // Internal IDs that might leak information
        'UUID:', 'correlationId=' // Note: correlationId in response body is OK, but not in message text
    ]
    
    def "property: UploadException error messages do not contain internal system details"() {
        given: "an UploadException with internal details"
        def exception = new UploadException(internalMessage, errorCode)
        
        when: "the exception is handled"
        def response = handler.handleUploadException(exception)
        
        then: "the user-facing error message does not contain any forbidden patterns"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        FORBIDDEN_PATTERNS.each { pattern ->
            assert !userMessage.contains(pattern), 
                "User-facing error message contains forbidden pattern: '${pattern}'"
        }
        
        and: "the error message is user-friendly and actionable"
        userMessage != null
        userMessage.length() > 0
        userMessage.length() < 500 // Reasonable length for user message
        
        where:
        internalMessage                                                          | errorCode
        "Failed at com.pdfredaction.service.UploadServiceImpl.uploadPdf:123"   | UploadException.ErrorCode.INVALID_FILE_TYPE
        "NullPointerException at /var/app/config/application.properties"       | UploadException.ErrorCode.FILE_TOO_LARGE
        "SQL Error: INSERT INTO pdf_documents failed"                           | UploadException.ErrorCode.DATABASE_ERROR
        "S3 upload failed: bucket-name/originals/uuid.pdf"                     | UploadException.ErrorCode.S3_UPLOAD_FAILED
        "IOException: /tmp/upload/temp-file-12345.pdf not found"               | UploadException.ErrorCode.INVALID_FILE_CONTENT
        "Database connection failed: jdbc:postgresql://localhost:5432/pdfdb"   | UploadException.ErrorCode.DATABASE_ERROR
        "AWS_ACCESS_KEY_ID not found in environment"                            | UploadException.ErrorCode.S3_UPLOAD_FAILED
        "Exception in thread 'main' java.lang.RuntimeException"                | UploadException.ErrorCode.S3_UPLOAD_FAILED
        "Caused by: java.io.FileNotFoundException: /opt/app/uploads"           | UploadException.ErrorCode.INVALID_FILE_CONTENT
        "Stack trace: at org.springframework.web.servlet"                       | UploadException.ErrorCode.DATABASE_ERROR
    }
    
    def "property: RedactionException error messages do not contain internal system details"() {
        given: "a RedactionException with internal details"
        def exception = new RedactionException(internalMessage, errorCode)
        
        when: "the exception is handled"
        def response = handler.handleRedactionException(exception)
        
        then: "the user-facing error message does not contain any forbidden patterns"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        FORBIDDEN_PATTERNS.each { pattern ->
            assert !userMessage.contains(pattern), 
                "User-facing error message contains forbidden pattern: '${pattern}'"
        }
        
        and: "the error message is user-friendly"
        userMessage != null
        userMessage.length() > 0
        userMessage.length() < 500
        
        where:
        internalMessage                                                              | errorCode
        "PDF not found at s3://bucket-name/originals/abc-123.pdf"                  | RedactionException.ErrorCode.PDF_NOT_FOUND
        "PDFBox error at com.pdfredaction.service.RedactionServiceImpl:456"        | RedactionException.ErrorCode.PDF_PROCESSING_FAILED
        "Invalid coordinates: x=-100, y=500 at page 3"                             | RedactionException.ErrorCode.INVALID_REDACTION_AREAS
        "Failed to save to /var/app/temp/redacted-uuid.pdf"                        | RedactionException.ErrorCode.S3_STORAGE_FAILED
        "NullPointerException in processRedactions() method"                        | RedactionException.ErrorCode.PDF_PROCESSING_FAILED
        "Database constraint violation: foreign key pdf_documents.id"              | RedactionException.ErrorCode.PDF_NOT_FOUND
        "ClassNotFoundException: org.apache.pdfbox.pdmodel.PDDocument"             | RedactionException.ErrorCode.PDF_PROCESSING_FAILED
        "Thread[pool-1-thread-3] threw exception"                                   | RedactionException.ErrorCode.PDF_PROCESSING_FAILED
        "SELECT * FROM redacted_pdfs WHERE original_pdf_id = ? failed"             | RedactionException.ErrorCode.PDF_NOT_FOUND
        "arn:aws:s3:::my-bucket/redacted/file.pdf access denied"                   | RedactionException.ErrorCode.S3_STORAGE_FAILED
    }
    
    def "property: StorageException error messages do not contain internal system details"() {
        given: "a StorageException with internal details"
        def exception = new StorageException(internalMessage, errorCode)
        
        when: "the exception is handled"
        def response = handler.handleStorageException(exception)
        
        then: "the user-facing error message does not contain any forbidden patterns"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        FORBIDDEN_PATTERNS.each { pattern ->
            assert !userMessage.contains(pattern), 
                "User-facing error message contains forbidden pattern: '${pattern}'"
        }
        
        and: "the error message is user-friendly"
        userMessage != null
        userMessage.length() > 0
        userMessage.length() < 500
        
        where:
        internalMessage                                                              | errorCode
        "S3 object not found: s3://my-bucket/originals/file.pdf"                    | StorageException.ErrorCode.S3_OBJECT_NOT_FOUND
        "Bucket not found: pdf-redaction-bucket-prod"                               | StorageException.ErrorCode.BUCKET_NOT_FOUND
        "Permission denied: IAM role arn:aws:iam::123456:role/app"                 | StorageException.ErrorCode.PERMISSION_ERROR
        "Network error: Connection timeout to s3.us-east-1.amazonaws.com"          | StorageException.ErrorCode.NETWORK_ERROR
        "Database error: UPDATE pdf_documents SET status = 'UPLOADED' failed"      | StorageException.ErrorCode.DATABASE_ERROR
        "S3 upload failed: PUT /originals/uuid.pdf returned 500"                   | StorageException.ErrorCode.S3_UPLOAD_FAILED
        "S3 download failed at com.amazonaws.services.s3.AmazonS3Client"          | StorageException.ErrorCode.S3_DOWNLOAD_FAILED
        "SQLException: Connection to jdbc:postgresql://db.internal:5432 refused"   | StorageException.ErrorCode.DATABASE_ERROR
        "IOException: /home/app/.aws/credentials not found"                        | StorageException.ErrorCode.PERMISSION_ERROR
        "Hibernate exception: org.hibernate.exception.ConstraintViolationException"| StorageException.ErrorCode.DATABASE_ERROR
    }
    
    def "property: LinkNotFoundException error messages do not contain internal system details"() {
        given: "a LinkNotFoundException with internal details"
        def exception = new LinkNotFoundException(internalMessage, errorCode)
        
        when: "the exception is handled"
        def response = handler.handleLinkNotFoundException(exception)
        
        then: "the user-facing error message does not contain any forbidden patterns"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        FORBIDDEN_PATTERNS.each { pattern ->
            assert !userMessage.contains(pattern), 
                "User-facing error message contains forbidden pattern: '${pattern}'"
        }
        
        and: "the error message is user-friendly"
        userMessage != null
        userMessage.length() > 0
        userMessage.length() < 500
        
        where:
        internalMessage                                                              | errorCode
        "Link not found in database: SELECT * FROM shareable_links WHERE token=?"   | LinkNotFoundException.ErrorCode.LINK_NOT_FOUND
        "Invalid token format at com.pdfredaction.service.LinkServiceImpl:789"     | LinkNotFoundException.ErrorCode.INVALID_LINK_TOKEN
        "Link expired: created_at < NOW() - INTERVAL '30 days'"                    | LinkNotFoundException.ErrorCode.EXPIRED_LINK
        "PDF not found: /var/app/storage/redacted/uuid.pdf"                        | LinkNotFoundException.ErrorCode.PDF_NOT_FOUND
        "NullPointerException in resolveLinkToPdfId() method"                       | LinkNotFoundException.ErrorCode.LINK_NOT_FOUND
        "Database query failed: java.sql.SQLException"                              | LinkNotFoundException.ErrorCode.LINK_NOT_FOUND
        "Token validation failed at org.springframework.security"                   | LinkNotFoundException.ErrorCode.INVALID_LINK_TOKEN
        "S3 key not found: s3://bucket/redacted/abc-123.pdf"                       | LinkNotFoundException.ErrorCode.PDF_NOT_FOUND
    }
    
    def "property: generic Exception error messages do not contain internal system details"() {
        given: "a generic Exception with internal details"
        def exception = new RuntimeException(internalMessage)
        
        when: "the exception is handled"
        def response = handler.handleGenericException(exception)
        
        then: "the user-facing error message does not contain any forbidden patterns"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        FORBIDDEN_PATTERNS.each { pattern ->
            assert !userMessage.contains(pattern), 
                "User-facing error message contains forbidden pattern: '${pattern}'"
        }
        
        and: "the error message is generic and safe"
        userMessage == "An unexpected error occurred. Please try again later."
        
        where:
        internalMessage << [
            "NullPointerException at com.pdfredaction.controller.PdfController.upload:123",
            "Failed to connect to database: jdbc:postgresql://prod-db.internal:5432/pdfdb",
            "AWS credentials not found: AWS_ACCESS_KEY_ID missing from /etc/environment",
            "Stack trace: at java.lang.Thread.run(Thread.java:748)",
            "IOException: Cannot write to /var/log/application.log",
            "SQL Error: DELETE FROM pdf_documents WHERE id = 'abc-123' failed",
            "ClassCastException in org.springframework.beans.factory.BeanFactory",
            "Caused by: java.net.ConnectException: Connection refused to localhost:8080",
            "Configuration error in application.yml: database.password is null",
            "S3 bucket policy violation: arn:aws:s3:::my-bucket/* access denied",
            "Hibernate session error: org.hibernate.SessionException",
            "Thread pool exhausted: pool-1-thread-100 rejected",
            "Memory error: java.lang.OutOfMemoryError: Java heap space",
            "Security exception: java.security.AccessControlException",
            "File system error: /tmp/uploads directory not writable"
        ]
    }
    
    def "property: error messages do not expose sensitive configuration values"() {
        given: "an UploadException with sensitive data"
        def exception = new UploadException(messageWithSensitiveData, UploadException.ErrorCode.S3_UPLOAD_FAILED)
        
        when: "the exception is handled"
        def response = handler.handleUploadException(exception)
        
        then: "the user-facing error message does not contain sensitive data"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        !userMessage.contains("AKIAIOSFODNN7EXAMPLE")
        !userMessage.contains("wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY")
        !userMessage.contains("password123")
        !userMessage.contains("secret-token-xyz")
        !userMessage.contains("api-key-12345")
        
        where:
        messageWithSensitiveData << [
            "S3 upload failed with AWS_ACCESS_KEY_ID=AKIAIOSFODNN7EXAMPLE",
            "Database connection failed: PASSWORD=password123",
            "API authentication failed: SECRET_TOKEN=secret-token-xyz",
            "Configuration error: api.key=api-key-12345 is invalid",
            "AWS credentials: AWS_SECRET_ACCESS_KEY=wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY"
        ]
    }
    
    def "property: error messages do not contain Java exception class names"() {
        given: "an UploadException with Java exception names in message"
        def exception = new UploadException(messageWithExceptionName, UploadException.ErrorCode.S3_UPLOAD_FAILED)
        
        when: "the exception is handled"
        def response = handler.handleUploadException(exception)
        
        then: "the user-facing error message does not contain exception class names"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        !userMessage.contains("NullPointerException")
        !userMessage.contains("IOException")
        !userMessage.contains("SQLException")
        !userMessage.contains("RuntimeException")
        !userMessage.contains("IllegalArgumentException")
        
        where:
        messageWithExceptionName << [
            "Upload failed: NullPointerException occurred",
            "Storage error: IOException while writing file",
            "Database error: SQLException during INSERT",
            "Processing failed: RuntimeException in redaction service",
            "Validation failed: IllegalArgumentException for file type"
        ]
    }
    
    def "property: error messages do not contain file system paths"() {
        given: "an UploadException with file paths"
        def exception = new UploadException(messageWithPath, UploadException.ErrorCode.INVALID_FILE_CONTENT)
        
        when: "the exception is handled"
        def response = handler.handleUploadException(exception)
        
        then: "the user-facing error message does not contain file paths"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        !userMessage.contains("/var/")
        !userMessage.contains("/usr/")
        !userMessage.contains("/home/")
        !userMessage.contains("/tmp/")
        !userMessage.contains("C:\\")
        !userMessage.contains("\\Users\\")
        
        where:
        messageWithPath << [
            "File not found: /var/app/uploads/temp-12345.pdf",
            "Cannot read: /usr/local/config/application.properties",
            "Permission denied: /home/appuser/.aws/credentials",
            "Temp file error: /tmp/pdf-processing/uuid.pdf",
            "Windows path error: C:\\Program Files\\App\\config.yml",
            "User directory: \\Users\\Administrator\\Documents\\file.pdf"
        ]
    }
    
    def "property: error messages do not contain SQL queries or database details"() {
        given: "an UploadException with SQL details"
        def exception = new UploadException(messageWithSql, UploadException.ErrorCode.DATABASE_ERROR)
        
        when: "the exception is handled"
        def response = handler.handleUploadException(exception)
        
        then: "the user-facing error message does not contain SQL details"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        !userMessage.contains("SELECT")
        !userMessage.contains("INSERT")
        !userMessage.contains("UPDATE")
        !userMessage.contains("DELETE")
        !userMessage.contains("FROM pdf_documents")
        !userMessage.contains("WHERE")
        !userMessage.contains("JOIN")
        
        where:
        messageWithSql << [
            "Database error: SELECT * FROM pdf_documents WHERE id = ? failed",
            "Insert failed: INSERT INTO pdf_documents (id, s3_key) VALUES (?, ?)",
            "Update error: UPDATE pdf_documents SET status = 'UPLOADED' WHERE id = ?",
            "Delete failed: DELETE FROM shareable_links WHERE link_token = ?",
            "Query error: SELECT COUNT(*) FROM redacted_pdfs JOIN pdf_documents ON ..."
        ]
    }
    
    def "property: error messages are concise and under reasonable length"() {
        given: "an exception"
        def exception = exceptionInstance
        
        when: "the exception is handled"
        def response = handleException(exception)
        
        then: "the user-facing error message is concise"
        def responseBody = response.body
        def userMessage = responseBody.message as String
        
        userMessage.length() > 10 // Not too short
        userMessage.length() < 200 // Not too long
        
        where:
        exceptionInstance << [
            new UploadException("Internal error", UploadException.ErrorCode.INVALID_FILE_TYPE),
            new UploadException("Internal error", UploadException.ErrorCode.FILE_TOO_LARGE),
            new RedactionException("Internal error", RedactionException.ErrorCode.PDF_NOT_FOUND),
            new StorageException("Internal error", StorageException.ErrorCode.NETWORK_ERROR),
            new LinkNotFoundException("Internal error", LinkNotFoundException.ErrorCode.LINK_NOT_FOUND),
            new RuntimeException("Internal error with lots of details")
        ]
    }
    
    def "property: error response structure does not leak internal details in any field"() {
        given: "an UploadException with internal details"
        def exception = new UploadException(
            "Internal error at /var/app/service.java:123",
            UploadException.ErrorCode.S3_UPLOAD_FAILED
        )
        
        when: "the exception is handled"
        def response = handler.handleUploadException(exception)
        
        then: "no field in the error response contains internal details"
        def responseBody = response.body
        
        // Check all response fields
        def allFieldValues = [
            responseBody.error,
            responseBody.message,
            responseBody.errorCode,
            responseBody.timestamp,
            responseBody.correlationId
        ].join(" ")
        
        // Verify no forbidden patterns in any field (except correlationId which is safe)
        !allFieldValues.contains("/var/app")
        !allFieldValues.contains(".java:")
        !allFieldValues.contains("at com.")
        !allFieldValues.contains("Exception")
    }
    
    // Helper method to handle different exception types
    private def handleException(Exception exception) {
        if (exception instanceof UploadException) {
            return handler.handleUploadException(exception)
        } else if (exception instanceof RedactionException) {
            return handler.handleRedactionException(exception)
        } else if (exception instanceof StorageException) {
            return handler.handleStorageException(exception)
        } else if (exception instanceof LinkNotFoundException) {
            return handler.handleLinkNotFoundException(exception)
        } else {
            return handler.handleGenericException(exception)
        }
    }
}
