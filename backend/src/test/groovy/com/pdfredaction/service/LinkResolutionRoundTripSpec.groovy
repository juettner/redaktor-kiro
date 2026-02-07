package com.pdfredaction.service

import com.pdfredaction.model.PdfDocument
import com.pdfredaction.model.PdfStatus
import com.pdfredaction.model.RedactedPdf
import com.pdfredaction.repository.PdfDocumentRepository
import com.pdfredaction.repository.RedactedPdfRepository
import com.pdfredaction.repository.ShareableLinkRepository
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import spock.lang.Specification
import spock.lang.Tag

import java.time.Instant

/**
 * Property 12: Shareable Link Resolution Round Trip
 * For any redacted PDF, generating a shareable link, storing it in the database, 
 * and then resolving the link should return the correct redacted PDF S3 key.
 * 
 * **Validates: Requirements 5.2, 7.3, 7.4**
 */
@SpringBootTest
@ActiveProfiles("test")
@Tag("pdf-redaction-tool")
@Tag("Property-12")
class LinkResolutionRoundTripSpec extends Specification {
    
    @Autowired
    LinkService linkService
    
    @Autowired
    PdfDocumentRepository pdfDocumentRepository
    
    @Autowired
    RedactedPdfRepository redactedPdfRepository
    
    @Autowired
    ShareableLinkRepository shareableLinkRepository
    
    @Value('${aws.s3.bucket-name}')
    String bucketName
    
    def "property: link generation and resolution round trip returns correct redacted PDF ID"() {
        given: "multiple redacted PDFs"
        def iterations = 100
        def testData = []
        
        // Create test data
        iterations.times { i ->
            def originalPdf = createTestPdfDocument(i)
            def redactedPdf = createTestRedactedPdf(originalPdf, i)
            testData << [originalPdf: originalPdf, redactedPdf: redactedPdf]
        }
        
        when: "we generate shareable links and then resolve them"
        def results = testData.collect { data ->
            def link = linkService.generateShareableLink(data.redactedPdf.id)
            def linkToken = extractLinkToken(link)
            def resolvedPdfId = linkService.resolveLinkToPdfId(linkToken)
            
            [
                originalRedactedPdfId: data.redactedPdf.id,
                generatedLink: link,
                linkToken: linkToken,
                resolvedPdfId: resolvedPdfId
            ]
        }
        
        then: "all resolved PDF IDs match the original redacted PDF IDs"
        results.every { result ->
            result.resolvedPdfId == result.originalRedactedPdfId
        }
        
        and: "all link tokens are stored in the database"
        results.every { result ->
            shareableLinkRepository.findByLinkToken(result.linkToken).isPresent()
        }
        
        and: "database records map to correct redacted PDFs"
        results.every { result ->
            def shareableLink = shareableLinkRepository.findByLinkToken(result.linkToken).get()
            shareableLink.redactedPdf.id == result.originalRedactedPdfId
        }
        
        cleanup: "delete test data"
        results.each { result ->
            try {
                shareableLinkRepository.deleteById(result.linkToken)
            } catch (Exception e) {
                println "Failed to cleanup link: ${e.message}"
            }
        }
        testData.each { data ->
            try {
                redactedPdfRepository.deleteById(data.redactedPdf.id)
                pdfDocumentRepository.deleteById(data.originalPdf.id)
            } catch (Exception e) {
                println "Failed to cleanup PDFs: ${e.message}"
            }
        }
    }
    
    def "property: presigned URL generation returns valid S3 URLs"() {
        given: "multiple redacted PDFs with shareable links"
        def iterations = 50
        def testData = []
        
        // Create test data
        iterations.times { i ->
            def originalPdf = createTestPdfDocument(i)
            def redactedPdf = createTestRedactedPdf(originalPdf, i)
            def link = linkService.generateShareableLink(redactedPdf.id)
            def linkToken = extractLinkToken(link)
            
            testData << [
                redactedPdf: redactedPdf,
                linkToken: linkToken,
                expectedS3Key: redactedPdf.s3Key
            ]
        }
        
        when: "we generate presigned URLs for all links"
        def results = testData.collect { data ->
            def presignedUrl = linkService.getPresignedUrl(data.linkToken)
            
            [
                linkToken: data.linkToken,
                presignedUrl: presignedUrl,
                expectedS3Key: data.expectedS3Key
            ]
        }
        
        then: "all presigned URLs are non-null and non-empty"
        results.every { result ->
            result.presignedUrl != null && !result.presignedUrl.isEmpty()
        }
        
        and: "all presigned URLs contain the bucket name"
        results.every { result ->
            result.presignedUrl.contains(bucketName)
        }
        
        and: "all presigned URLs contain the S3 key"
        results.every { result ->
            // URL encode the S3 key for comparison
            def encodedKey = URLEncoder.encode(result.expectedS3Key, "UTF-8").replace("+", "%20")
            result.presignedUrl.contains(encodedKey) || result.presignedUrl.contains(result.expectedS3Key)
        }
        
        and: "all presigned URLs are HTTPS"
        results.every { result ->
            result.presignedUrl.startsWith("https://")
        }
        
        and: "access count is incremented for each link"
        results.every { result ->
            def shareableLink = shareableLinkRepository.findByLinkToken(result.linkToken).get()
            shareableLink.accessCount == 1
            shareableLink.lastAccessedAt != null
        }
        
        cleanup: "delete test data"
        testData.each { data ->
            try {
                shareableLinkRepository.deleteById(data.linkToken)
                redactedPdfRepository.deleteById(data.redactedPdf.id)
                pdfDocumentRepository.deleteById(data.redactedPdf.originalPdf.id)
            } catch (Exception e) {
                println "Failed to cleanup: ${e.message}"
            }
        }
    }
    
    def "property: multiple presigned URL requests increment access count correctly"() {
        given: "a redacted PDF with a shareable link"
        def originalPdf = createTestPdfDocument(0)
        def redactedPdf = createTestRedactedPdf(originalPdf, 0)
        def link = linkService.generateShareableLink(redactedPdf.id)
        def linkToken = extractLinkToken(link)
        def accessCount = 10
        
        when: "we generate presigned URLs multiple times"
        accessCount.times {
            linkService.getPresignedUrl(linkToken)
        }
        
        then: "access count is incremented correctly"
        def shareableLink = shareableLinkRepository.findByLinkToken(linkToken).get()
        shareableLink.accessCount == accessCount
        
        and: "last accessed timestamp is recent"
        def now = Instant.now()
        java.time.Duration.between(shareableLink.lastAccessedAt, now).seconds < 5
        
        cleanup: "delete test data"
        try {
            shareableLinkRepository.deleteById(linkToken)
            redactedPdfRepository.deleteById(redactedPdf.id)
            pdfDocumentRepository.deleteById(originalPdf.id)
        } catch (Exception e) {
            println "Failed to cleanup: ${e.message}"
        }
    }
    
    def "property: resolving non-existent link token throws exception"() {
        given: "a non-existent link token"
        def nonExistentToken = UUID.randomUUID().toString()
        
        when: "we try to resolve the non-existent token"
        linkService.resolveLinkToPdfId(nonExistentToken)
        
        then: "an exception is thrown"
        thrown(Exception)
    }
    
    def "property: generating presigned URL for non-existent link token throws exception"() {
        given: "a non-existent link token"
        def nonExistentToken = UUID.randomUUID().toString()
        
        when: "we try to generate presigned URL for non-existent token"
        linkService.getPresignedUrl(nonExistentToken)
        
        then: "an exception is thrown"
        thrown(Exception)
    }
    
    // Helper method to create test PDF document
    private PdfDocument createTestPdfDocument(int seed) {
        def pdfDocument = new PdfDocument()
        pdfDocument.id = UUID.randomUUID()
        pdfDocument.s3Key = "originals/test-${seed}-${UUID.randomUUID()}.pdf"
        pdfDocument.fileSize = 1024L * (seed + 1)
        pdfDocument.pageCount = seed % 10 + 1
        pdfDocument.uploadTimestamp = Instant.now()
        pdfDocument.originalFilename = "test-${seed}.pdf"
        pdfDocument.status = PdfStatus.UPLOADED
        
        return pdfDocumentRepository.save(pdfDocument)
    }
    
    // Helper method to create test redacted PDF
    private RedactedPdf createTestRedactedPdf(PdfDocument originalPdf, int seed) {
        def redactedPdf = new RedactedPdf()
        redactedPdf.id = UUID.randomUUID()
        redactedPdf.originalPdf = originalPdf
        redactedPdf.s3Key = "redacted/test-${seed}-${UUID.randomUUID()}.pdf"
        redactedPdf.fileSize = originalPdf.fileSize
        redactedPdf.redactionCount = seed % 5 + 1
        redactedPdf.processedTimestamp = Instant.now()
        
        return redactedPdfRepository.save(redactedPdf)
    }
    
    // Helper method to extract link token from full URL
    private String extractLinkToken(String fullUrl) {
        // URL format: http://localhost:3000/share/{linkToken}
        def parts = fullUrl.split("/")
        return parts[parts.length - 1]
    }
}
