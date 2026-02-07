package com.pdfredaction.repository

import com.pdfredaction.model.PdfDocument
import com.pdfredaction.model.PdfStatus
import com.pdfredaction.model.RedactedPdf
import com.pdfredaction.model.ShareableLink
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.test.context.ActiveProfiles
import spock.lang.Specification
import spock.lang.Tag

import java.time.Instant

/**
 * Property 14: Database and S3 Referential Integrity
 * For any PDF document record in the database, the referenced S3 key should correspond to an existing S3 object.
 * 
 * Note: This test validates database referential integrity between entities.
 * S3 object existence validation would require S3 integration testing.
 * 
 * Validates: Requirements 6.5
 */
@DataJpaTest
@ActiveProfiles("test")
@Tag("pdf-redaction-tool")
@Tag("Property-14")
class DatabaseReferentialIntegritySpec extends Specification {
    
    @Autowired
    PdfDocumentRepository pdfDocumentRepository
    
    @Autowired
    RedactedPdfRepository redactedPdfRepository
    
    @Autowired
    ShareableLinkRepository shareableLinkRepository
    
    def "property: database maintains referential integrity between PdfDocument and RedactedPdf"() {
        given: "multiple random PDF documents with redacted versions"
        def iterations = 100
        
        when: "we create and persist PDF documents with redacted versions"
        iterations.times { i ->
            // Create original PDF
            def originalPdf = new PdfDocument(
                "originals/test-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                "test-${i}.pdf",
                PdfStatus.UPLOADED
            )
            pdfDocumentRepository.save(originalPdf)
            
            // Create redacted PDF
            def redactedPdf = new RedactedPdf(
                originalPdf,
                "redacted/test-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                randomRedactionCount()
            )
            redactedPdfRepository.save(redactedPdf)
        }
        
        then: "all redacted PDFs have valid references to original PDFs"
        def allRedactedPdfs = redactedPdfRepository.findAll()
        allRedactedPdfs.size() == iterations
        allRedactedPdfs.every { redactedPdf ->
            redactedPdf.originalPdf != null &&
            pdfDocumentRepository.existsById(redactedPdf.originalPdf.id)
        }
    }
    
    def "property: database maintains referential integrity between RedactedPdf and ShareableLink"() {
        given: "multiple redacted PDFs with shareable links"
        def iterations = 100
        
        when: "we create redacted PDFs with shareable links"
        iterations.times { i ->
            // Create original PDF
            def originalPdf = new PdfDocument(
                "originals/link-test-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                "link-test-${i}.pdf",
                PdfStatus.UPLOADED
            )
            pdfDocumentRepository.save(originalPdf)
            
            // Create redacted PDF
            def redactedPdf = new RedactedPdf(
                originalPdf,
                "redacted/link-test-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                randomRedactionCount()
            )
            redactedPdfRepository.save(redactedPdf)
            
            // Create shareable link
            def shareableLink = new ShareableLink(redactedPdf)
            shareableLinkRepository.save(shareableLink)
        }
        
        then: "all shareable links have valid references to redacted PDFs"
        def allLinks = shareableLinkRepository.findAll()
        allLinks.size() == iterations
        allLinks.every { link ->
            link.redactedPdf != null &&
            redactedPdfRepository.existsById(link.redactedPdf.id)
        }
    }
    
    // Helper methods for generating random test data
    private Long randomFileSize() {
        return (long) (Math.random() * 50 * 1024 * 1024) + 1024 // 1KB to 50MB
    }
    
    private Integer randomRedactionCount() {
        return (int) (Math.random() * 20) + 1 // 1 to 20 redactions
    }
}
