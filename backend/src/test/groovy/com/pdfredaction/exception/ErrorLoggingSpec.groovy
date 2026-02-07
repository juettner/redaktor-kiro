package com.pdfredaction.exception

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import org.slf4j.LoggerFactory
import org.slf4j.MDC
import spock.lang.Specification
import spock.lang.Tag

import java.sql.SQLException

/**
 * Property-based test for error logging
 * **Validates: Requirements 10.4**
 * Property 20: Error Logging
 * 
 * For any error that occurs, the system should create a log entry containing 
 * timestamp, error type, error message, and relevant context.
 */
@Tag("pdf-redaction-tool")
@Tag("Property-20")
class ErrorLoggingSpec extends Specification {
    
    ListAppender<ILoggingEvent> listAppender
    Logger logger
    
    def setup() {
        // Set up a list appender to capture log events
        logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class)
        listAppender = new ListAppender<>()
        listAppender.start()
        logger.addAppender(listAppender)
    }
    
    def cleanup() {
        // Clean up the appender and MDC
        logger.detachAppender(listAppender)
        MDC.clear()
    }
    
    def "property: for any UploadException, a log entry is created with all required fields"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        def correlationId = UUID.randomUUID().toString()
        MDC.put("correlationId", correlationId)
        
        when: "an UploadException is handled"
        def exception = new UploadException("Test upload error", errorCode)
        handler.handleUploadException(exception)
        
        then: "a log entry is created"
        listAppender.list.size() >= 1
        
        and: "the log entry contains timestamp"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Upload error") }
        logEvent != null
        logEvent.timeStamp > 0
        
        and: "the log entry contains error type (error code)"
        logEvent.formattedMessage.contains("errorCode=${errorCode}")
        
        and: "the log entry contains error message"
        logEvent.formattedMessage.contains("message=Test upload error")
        
        and: "the log entry contains correlation ID"
        logEvent.formattedMessage.contains("correlationId=${correlationId}")
        
        and: "the log entry is at ERROR level"
        logEvent.level == Level.ERROR
        
        and: "the log entry contains the exception for stack trace"
        logEvent.throwableProxy != null
        logEvent.throwableProxy.className == UploadException.class.name
        
        where:
        errorCode << UploadException.ErrorCode.values()
    }
    
    def "property: for any RedactionException, a log entry is created with all required fields"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        def correlationId = UUID.randomUUID().toString()
        MDC.put("correlationId", correlationId)
        
        when: "a RedactionException is handled"
        def exception = new RedactionException("Test redaction error", errorCode)
        handler.handleRedactionException(exception)
        
        then: "a log entry is created"
        listAppender.list.size() >= 1
        
        and: "the log entry contains timestamp"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Redaction error") }
        logEvent != null
        logEvent.timeStamp > 0
        
        and: "the log entry contains error type (error code)"
        logEvent.formattedMessage.contains("errorCode=${errorCode}")
        
        and: "the log entry contains error message"
        logEvent.formattedMessage.contains("message=Test redaction error")
        
        and: "the log entry contains correlation ID"
        logEvent.formattedMessage.contains("correlationId=${correlationId}")
        
        and: "the log entry is at ERROR level"
        logEvent.level == Level.ERROR
        
        and: "the log entry contains the exception for stack trace"
        logEvent.throwableProxy != null
        logEvent.throwableProxy.className == RedactionException.class.name
        
        where:
        errorCode << RedactionException.ErrorCode.values()
    }
    
    def "property: for any StorageException, a log entry is created with all required fields"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        def correlationId = UUID.randomUUID().toString()
        MDC.put("correlationId", correlationId)
        
        when: "a StorageException is handled"
        def exception = new StorageException("Test storage error", errorCode)
        handler.handleStorageException(exception)
        
        then: "a log entry is created"
        listAppender.list.size() >= 1
        
        and: "the log entry contains timestamp"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Storage error") }
        logEvent != null
        logEvent.timeStamp > 0
        
        and: "the log entry contains error type (error code)"
        logEvent.formattedMessage.contains("errorCode=${errorCode}")
        
        and: "the log entry contains error message"
        logEvent.formattedMessage.contains("message=Test storage error")
        
        and: "the log entry contains correlation ID"
        logEvent.formattedMessage.contains("correlationId=${correlationId}")
        
        and: "the log entry is at ERROR level"
        logEvent.level == Level.ERROR
        
        and: "the log entry contains the exception for stack trace"
        logEvent.throwableProxy != null
        logEvent.throwableProxy.className == StorageException.class.name
        
        where:
        errorCode << StorageException.ErrorCode.values()
    }
    
    def "property: for any LinkNotFoundException, a log entry is created with all required fields"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        def correlationId = UUID.randomUUID().toString()
        MDC.put("correlationId", correlationId)
        
        when: "a LinkNotFoundException is handled"
        def exception = new LinkNotFoundException("Test link error", errorCode)
        handler.handleLinkNotFoundException(exception)
        
        then: "a log entry is created"
        listAppender.list.size() >= 1
        
        and: "the log entry contains timestamp"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Link not found error") }
        logEvent != null
        logEvent.timeStamp > 0
        
        and: "the log entry contains error type (error code)"
        logEvent.formattedMessage.contains("errorCode=${errorCode}")
        
        and: "the log entry contains error message"
        logEvent.formattedMessage.contains("message=Test link error")
        
        and: "the log entry contains correlation ID"
        logEvent.formattedMessage.contains("correlationId=${correlationId}")
        
        and: "the log entry is at ERROR level"
        logEvent.level == Level.ERROR
        
        and: "the log entry contains the exception for stack trace"
        logEvent.throwableProxy != null
        logEvent.throwableProxy.className == LinkNotFoundException.class.name
        
        where:
        errorCode << LinkNotFoundException.ErrorCode.values()
    }
    
    def "property: for any generic Exception, a log entry is created with all required fields"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        def correlationId = UUID.randomUUID().toString()
        MDC.put("correlationId", correlationId)
        
        when: "a generic Exception is handled"
        def exception = new RuntimeException(errorMessage)
        handler.handleGenericException(exception)
        
        then: "a log entry is created"
        listAppender.list.size() >= 1
        
        and: "the log entry contains timestamp"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Unexpected error") }
        logEvent != null
        logEvent.timeStamp > 0
        
        and: "the log entry contains error message"
        logEvent.formattedMessage.contains(errorMessage)
        
        and: "the log entry contains correlation ID"
        logEvent.formattedMessage.contains("correlationId=${correlationId}")
        
        and: "the log entry is at ERROR level"
        logEvent.level == Level.ERROR
        
        and: "the log entry contains the exception for stack trace"
        logEvent.throwableProxy != null
        logEvent.throwableProxy.className == RuntimeException.class.name
        
        where:
        errorMessage << [
            "Null pointer exception",
            "Database connection failed",
            "Timeout occurred",
            "Invalid state",
            "Concurrent modification"
        ]
    }
    
    def "property: correlation ID is generated if not present in MDC"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "no correlation ID in MDC"
        MDC.clear()
        
        when: "an exception is handled"
        def exception = new UploadException("Test error", UploadException.ErrorCode.S3_UPLOAD_FAILED)
        handler.handleUploadException(exception)
        
        then: "a log entry is created with a generated correlation ID"
        listAppender.list.size() >= 1
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Upload error") }
        logEvent != null
        
        and: "the log entry contains a valid UUID correlation ID"
        def correlationIdMatch = (logEvent.formattedMessage =~ /correlationId=([a-f0-9-]+)/)
        correlationIdMatch.find()
        def correlationId = correlationIdMatch.group(1)
        UUID.fromString(correlationId) != null
    }
    
    def "property: log entries contain sufficient context for debugging"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        def correlationId = UUID.randomUUID().toString()
        MDC.put("correlationId", correlationId)
        
        when: "an exception with detailed message is handled"
        def detailedMessage = "Failed to upload file: ${fileName} (size: ${fileSize} bytes)"
        def exception = new UploadException(detailedMessage, UploadException.ErrorCode.S3_UPLOAD_FAILED)
        handler.handleUploadException(exception)
        
        then: "the log entry contains the detailed message"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Upload error") }
        logEvent != null
        logEvent.formattedMessage.contains(fileName)
        logEvent.formattedMessage.contains(fileSize.toString())
        
        and: "the log entry contains the full exception for stack trace analysis"
        logEvent.throwableProxy != null
        
        where:
        fileName        | fileSize
        "document.pdf"  | 1024000
        "report.pdf"    | 5242880
        "large.pdf"     | 52428800
    }
    
    def "property: multiple errors are logged independently"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        when: "multiple different exceptions are handled"
        def correlationId1 = UUID.randomUUID().toString()
        MDC.put("correlationId", correlationId1)
        handler.handleUploadException(new UploadException("Error 1", UploadException.ErrorCode.INVALID_FILE_TYPE))
        
        def correlationId2 = UUID.randomUUID().toString()
        MDC.put("correlationId", correlationId2)
        handler.handleRedactionException(new RedactionException("Error 2", RedactionException.ErrorCode.PDF_PROCESSING_FAILED))
        
        def correlationId3 = UUID.randomUUID().toString()
        MDC.put("correlationId", correlationId3)
        handler.handleStorageException(new StorageException("Error 3", StorageException.ErrorCode.NETWORK_ERROR))
        
        then: "all errors are logged independently"
        listAppender.list.size() >= 3
        
        and: "each log entry has its own correlation ID"
        def uploadLog = listAppender.list.find { it.formattedMessage.contains("Upload error") }
        def redactionLog = listAppender.list.find { it.formattedMessage.contains("Redaction error") }
        def storageLog = listAppender.list.find { it.formattedMessage.contains("Storage error") }
        
        uploadLog.formattedMessage.contains(correlationId1)
        redactionLog.formattedMessage.contains(correlationId2)
        storageLog.formattedMessage.contains(correlationId3)
        
        and: "each log entry has its own error message"
        uploadLog.formattedMessage.contains("Error 1")
        redactionLog.formattedMessage.contains("Error 2")
        storageLog.formattedMessage.contains("Error 3")
    }
    
    def "property: log entries are created at ERROR level for all exception types"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        MDC.put("correlationId", UUID.randomUUID().toString())
        
        when: "various exceptions are handled"
        handler.handleUploadException(new UploadException("Test", UploadException.ErrorCode.INVALID_FILE_TYPE))
        handler.handleRedactionException(new RedactionException("Test", RedactionException.ErrorCode.PDF_PROCESSING_FAILED))
        handler.handleStorageException(new StorageException("Test", StorageException.ErrorCode.NETWORK_ERROR))
        handler.handleLinkNotFoundException(new LinkNotFoundException("Test", LinkNotFoundException.ErrorCode.LINK_NOT_FOUND))
        handler.handleGenericException(new RuntimeException("Test"))
        
        then: "all log entries are at ERROR level"
        listAppender.list.every { it.level == Level.ERROR }
    }
    
    def "property: log entries include exception stack trace for debugging"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        MDC.put("correlationId", UUID.randomUUID().toString())
        
        when: "an exception with a cause is handled"
        def cause = new IOException("S3 connection failed")
        def exception = new UploadException("Upload failed", cause, UploadException.ErrorCode.S3_UPLOAD_FAILED)
        handler.handleUploadException(exception)
        
        then: "the log entry includes the exception"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Upload error") }
        logEvent != null
        logEvent.throwableProxy != null
        
        and: "the stack trace includes the cause"
        logEvent.throwableProxy.cause != null
        logEvent.throwableProxy.cause.className == IOException.class.name
    }
    
    def "property: log timestamp is accurate within reasonable bounds"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        MDC.put("correlationId", UUID.randomUUID().toString())
        
        when: "an exception is handled"
        def beforeTime = System.currentTimeMillis()
        handler.handleUploadException(new UploadException("Test", UploadException.ErrorCode.S3_UPLOAD_FAILED))
        def afterTime = System.currentTimeMillis()
        
        then: "the log timestamp is within the time window"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Upload error") }
        logEvent != null
        logEvent.timeStamp >= beforeTime
        logEvent.timeStamp <= afterTime
    }
    
    def "property: for any error with nested causes, all causes are logged"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        MDC.put("correlationId", UUID.randomUUID().toString())
        
        when: "an exception with nested causes is handled"
        def rootCause = new SQLException("Connection timeout")
        def intermediateCause = new IOException("Database error", rootCause)
        def exception = new StorageException("Storage failed", intermediateCause, StorageException.ErrorCode.DATABASE_ERROR)
        handler.handleStorageException(exception)
        
        then: "the log entry includes the exception chain"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Storage error") }
        logEvent != null
        logEvent.throwableProxy != null
        
        and: "the intermediate cause is present"
        logEvent.throwableProxy.cause != null
        logEvent.throwableProxy.cause.className == IOException.class.name
        
        and: "the root cause is present"
        logEvent.throwableProxy.cause.cause != null
        logEvent.throwableProxy.cause.cause.className == SQLException.class.name
    }
    
    def "property: log entries are created synchronously and immediately available"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        MDC.put("correlationId", UUID.randomUUID().toString())
        
        when: "an exception is handled"
        def initialLogCount = listAppender.list.size()
        handler.handleUploadException(new UploadException("Test", UploadException.ErrorCode.S3_UPLOAD_FAILED))
        def finalLogCount = listAppender.list.size()
        
        then: "the log entry is immediately available"
        finalLogCount > initialLogCount
        
        and: "the log entry can be retrieved immediately"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Upload error") }
        logEvent != null
    }
    
    def "property: for any error, logger name identifies the source component"() {
        given: "a GlobalExceptionHandler"
        def handler = new GlobalExceptionHandler()
        
        and: "a correlation ID in MDC"
        MDC.put("correlationId", UUID.randomUUID().toString())
        
        when: "an exception is handled"
        handler.handleUploadException(new UploadException("Test", UploadException.ErrorCode.S3_UPLOAD_FAILED))
        
        then: "the log entry identifies GlobalExceptionHandler as the source"
        def logEvent = listAppender.list.find { it.formattedMessage.contains("Upload error") }
        logEvent != null
        logEvent.loggerName == GlobalExceptionHandler.class.name
    }
}
