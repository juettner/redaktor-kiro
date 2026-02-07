package com.pdfredaction.repository

import com.pdfredaction.model.PdfDocument
import com.pdfredaction.model.PdfStatus
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.test.context.ActiveProfiles
import spock.lang.Specification
import spock.lang.Tag

import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * Property 16: PDF Query by Date and Status
 * For any set of PDFs with various upload dates and statuses, 
 * querying by a specific date range and status should return only PDFs matching those criteria.
 * 
 * Validates: Requirements 7.5
 */
@DataJpaTest
@ActiveProfiles("test")
@Tag("pdf-redaction-tool")
@Tag("Property-16")
class PdfQueryByDateAndStatusSpec extends Specification {
    
    @Autowired
    PdfDocumentRepository pdfDocumentRepository
    
    def "property: querying PDFs by date range and status returns only matching PDFs"() {
        given: "multiple PDFs with various upload dates and statuses"
        def now = Instant.now()
        def statuses = [PdfStatus.UPLOADED, PdfStatus.PROCESSING, PdfStatus.REDACTED, PdfStatus.ERROR]
        
        // Create PDFs across different time periods
        def pdfsInRange = []
        def pdfsOutOfRange = []
        
        // PDFs within target date range (last 7 days) with UPLOADED status
        10.times { i ->
            def pdf = new PdfDocument(
                "originals/in-range-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                "in-range-${i}.pdf",
                PdfStatus.UPLOADED
            )
            // Use hours instead of days to avoid boundary issues
            pdf.uploadTimestamp = now.minus(i * 12, ChronoUnit.HOURS)
            pdfDocumentRepository.save(pdf)
            pdfsInRange << pdf
        }
        
        // PDFs within date range but different status
        5.times { i ->
            def pdf = new PdfDocument(
                "originals/wrong-status-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                "wrong-status-${i}.pdf",
                PdfStatus.REDACTED
            )
            pdf.uploadTimestamp = now.minus(i * 12, ChronoUnit.HOURS)
            pdfDocumentRepository.save(pdf)
            pdfsOutOfRange << pdf
        }
        
        // PDFs outside date range with UPLOADED status
        5.times { i ->
            def pdf = new PdfDocument(
                "originals/out-of-range-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                "out-of-range-${i}.pdf",
                PdfStatus.UPLOADED
            )
            pdf.uploadTimestamp = now.minus(30 + i, ChronoUnit.DAYS)
            pdfDocumentRepository.save(pdf)
            pdfsOutOfRange << pdf
        }
        
        // Set date range to include all in-range PDFs (last 7 days with buffer)
        def startDate = now.minus(8, ChronoUnit.DAYS)
        def endDate = now.plus(1, ChronoUnit.HOURS)
        
        when: "querying PDFs by date range and status"
        def results = pdfDocumentRepository.findByUploadTimestampBetweenAndStatus(
            startDate, 
            endDate, 
            PdfStatus.UPLOADED
        )
        
        then: "only PDFs matching both criteria are returned"
        results.size() == pdfsInRange.size()
        results.every { pdf ->
            pdf.status == PdfStatus.UPLOADED &&
            pdf.uploadTimestamp >= startDate &&
            pdf.uploadTimestamp <= endDate
        }
        
        and: "PDFs with wrong status or outside date range are not included"
        pdfsOutOfRange.every { pdf ->
            !results.contains(pdf)
        }
    }
    
    def "property: querying with different date ranges returns correct subsets"() {
        given: "100 PDFs distributed across 30 days with random statuses"
        def now = Instant.now()
        def allPdfs = []
        
        100.times { i ->
            def daysAgo = (int) (Math.random() * 30)
            def status = randomStatus()
            
            def pdf = new PdfDocument(
                "originals/distributed-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                "distributed-${i}.pdf",
                status
            )
            pdf.uploadTimestamp = now.minus(daysAgo, ChronoUnit.DAYS)
            pdfDocumentRepository.save(pdf)
            allPdfs << pdf
        }
        
        when: "querying with various date ranges and statuses"
        def ranges = [
            [days: 7, status: PdfStatus.UPLOADED],
            [days: 14, status: PdfStatus.REDACTED],
            [days: 30, status: PdfStatus.PROCESSING]
        ]
        
        then: "each query returns only PDFs matching the criteria"
        ranges.every { range ->
            def startDate = now.minus(range.days, ChronoUnit.DAYS)
            def endDate = now.plus(1, ChronoUnit.DAYS)
            def results = pdfDocumentRepository.findByUploadTimestampBetweenAndStatus(
                startDate,
                endDate,
                range.status
            )
            
            // Verify all results match criteria
            results.every { pdf ->
                pdf.status == range.status &&
                pdf.uploadTimestamp >= startDate &&
                pdf.uploadTimestamp <= endDate
            }
            
            // Verify no matching PDFs are missing
            def expectedPdfs = allPdfs.findAll { pdf ->
                pdf.status == range.status &&
                pdf.uploadTimestamp >= startDate &&
                pdf.uploadTimestamp <= endDate
            }
            results.size() == expectedPdfs.size()
        }
    }
    
    def "property: querying by status only returns all PDFs with that status"() {
        given: "PDFs with various statuses"
        def statusCounts = [:]
        PdfStatus.values().each { status ->
            statusCounts[status] = 0
        }
        
        100.times { i ->
            def status = randomStatus()
            def pdf = new PdfDocument(
                "originals/status-test-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                "status-test-${i}.pdf",
                status
            )
            pdfDocumentRepository.save(pdf)
            statusCounts[status]++
        }
        
        when: "querying by each status"
        def results = [:]
        PdfStatus.values().each { status ->
            results[status] = pdfDocumentRepository.findByStatus(status)
        }
        
        then: "each query returns the correct count and all have matching status"
        PdfStatus.values().every { status ->
            def pdfs = results[status]
            pdfs.size() == statusCounts[status] &&
            pdfs.every { it.status == status }
        }
    }
    
    def "property: querying by date range only returns PDFs within that range"() {
        given: "PDFs distributed across 60 days"
        def now = Instant.now()
        def allPdfs = []
        
        100.times { i ->
            def daysAgo = (int) (Math.random() * 60)
            def pdf = new PdfDocument(
                "originals/date-range-${UUID.randomUUID()}.pdf",
                randomFileSize(),
                "date-range-${i}.pdf",
                randomStatus()
            )
            pdf.uploadTimestamp = now.minus(daysAgo, ChronoUnit.DAYS)
            pdfDocumentRepository.save(pdf)
            allPdfs << pdf
        }
        
        when: "querying with a specific date range"
        def startDate = now.minus(30, ChronoUnit.DAYS)
        def endDate = now.minus(10, ChronoUnit.DAYS)
        def results = pdfDocumentRepository.findByUploadTimestampBetween(startDate, endDate)
        
        then: "all results are within the date range"
        results.every { pdf ->
            pdf.uploadTimestamp >= startDate &&
            pdf.uploadTimestamp <= endDate
        }
        
        and: "no PDFs within the range are missing"
        def expectedPdfs = allPdfs.findAll { pdf ->
            pdf.uploadTimestamp >= startDate &&
            pdf.uploadTimestamp <= endDate
        }
        results.size() == expectedPdfs.size()
    }
    
    // Helper methods
    private Long randomFileSize() {
        return (long) (Math.random() * 50 * 1024 * 1024) + 1024
    }
    
    private PdfStatus randomStatus() {
        def statuses = PdfStatus.values()
        return statuses[(int) (Math.random() * statuses.length)]
    }
}
