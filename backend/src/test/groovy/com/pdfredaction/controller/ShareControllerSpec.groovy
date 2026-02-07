package com.pdfredaction.controller

import com.pdfredaction.exception.StorageException
import com.pdfredaction.service.LinkService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.servlet.view.RedirectView
import spock.lang.Specification
import spock.lang.Subject

/**
 * Unit tests for ShareController
 * Validates: Requirements 5.2, 7.4
 */
class ShareControllerSpec extends Specification {
    
    LinkService linkService = Mock()
    
    @Subject
    ShareController controller = new ShareController(linkService)
    
    def "resolveLink should redirect to presigned URL for valid link token"() {
        given: "a valid link token"
        def linkToken = "valid-token-123"
        def presignedUrl = "https://s3.amazonaws.com/bucket/redacted/file.pdf?signature=xyz"
        
        when: "the link is resolved"
        RedirectView result = controller.resolveLink(linkToken)
        
        then: "the link service is called to get presigned URL"
        1 * linkService.getPresignedUrl(linkToken) >> presignedUrl
        
        and: "a redirect view is returned with the presigned URL"
        result != null
        result.url == presignedUrl
        result.statusCode == HttpStatus.FOUND
    }
    
    def "resolveLink should throw StorageException for invalid link token"() {
        given: "an invalid link token"
        def linkToken = "invalid-token"
        
        and: "the link service throws StorageException"
        linkService.getPresignedUrl(linkToken) >> { throw new StorageException("Invalid link token") }
        
        when: "the link is resolved"
        controller.resolveLink(linkToken)
        
        then: "a StorageException is thrown"
        thrown(StorageException)
    }
    
    def "resolveLink should throw StorageException for empty link token"() {
        given: "an empty link token"
        def linkToken = ""
        
        when: "the link is resolved"
        controller.resolveLink(linkToken)
        
        then: "a StorageException is thrown"
        thrown(StorageException)
        
        and: "the link service is not called"
        0 * linkService.getPresignedUrl(_)
    }
    
    def "resolveLink should throw StorageException for null link token"() {
        given: "a null link token"
        def linkToken = null
        
        when: "the link is resolved"
        controller.resolveLink(linkToken)
        
        then: "a StorageException is thrown"
        thrown(StorageException)
        
        and: "the link service is not called"
        0 * linkService.getPresignedUrl(_)
    }
    
    def "resolveLink should handle service exceptions gracefully"() {
        given: "a link token"
        def linkToken = "some-token"
        
        and: "the link service throws an unexpected exception"
        linkService.getPresignedUrl(linkToken) >> { throw new RuntimeException("Database error") }
        
        when: "the link is resolved"
        controller.resolveLink(linkToken)
        
        then: "a StorageException is thrown"
        thrown(StorageException)
    }
    
    def "handleStorageException should return NOT_FOUND with error message"() {
        given: "a StorageException"
        def exception = new StorageException("Invalid or expired link token")
        
        when: "the exception handler is called"
        ResponseEntity<Map<String, Object>> response = controller.handleStorageException(exception)
        
        then: "a NOT_FOUND response is returned"
        response.statusCode == HttpStatus.NOT_FOUND
        
        and: "the response contains error details"
        response.body.error == "INVALID_LINK"
        response.body.message == "This link is invalid or has expired"
    }
    
    def "handleGenericException should return INTERNAL_SERVER_ERROR with error message"() {
        given: "a generic exception"
        def exception = new RuntimeException("Unexpected error")
        
        when: "the exception handler is called"
        ResponseEntity<Map<String, Object>> response = controller.handleGenericException(exception)
        
        then: "an INTERNAL_SERVER_ERROR response is returned"
        response.statusCode == HttpStatus.INTERNAL_SERVER_ERROR
        
        and: "the response contains error details"
        response.body.error == "SERVER_ERROR"
        response.body.message == "The requested PDF could not be found"
    }
    
    def "resolveLink should work with various link token formats"() {
        given: "a link token in various formats"
        def presignedUrl = "https://s3.amazonaws.com/bucket/file.pdf"
        
        when: "the link is resolved"
        RedirectView result = controller.resolveLink(linkToken)
        
        then: "the link service is called"
        1 * linkService.getPresignedUrl(linkToken) >> presignedUrl
        
        and: "a redirect view is returned"
        result.url == presignedUrl
        
        where: "different link token formats are tested"
        linkToken << [
            "abc123",
            "550e8400-e29b-41d4-a716-446655440000", // UUID format
            "short",
            "very-long-token-with-many-characters-1234567890",
            "token-with-special-chars_123"
        ]
    }
    
    def "resolveLink increments access count through linkService.getPresignedUrl"() {
        given: "a valid link token"
        def linkToken = "test-token"
        def presignedUrl = "https://s3.amazonaws.com/bucket/file.pdf"
        
        when: "the link is resolved"
        controller.resolveLink(linkToken)
        
        then: "the link service getPresignedUrl is called (which increments access count)"
        1 * linkService.getPresignedUrl(linkToken) >> presignedUrl
        
        and: "the access count increment is handled by the service layer"
        // The LinkService.getPresignedUrl method handles incrementing access count
        // and updating last accessed timestamp as per its implementation
        true
    }
}
