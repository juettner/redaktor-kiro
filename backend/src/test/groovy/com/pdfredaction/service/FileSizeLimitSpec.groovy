package com.pdfredaction.service

import com.pdfredaction.exception.UploadException
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.ActiveProfiles
import spock.lang.Specification
import spock.lang.Tag

/**
 * Edge case test for 50MB file size limit
 * Tests files at 49MB, 50MB, and 51MB
 * 
 * Validates: Requirements 1.3
 */
@SpringBootTest
@ActiveProfiles("test")
@Tag("pdf-redaction-tool")
class FileSizeLimitSpec extends Specification {
    
    @Autowired
    UploadService uploadService
    
    def "edge case: file at 49MB should be accepted"() {
        given: "a valid PDF file at 49MB"
        def fileSize = 49 * 1024 * 1024 // 49MB
        def content = generateValidPdfContent(fileSize)
        def file = new MockMultipartFile("file", "test-49mb.pdf", "application/pdf", content)
        
        when: "we attempt to upload the file"
        def result = null
        def exception = null
        try {
            result = uploadService.uploadPdf(file, "test-user")
        } catch (Exception e) {
            exception = e
        }
        
        then: "the file should be accepted (or fail due to S3 unavailability, not size)"
        exception == null || !(exception instanceof UploadException && exception.errorCode == UploadException.ErrorCode.FILE_TOO_LARGE)
    }
    
    def "edge case: file at exactly 50MB should be accepted"() {
        given: "a valid PDF file at exactly 50MB"
        def fileSize = 50 * 1024 * 1024 // 50MB
        def content = generateValidPdfContent(fileSize)
        def file = new MockMultipartFile("file", "test-50mb.pdf", "application/pdf", content)
        
        when: "we attempt to upload the file"
        def result = null
        def exception = null
        try {
            result = uploadService.uploadPdf(file, "test-user")
        } catch (Exception e) {
            exception = e
        }
        
        then: "the file should be accepted (or fail due to S3 unavailability, not size)"
        exception == null || !(exception instanceof UploadException && exception.errorCode == UploadException.ErrorCode.FILE_TOO_LARGE)
    }
    
    def "edge case: file at 51MB should be rejected"() {
        given: "a valid PDF file at 51MB"
        def fileSize = 51 * 1024 * 1024 // 51MB
        def content = generateValidPdfContent(fileSize)
        def file = new MockMultipartFile("file", "test-51mb.pdf", "application/pdf", content)
        
        when: "we attempt to upload the file"
        uploadService.uploadPdf(file, "test-user")
        
        then: "the file should be rejected with FILE_TOO_LARGE error"
        def exception = thrown(UploadException)
        exception.errorCode == UploadException.ErrorCode.FILE_TOO_LARGE
    }
    
    def "edge case: file at 50MB + 1 byte should be rejected"() {
        given: "a valid PDF file at 50MB + 1 byte"
        def fileSize = (50 * 1024 * 1024) + 1 // 50MB + 1 byte
        def content = generateValidPdfContent(fileSize)
        def file = new MockMultipartFile("file", "test-50mb-plus-1.pdf", "application/pdf", content)
        
        when: "we attempt to upload the file"
        uploadService.uploadPdf(file, "test-user")
        
        then: "the file should be rejected with FILE_TOO_LARGE error"
        def exception = thrown(UploadException)
        exception.errorCode == UploadException.ErrorCode.FILE_TOO_LARGE
    }
    
    def "edge case: file at 50MB - 1 byte should be accepted"() {
        given: "a valid PDF file at 50MB - 1 byte"
        def fileSize = (50 * 1024 * 1024) - 1 // 50MB - 1 byte
        def content = generateValidPdfContent(fileSize)
        def file = new MockMultipartFile("file", "test-50mb-minus-1.pdf", "application/pdf", content)
        
        when: "we attempt to upload the file"
        def result = null
        def exception = null
        try {
            result = uploadService.uploadPdf(file, "test-user")
        } catch (Exception e) {
            exception = e
        }
        
        then: "the file should be accepted (or fail due to S3 unavailability, not size)"
        exception == null || !(exception instanceof UploadException && exception.errorCode == UploadException.ErrorCode.FILE_TOO_LARGE)
    }
    
    // Helper method to generate valid PDF content of specific size
    private byte[] generateValidPdfContent(int targetSize) {
        // Start with a minimal valid PDF structure
        def pdfHeader = "%PDF-1.4\n"
        def pdfContent = """1 0 obj
<< /Type /Catalog /Pages 2 0 R >>
endobj
2 0 obj
<< /Type /Pages /Kids [3 0 R] /Count 1 >>
endobj
3 0 obj
<< /Type /Page /Parent 2 0 R /Resources << /Font << /F1 << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> >> >> /MediaBox [0 0 612 792] /Contents 4 0 R >>
endobj
4 0 obj
<< /Length 44 >>
stream
BT
/F1 12 Tf
100 700 Td
(Test PDF) Tj
ET
endstream
endobj
xref
0 5
0000000000 65535 f 
0000000009 00000 n 
0000000058 00000 n 
0000000115 00000 n 
0000000317 00000 n 
trailer
<< /Size 5 /Root 1 0 R >>
startxref
410
%%EOF
"""
        
        def basePdf = (pdfHeader + pdfContent).bytes
        
        if (basePdf.length >= targetSize) {
            return basePdf
        }
        
        // Pad with PDF comments to reach target size
        def baos = new ByteArrayOutputStream()
        baos.write(basePdf)
        
        // Add comments (which are valid in PDF) to pad to target size
        def padding = "% " + ("X" * 77) + "\n"
        def paddingBytes = padding.bytes
        def paddingNeeded = targetSize - basePdf.length
        def fullPaddings = paddingNeeded / paddingBytes.length
        def remainingBytes = paddingNeeded % paddingBytes.length
        
        fullPaddings.times {
            baos.write(paddingBytes)
        }
        
        if (remainingBytes > 0) {
            baos.write(paddingBytes, 0, remainingBytes)
        }
        
        return baos.toByteArray()
    }
}
