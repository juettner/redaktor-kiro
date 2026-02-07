package com.pdfredaction.service

import com.pdfredaction.model.PdfDocument
import com.pdfredaction.model.PdfStatus
import com.pdfredaction.model.RedactedPdf
import com.pdfredaction.repository.PdfDocumentRepository
import com.pdfredaction.repository.RedactedPdfRepository
import com.pdfredaction.repository.ShareableLinkRepository
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import spock.lang.Specification
import spock.lang.Tag

import java.time.Instant

/**
 * Property 11: Unique Shareable Link Generation
 * For any set of redacted PDFs, all generated shareable links should have unique link tokens.
 * 
 * **Validates: Requirements 5.1, 6.2**
 */
@SpringBootTest
@ActiveProfiles("test")
@Tag("pdf-redaction-tool")
@Tag("Property-11")
class UniqueLinkGenerationSpec extends Specification {
    
    @Autowired
    LinkService linkService
    
    @Autowired
    PdfDocumentRepository pdfDocumentRepository
    
    @Autowired
    RedactedPdfRepository redactedPdfRepository
    
    @Autowired
    ShareableLinkRepository shareableLinkRepository
    
    def "property: all generated shareable links have unique link tokens"() {
        given: "multiple redacted PDFs"
        def iterations = 100
        def redactedPdfs = []
        def generatedLinks = []
        
        // Create test data
        iterations.times { i ->
            def originalPdf = createTestPdfDocument(i)
            def redactedPdf = createTestRedactedPdf(originalPdf, i)
            redactedPdfs << redactedPdf
        }
        
        when: "we generate shareable links for all redacted PDFs"
        redactedPdfs.each { redactedPdf ->
            def link = linkService.generateShareableLink(redactedPdf.id)
            generatedLinks << link
        }
        
        then: "all generated links are non-null and non-empty"
        generatedLinks.every { link -> link != null && !link.isEmpty() }
        
        and: "all link tokens are unique"
        def linkTokens = generatedLinks.collect { extractLinkToken(it) }
        linkTokens.size() == linkTokens.toSet().size()
        
        and: "all link tokens are stored in the database"
        linkTokens.every { token ->
            shareableLinkRepository.findByLinkToken(token).isPresent()
        }
        
        and: "each link token maps to the correct redacted PDF"
        linkTokens.eachWithIndex { token, idx ->
            def shareableLink = shareableLinkRepository.findByLinkToken(token).get()
            shareableLink.redactedPdf.id == redactedPdfs[idx].id
        }
        
        cleanup: "delete test data"
        linkTokens.each { token ->
            try {
                shareableLinkRepository.deleteById(token)
            } catch (Exception e) {
                println "Failed to cleanup link: ${e.message}"
            }
        }
        redactedPdfs.each { redactedPdf ->
            try {
                redactedPdfRepository.deleteById(redactedPdf.id)
            } catch (Exception e) {
                println "Failed to cleanup redacted PDF: ${e.message}"
            }
        }
        redactedPdfs.each { redactedPdf ->
            try {
                pdfDocumentRepository.deleteById(redactedPdf.originalPdf.id)
            } catch (Exception e) {
                println "Failed to cleanup original PDF: ${e.message}"
            }
        }
    }
    
    def "property: generating multiple links for the same redacted PDF creates unique tokens"() {
        given: "a single redacted PDF"
        def originalPdf = createTestPdfDocument(0)
        def redactedPdf = createTestRedactedPdf(originalPdf, 0)
        def iterations = 50
        def generatedLinks = []
        
        when: "we generate multiple shareable links for the same redacted PDF"
        iterations.times {
            def link = linkService.generateShareableLink(redactedPdf.id)
            generatedLinks << link
        }
        
        then: "all generated links have unique tokens"
        def linkTokens = generatedLinks.collect { extractLinkToken(it) }
        linkTokens.size() == linkTokens.toSet().size()
        
        and: "all tokens map to the same redacted PDF"
        linkTokens.every { token ->
            def shareableLink = shareableLinkRepository.findByLinkToken(token).get()
            shareableLink.redactedPdf.id == redactedPdf.id
        }
        
        cleanup: "delete test data"
        linkTokens.each { token ->
            try {
                shareableLinkRepository.deleteById(token)
            } catch (Exception e) {
                println "Failed to cleanup link: ${e.message}"
            }
        }
        try {
            redactedPdfRepository.deleteById(redactedPdf.id)
            pdfDocumentRepository.deleteById(originalPdf.id)
        } catch (Exception e) {
            println "Failed to cleanup PDFs: ${e.message}"
        }
    }
    
    def "property: link tokens are valid UUIDs"() {
        given: "multiple redacted PDFs"
        def iterations = 100
        def redactedPdfs = []
        def generatedLinks = []
        
        // Create test data
        iterations.times { i ->
            def originalPdf = createTestPdfDocument(i)
            def redactedPdf = createTestRedactedPdf(originalPdf, i)
            redactedPdfs << redactedPdf
        }
        
        when: "we generate shareable links"
        redactedPdfs.each { redactedPdf ->
            def link = linkService.generateShareableLink(redactedPdf.id)
            generatedLinks << link
        }
        
        then: "all link tokens are valid UUIDs"
        def linkTokens = generatedLinks.collect { extractLinkToken(it) }
        linkTokens.every { token ->
            try {
                UUID.fromString(token)
                true
            } catch (IllegalArgumentException e) {
                false
            }
        }
        
        cleanup: "delete test data"
        linkTokens.each { token ->
            try {
                shareableLinkRepository.deleteById(token)
            } catch (Exception e) {
                println "Failed to cleanup link: ${e.message}"
            }
        }
        redactedPdfs.each { redactedPdf ->
            try {
                redactedPdfRepository.deleteById(redactedPdf.id)
                pdfDocumentRepository.deleteById(redactedPdf.originalPdf.id)
            } catch (Exception e) {
                println "Failed to cleanup PDFs: ${e.message}"
            }
        }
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
