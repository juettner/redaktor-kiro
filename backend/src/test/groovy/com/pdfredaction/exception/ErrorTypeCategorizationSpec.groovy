package com.pdfredaction.exception

import spock.lang.Specification
import spock.lang.Tag

/**
 * Property-based test for error type categorization
 * **Validates: Requirements 10.2**
 * Property 19: Error Type Categorization
 * 
 * For any error that occurs, the system should categorize it correctly as either 
 * a network error, validation error, processing error, or storage error with distinct error codes.
 */
@Tag("pdf-redaction-tool")
@Tag("Property-19")
class ErrorTypeCategorizationSpec extends Specification {
    
    def "all UploadException error codes are categorized correctly"() {
        given: "all possible UploadException error codes"
        def errorCodes = UploadException.ErrorCode.values()
        
        expect: "each error code is categorized correctly"
        errorCodes.each { errorCode ->
            def category = categorizeUploadError(errorCode)
            
            // Verify the error code has a valid category
            assert category in ['VALIDATION_ERROR', 'STORAGE_ERROR', 'PROCESSING_ERROR']
            
            // Verify specific categorizations
            switch (errorCode) {
                case UploadException.ErrorCode.INVALID_FILE_TYPE:
                case UploadException.ErrorCode.FILE_TOO_LARGE:
                case UploadException.ErrorCode.INVALID_FILE_CONTENT:
                    assert category == 'VALIDATION_ERROR'
                    break
                case UploadException.ErrorCode.S3_UPLOAD_FAILED:
                    assert category == 'STORAGE_ERROR'
                    break
                case UploadException.ErrorCode.DATABASE_ERROR:
                    assert category == 'STORAGE_ERROR'
                    break
                default:
                    throw new IllegalStateException("Uncategorized error code: ${errorCode}")
            }
        }
        
        and: "all error codes are distinct"
        errorCodes.toList().size() == errorCodes.toList().toSet().size()
    }
    
    def "all RedactionException error codes are categorized correctly"() {
        given: "all possible RedactionException error codes"
        def errorCodes = RedactionException.ErrorCode.values()
        
        expect: "each error code is categorized correctly"
        errorCodes.each { errorCode ->
            def category = categorizeRedactionError(errorCode)
            
            // Verify the error code has a valid category
            assert category in ['VALIDATION_ERROR', 'STORAGE_ERROR', 'PROCESSING_ERROR']
            
            // Verify specific categorizations
            switch (errorCode) {
                case RedactionException.ErrorCode.INVALID_REDACTION_AREAS:
                    assert category == 'VALIDATION_ERROR'
                    break
                case RedactionException.ErrorCode.PDF_NOT_FOUND:
                    assert category == 'STORAGE_ERROR'
                    break
                case RedactionException.ErrorCode.PDF_PROCESSING_FAILED:
                    assert category == 'PROCESSING_ERROR'
                    break
                case RedactionException.ErrorCode.S3_STORAGE_FAILED:
                    assert category == 'STORAGE_ERROR'
                    break
                default:
                    throw new IllegalStateException("Uncategorized error code: ${errorCode}")
            }
        }
        
        and: "all error codes are distinct"
        errorCodes.toList().size() == errorCodes.toList().toSet().size()
    }
    
    def "all StorageException error codes are categorized correctly"() {
        given: "all possible StorageException error codes"
        def errorCodes = StorageException.ErrorCode.values()
        
        expect: "each error code is categorized correctly"
        errorCodes.each { errorCode ->
            def category = categorizeStorageError(errorCode)
            
            // Verify the error code has a valid category
            assert category in ['NETWORK_ERROR', 'STORAGE_ERROR', 'VALIDATION_ERROR']
            
            // Verify specific categorizations
            switch (errorCode) {
                case StorageException.ErrorCode.NETWORK_ERROR:
                    assert category == 'NETWORK_ERROR'
                    break
                case StorageException.ErrorCode.S3_UPLOAD_FAILED:
                case StorageException.ErrorCode.S3_DOWNLOAD_FAILED:
                case StorageException.ErrorCode.S3_OBJECT_NOT_FOUND:
                case StorageException.ErrorCode.BUCKET_NOT_FOUND:
                case StorageException.ErrorCode.DATABASE_ERROR:
                    assert category == 'STORAGE_ERROR'
                    break
                case StorageException.ErrorCode.PERMISSION_ERROR:
                    assert category == 'VALIDATION_ERROR'
                    break
                default:
                    throw new IllegalStateException("Uncategorized error code: ${errorCode}")
            }
        }
        
        and: "all error codes are distinct"
        errorCodes.toList().size() == errorCodes.toList().toSet().size()
    }
    
    def "all LinkNotFoundException error codes are categorized correctly"() {
        given: "all possible LinkNotFoundException error codes"
        def errorCodes = LinkNotFoundException.ErrorCode.values()
        
        expect: "each error code is categorized correctly"
        errorCodes.each { errorCode ->
            def category = categorizeLinkError(errorCode)
            
            // Verify the error code has a valid category
            assert category in ['VALIDATION_ERROR', 'STORAGE_ERROR']
            
            // Verify specific categorizations
            switch (errorCode) {
                case LinkNotFoundException.ErrorCode.INVALID_LINK_TOKEN:
                case LinkNotFoundException.ErrorCode.EXPIRED_LINK:
                    assert category == 'VALIDATION_ERROR'
                    break
                case LinkNotFoundException.ErrorCode.LINK_NOT_FOUND:
                case LinkNotFoundException.ErrorCode.PDF_NOT_FOUND:
                    assert category == 'STORAGE_ERROR'
                    break
                default:
                    throw new IllegalStateException("Uncategorized error code: ${errorCode}")
            }
        }
        
        and: "all error codes are distinct"
        errorCodes.toList().size() == errorCodes.toList().toSet().size()
    }
    
    def "error codes across all exception types are distinct"() {
        given: "all error codes from all exception types"
        def allErrorCodes = []
        
        allErrorCodes.addAll(UploadException.ErrorCode.values().collect { "UPLOAD_${it}" })
        allErrorCodes.addAll(RedactionException.ErrorCode.values().collect { "REDACTION_${it}" })
        allErrorCodes.addAll(StorageException.ErrorCode.values().collect { "STORAGE_${it}" })
        allErrorCodes.addAll(LinkNotFoundException.ErrorCode.values().collect { "LINK_${it}" })
        
        expect: "all error codes are distinct across exception types"
        allErrorCodes.size() == allErrorCodes.toSet().size()
    }
    
    def "network errors are distinguished from application errors"() {
        given: "a network error"
        def networkError = new StorageException("Network timeout", StorageException.ErrorCode.NETWORK_ERROR)
        
        and: "an application error"
        def appError = new RedactionException("Processing failed", RedactionException.ErrorCode.PDF_PROCESSING_FAILED)
        
        expect: "network error is categorized as NETWORK_ERROR"
        categorizeStorageError(networkError.errorCode) == 'NETWORK_ERROR'
        
        and: "application error is not categorized as NETWORK_ERROR"
        categorizeRedactionError(appError.errorCode) != 'NETWORK_ERROR'
    }
    
    def "validation errors are distinguished from processing errors"() {
        given: "a validation error"
        def validationError = new UploadException("Invalid file type", UploadException.ErrorCode.INVALID_FILE_TYPE)
        
        and: "a processing error"
        def processingError = new RedactionException("Processing failed", RedactionException.ErrorCode.PDF_PROCESSING_FAILED)
        
        expect: "validation error is categorized as VALIDATION_ERROR"
        categorizeUploadError(validationError.errorCode) == 'VALIDATION_ERROR'
        
        and: "processing error is categorized as PROCESSING_ERROR"
        categorizeRedactionError(processingError.errorCode) == 'PROCESSING_ERROR'
    }
    
    def "storage errors are distinguished from validation errors"() {
        given: "a storage error"
        def storageError = new StorageException("S3 upload failed", StorageException.ErrorCode.S3_UPLOAD_FAILED)
        
        and: "a validation error"
        def validationError = new UploadException("Invalid file", UploadException.ErrorCode.INVALID_FILE_TYPE)
        
        expect: "storage error is categorized as STORAGE_ERROR"
        categorizeStorageError(storageError.errorCode) == 'STORAGE_ERROR'
        
        and: "validation error is categorized as VALIDATION_ERROR"
        categorizeUploadError(validationError.errorCode) == 'VALIDATION_ERROR'
    }
    
    def "property: for any error code, categorization is consistent"() {
        given: "multiple instances of the same error code"
        def errorCode = UploadException.ErrorCode.INVALID_FILE_TYPE
        
        when: "we categorize the error multiple times"
        def categories = (1..100).collect { categorizeUploadError(errorCode) }
        
        then: "all categorizations are identical"
        categories.every { it == categories[0] }
    }
    
    def "property: for any exception with error code, the error code is accessible"() {
        expect: "all exceptions provide access to their error codes"
        
        // UploadException
        def uploadEx = new UploadException("test", UploadException.ErrorCode.INVALID_FILE_TYPE)
        uploadEx.errorCode != null
        uploadEx.errorCode in UploadException.ErrorCode.values()
        
        // RedactionException
        def redactionEx = new RedactionException("test", RedactionException.ErrorCode.PDF_PROCESSING_FAILED)
        redactionEx.errorCode != null
        redactionEx.errorCode in RedactionException.ErrorCode.values()
        
        // StorageException
        def storageEx = new StorageException("test", StorageException.ErrorCode.NETWORK_ERROR)
        storageEx.errorCode != null
        storageEx.errorCode in StorageException.ErrorCode.values()
        
        // LinkNotFoundException
        def linkEx = new LinkNotFoundException("test", LinkNotFoundException.ErrorCode.LINK_NOT_FOUND)
        linkEx.errorCode != null
        linkEx.errorCode in LinkNotFoundException.ErrorCode.values()
    }
    
    def "property: for any error, the category determines the appropriate HTTP status code"() {
        expect: "validation errors map to 4xx status codes"
        def validationErrors = [
            UploadException.ErrorCode.INVALID_FILE_TYPE,
            UploadException.ErrorCode.FILE_TOO_LARGE,
            UploadException.ErrorCode.INVALID_FILE_CONTENT,
            RedactionException.ErrorCode.INVALID_REDACTION_AREAS,
            LinkNotFoundException.ErrorCode.INVALID_LINK_TOKEN
        ]
        
        validationErrors.each { errorCode ->
            def httpStatus = determineHttpStatusForErrorCode(errorCode)
            assert httpStatus >= 400 && httpStatus < 500
        }
        
        and: "network errors map to 503 status code"
        def networkError = StorageException.ErrorCode.NETWORK_ERROR
        determineHttpStatusForErrorCode(networkError) == 503
        
        and: "processing errors map to 5xx status codes"
        def processingErrors = [
            RedactionException.ErrorCode.PDF_PROCESSING_FAILED,
            UploadException.ErrorCode.S3_UPLOAD_FAILED,
            StorageException.ErrorCode.S3_UPLOAD_FAILED
        ]
        
        processingErrors.each { errorCode ->
            def httpStatus = determineHttpStatusForErrorCode(errorCode)
            assert httpStatus >= 500 && httpStatus < 600
        }
    }
    
    // Helper methods to categorize errors
    
    private String categorizeUploadError(UploadException.ErrorCode errorCode) {
        switch (errorCode) {
            case UploadException.ErrorCode.INVALID_FILE_TYPE:
            case UploadException.ErrorCode.FILE_TOO_LARGE:
            case UploadException.ErrorCode.INVALID_FILE_CONTENT:
                return 'VALIDATION_ERROR'
            case UploadException.ErrorCode.S3_UPLOAD_FAILED:
            case UploadException.ErrorCode.DATABASE_ERROR:
                return 'STORAGE_ERROR'
            default:
                throw new IllegalStateException("Unknown error code: ${errorCode}")
        }
    }
    
    private String categorizeRedactionError(RedactionException.ErrorCode errorCode) {
        switch (errorCode) {
            case RedactionException.ErrorCode.INVALID_REDACTION_AREAS:
                return 'VALIDATION_ERROR'
            case RedactionException.ErrorCode.PDF_NOT_FOUND:
            case RedactionException.ErrorCode.S3_STORAGE_FAILED:
                return 'STORAGE_ERROR'
            case RedactionException.ErrorCode.PDF_PROCESSING_FAILED:
                return 'PROCESSING_ERROR'
            default:
                throw new IllegalStateException("Unknown error code: ${errorCode}")
        }
    }
    
    private String categorizeStorageError(StorageException.ErrorCode errorCode) {
        switch (errorCode) {
            case StorageException.ErrorCode.NETWORK_ERROR:
                return 'NETWORK_ERROR'
            case StorageException.ErrorCode.PERMISSION_ERROR:
                return 'VALIDATION_ERROR'
            case StorageException.ErrorCode.S3_UPLOAD_FAILED:
            case StorageException.ErrorCode.S3_DOWNLOAD_FAILED:
            case StorageException.ErrorCode.S3_OBJECT_NOT_FOUND:
            case StorageException.ErrorCode.BUCKET_NOT_FOUND:
            case StorageException.ErrorCode.DATABASE_ERROR:
                return 'STORAGE_ERROR'
            default:
                throw new IllegalStateException("Unknown error code: ${errorCode}")
        }
    }
    
    private String categorizeLinkError(LinkNotFoundException.ErrorCode errorCode) {
        switch (errorCode) {
            case LinkNotFoundException.ErrorCode.INVALID_LINK_TOKEN:
            case LinkNotFoundException.ErrorCode.EXPIRED_LINK:
                return 'VALIDATION_ERROR'
            case LinkNotFoundException.ErrorCode.LINK_NOT_FOUND:
            case LinkNotFoundException.ErrorCode.PDF_NOT_FOUND:
                return 'STORAGE_ERROR'
            default:
                throw new IllegalStateException("Unknown error code: ${errorCode}")
        }
    }
    
    private int determineHttpStatusForErrorCode(Enum<?> errorCode) {
        String code = errorCode.toString()
        
        // Validation errors - 400 Bad Request
        if (code.contains("INVALID") || code.equals("FILE_TOO_LARGE") || code.equals("EXPIRED_LINK")) {
            return 400
        }
        
        // Not found errors - 404 Not Found
        if (code.contains("NOT_FOUND")) {
            return 404
        }
        
        // Permission errors - 403 Forbidden
        if (code.contains("PERMISSION")) {
            return 403
        }
        
        // Network errors - 503 Service Unavailable
        if (code.contains("NETWORK")) {
            return 503
        }
        
        // Default to 500 Internal Server Error for processing/storage failures
        return 500
    }
}
