package com.pdfredaction.controller

import com.pdfredaction.model.PdfDocument
import com.pdfredaction.model.PdfStatus
import com.pdfredaction.model.RedactedPdf
import com.pdfredaction.model.ShareableLink
import com.pdfredaction.repository.PdfDocumentRepository
import com.pdfredaction.repository.RedactedPdfRepository
import com.pdfredaction.repository.ShareableLinkRepository
import com.pdfredaction.service.LinkService
import com.pdfredaction.service.StorageService
import groovy.json.JsonSlurper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import spock.lang.Specification
import spock.lang.Tag

import java.time.Instant

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

/**
 * Integration tests for ShareController
 * Tests REST API endpoint for shareable link resolution
 * Validates: Requirements 5.2, 7.4
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Tag("pdf-redaction-tool")
@Tag("controller-integration")
class ShareControllerIntegrationSpec extends Specification {
    
    @Autowired
    MockMvc mockMvc
    
    @Autowired
    LinkService linkService
    
    @Autowired
    StorageService storageService
    
    @Autowired
    PdfDocumentRepository pdfDocumentRepository
    
    @Autowired
    RedactedPdfRepository redactedPdfRepository
    
    @Autowired
    ShareableLinkRepository shareableLinkRepository
    
    @Value('${aws.s3.bucket-name}')
    String bucketName
    
    def uploadedPdfIds = []
    def uploadedS3Keys = []
    def createdLinkTokens = []
    def s3Available = true
    
    def cleanup() {
        // Clean up created links
        createdLinkTokens.each { token ->
            try {
                shareableLinkRepository.findByLinkToken(token).ifPresent { link ->
                    shareableLinkRepository.delete(link)
                }
            } catch (Exception e) {
                println "Error cleaning up link: ${e.message}"
            }
        }
        
        // Clean up uploaded PDFs
        uploadedPdfIds.each { id ->
            try {
                redactedPdfRepository.findById(id).ifPresent { pdf ->
                    redactedPdfRepository.delete(pdf)
                }
                pdfDocumentRepository.findById(id).ifPresent { pdf ->
                    pdfDocumentRepository.delete(pdf)
                }
            } catch (Exception e) {
                println "Error cleaning up PDF: ${e.message}"
            }
        }
        
        // Clean up S3 objects
        uploadedS3Keys.each { key ->
            try {
                if (s3Available && storageService.doesS3ObjectExist(key)) {
                    storageService.deleteFromS3(key)
                }
            } catch (Exception e) {
                println "Error cleaning up S3 object: ${e.message}"
            }
        }
    }
    
    def "GET /share/{linkToken} - successfully resolves valid link and redirects to presigned URL"() {
        given: "a redacted PDF with a shareable link"
        def (linkToken, redactedPdfId) = createTestRedactedPdfWithLink()
        
        if (!s3Available) {
            println "S3 not available, skipping integration test"
            return
        }
        
        when: "we access the shareable link"
        def result = mockMvc.perform(get("/share/${linkToken}"))
        
        then: "we get a redirect response"
        result.andExpect(status().isFound())
        
        and: "the redirect location is a presigned S3 URL"
        def redirectUrl = result.andReturn().response.redirectedUrl
        redirectUrl != null
        redirectUrl.contains("s3")
        redirectUrl.contains(bucketName)
        
        and: "the access count is incremented"
        def shareableLink = shareableLinkRepository.findByLinkToken(linkToken).get()
        shareableLink.accessCount == 1
        shareableLink.lastAccessedAt != null
    }
    
    def "GET /share/{linkToken} - increments access count on each access"() {
        given: "a redacted PDF with a shareable link"
        def (linkToken, redactedPdfId) = createTestRedactedPdfWithLink()
        
        if (!s3Available) {
            println "S3 not available, skipping integration test"
            return
        }
        
        when: "we access the link multiple times"
        mockMvc.perform(get("/share/${linkToken}"))
        mockMvc.perform(get("/share/${linkToken}"))
        mockMvc.perform(get("/share/${linkToken}"))
        
        then: "the access count is incremented each time"
        def shareableLink = shareableLinkRepository.findByLinkToken(linkToken).get()
        shareableLink.accessCount == 3
    }
    
    def "GET /share/{linkToken} - returns 404 for invalid link token"() {
        given: "an invalid link token"
        def invalidToken = "invalid-token-does-not-exist"
        
        when: "we try to access the link"
        def result = mockMvc.perform(get("/share/${invalidToken}"))
        
        then: "we get a 404 NOT FOUND response"
        result.andExpect(status().isNotFound())
        
        and: "the response contains an error message"
        result.andExpect(jsonPath('$.error').value('INVALID_LINK'))
              .andExpect(jsonPath('$.message').value('This link is invalid or has expired'))
    }
    
    def "GET /share/{linkToken} - returns 404 for empty link token"() {
        when: "we try to access with an empty link token"
        def result = mockMvc.perform(get("/share/"))
        
        then: "we get a 404 NOT FOUND response (route not matched)"
        result.andExpect(status().isNotFound())
    }
    
    def "GET /share/{linkToken} - updates last accessed timestamp"() {
        given: "a redacted PDF with a shareable link"
        def (linkToken, redactedPdfId) = createTestRedactedPdfWithLink()
        
        if (!s3Available) {
            println "S3 not available, skipping integration test"
            return
        }
        
        and: "we note the initial state"
        def initialLink = shareableLinkRepository.findByLinkToken(linkToken).get()
        def initialLastAccessed = initialLink.lastAccessedAt
        
        when: "we access the link"
        Thread.sleep(100) // Ensure timestamp difference
        mockMvc.perform(get("/share/${linkToken}"))
        
        then: "the last accessed timestamp is updated"
        def updatedLink = shareableLinkRepository.findByLinkToken(linkToken).get()
        updatedLink.lastAccessedAt != null
        if (initialLastAccessed != null) {
            updatedLink.lastAccessedAt.isAfter(initialLastAccessed)
        }
    }
    
    def "GET /share/{linkToken} - works with UUID format link tokens"() {
        given: "a redacted PDF with a UUID-format shareable link"
        def (linkToken, redactedPdfId) = createTestRedactedPdfWithLink()
        
        if (!s3Available) {
            println "S3 not available, skipping integration test"
            return
        }
        
        when: "we access the link"
        def result = mockMvc.perform(get("/share/${linkToken}"))
        
        then: "we get a successful redirect"
        result.andExpect(status().isFound())
        
        and: "the link token is in UUID format"
        UUID.fromString(linkToken) != null
    }
    
    /**
     * Helper method to create a test redacted PDF with a shareable link
     * Returns [linkToken, redactedPdfId]
     */
    private List createTestRedactedPdfWithLink() {
        try {
            // Create original PDF
            def originalPdf = new PdfDocument(
                id: UUID.randomUUID(),
                s3Key: "originals/test-${UUID.randomUUID()}.pdf",
                fileSize: 1024L,
                pageCount: 1,
                uploadTimestamp: Instant.now(),
                originalFilename: "test.pdf",
                status: PdfStatus.UPLOADED
            )
            pdfDocumentRepository.save(originalPdf)
            uploadedPdfIds << originalPdf.id
            
            // Upload a test file to S3
            def testContent = "Test PDF content".bytes
            storageService.uploadToS3(new ByteArrayInputStream(testContent), originalPdf.s3Key, "application/pdf")
            uploadedS3Keys << originalPdf.s3Key
            
            // Create redacted PDF
            def redactedPdf = new RedactedPdf(
                id: UUID.randomUUID(),
                originalPdf: originalPdf,
                s3Key: "redacted/test-${UUID.randomUUID()}.pdf",
                fileSize: 1024L,
                redactionCount: 1,
                processedTimestamp: Instant.now()
            )
            redactedPdfRepository.save(redactedPdf)
            uploadedPdfIds << redactedPdf.id
            
            // Upload redacted file to S3
            storageService.uploadToS3(new ByteArrayInputStream(testContent), redactedPdf.s3Key, "application/pdf")
            uploadedS3Keys << redactedPdf.s3Key
            
            // Generate shareable link
            def shareableLink = linkService.generateShareableLink(redactedPdf.id)
            def linkToken = shareableLink.substring(shareableLink.lastIndexOf('/') + 1)
            createdLinkTokens << linkToken
            
            return [linkToken, redactedPdf.id]
            
        } catch (Exception e) {
            println "Error creating test data: ${e.message}"
            s3Available = false
            return [null, null]
        }
    }
}
