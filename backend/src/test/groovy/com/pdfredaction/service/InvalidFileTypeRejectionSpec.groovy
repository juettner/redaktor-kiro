package com.pdfredaction.service

import com.pdfredaction.exception.UploadException
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.ActiveProfiles
import spock.lang.Specification
import spock.lang.Tag

/**
 * Property 2: Invalid File Type Rejection
 * For any non-PDF file, attempting to upload it should result in rejection with an appropriate error code.
 * 
 * Validates: Requirements 1.2
 */
@SpringBootTest
@ActiveProfiles("test")
@Tag("pdf-redaction-tool")
@Tag("Property-2")
class InvalidFileTypeRejectionSpec extends Specification {
    
    @Autowired
    UploadService uploadService
    
    def "property: non-PDF files are rejected with INVALID_FILE_TYPE error"() {
        given: "multiple non-PDF files with various content types"
        def iterations = 100
        def testFiles = []
        
        when: "we generate various non-PDF files"
        iterations.times { i ->
            def fileType = i % 10
            def content
            def filename
            def contentType
            def baos // Declare here for use in multiple cases
            
            switch (fileType) {
                case 0: // Plain text
                    content = "This is a plain text file ${i}".bytes
                    filename = "test-${i}.txt"
                    contentType = "text/plain"
                    break
                case 1: // HTML
                    content = "<html><body>Test ${i}</body></html>".bytes
                    filename = "test-${i}.html"
                    contentType = "text/html"
                    break
                case 2: // JSON
                    content = "{\"test\": ${i}}".bytes
                    filename = "test-${i}.json"
                    contentType = "application/json"
                    break
                case 3: // XML
                    content = "<?xml version=\"1.0\"?><test>${i}</test>".bytes
                    filename = "test-${i}.xml"
                    contentType = "application/xml"
                    break
                case 4: // JPEG (fake header)
                    baos = new ByteArrayOutputStream()
                    baos.write([0xFF, 0xD8, 0xFF, 0xE0] as byte[])
                    baos.write("fake jpeg ${i}".bytes)
                    content = baos.toByteArray()
                    filename = "test-${i}.jpg"
                    contentType = "image/jpeg"
                    break
                case 5: // PNG (fake header)
                    baos = new ByteArrayOutputStream()
                    baos.write([0x89, 0x50, 0x4E, 0x47] as byte[])
                    baos.write("fake png ${i}".bytes)
                    content = baos.toByteArray()
                    filename = "test-${i}.png"
                    contentType = "image/png"
                    break
                case 6: // ZIP (fake header)
                    baos = new ByteArrayOutputStream()
                    baos.write([0x50, 0x4B, 0x03, 0x04] as byte[])
                    baos.write("fake zip ${i}".bytes)
                    content = baos.toByteArray()
                    filename = "test-${i}.zip"
                    contentType = "application/zip"
                    break
                case 7: // Word document (fake header)
                    baos = new ByteArrayOutputStream()
                    baos.write([0xD0, 0xCF, 0x11, 0xE0] as byte[])
                    baos.write("fake doc ${i}".bytes)
                    content = baos.toByteArray()
                    filename = "test-${i}.doc"
                    contentType = "application/msword"
                    break
                case 8: // Random binary data
                    def random = new Random(i)
                    content = new byte[100]
                    random.nextBytes(content)
                    filename = "test-${i}.bin"
                    contentType = "application/octet-stream"
                    break
                case 9: // Empty file
                    content = new byte[0]
                    filename = "test-${i}.empty"
                    contentType = "application/octet-stream"
                    break
            }
            
            testFiles << new MockMultipartFile("file", filename, contentType, content)
        }
        
        then: "all non-PDF files are rejected with INVALID_FILE_TYPE error"
        testFiles.every { file ->
            try {
                uploadService.uploadPdf(file, "test-user")
                false // Should not reach here
            } catch (UploadException e) {
                e.errorCode == UploadException.ErrorCode.INVALID_FILE_TYPE ||
                e.errorCode == UploadException.ErrorCode.INVALID_FILE_CONTENT
            }
        }
    }
    
    def "property: files with PDF extension but non-PDF content are rejected"() {
        given: "files with .pdf extension but invalid content"
        def iterations = 50
        def testFiles = []
        
        when: "we create fake PDF files"
        iterations.times { i ->
            def content
            
            // Various types of invalid content with .pdf extension
            switch (i % 5) {
                case 0: // Plain text with .pdf extension
                    content = "This is not a PDF ${i}".bytes
                    break
                case 1: // HTML with .pdf extension
                    content = "<html><body>Fake PDF ${i}</body></html>".bytes
                    break
                case 2: // Wrong magic number (close but not exact)
                    content = "%PDE-1.4\nFake PDF ${i}".bytes
                    break
                case 3: // Partial PDF header
                    content = "%PD".bytes
                    break
                case 4: // Empty file with .pdf extension
                    content = new byte[0]
                    break
            }
            
            testFiles << new MockMultipartFile(
                "file",
                "fake-${i}.pdf",
                "application/pdf",
                content
            )
        }
        
        then: "all fake PDFs are rejected"
        testFiles.every { file ->
            try {
                uploadService.uploadPdf(file, "test-user")
                false // Should not reach here
            } catch (UploadException e) {
                e.errorCode == UploadException.ErrorCode.INVALID_FILE_TYPE ||
                e.errorCode == UploadException.ErrorCode.INVALID_FILE_CONTENT
            }
        }
    }
    
    def "property: error messages for invalid file types are user-friendly"() {
        given: "various non-PDF files"
        def testFiles = [
            new MockMultipartFile("file", "test.txt", "text/plain", "text content".bytes),
            new MockMultipartFile("file", "test.jpg", "image/jpeg", [0xFF, 0xD8, 0xFF, 0xE0] as byte[]),
            new MockMultipartFile("file", "test.html", "text/html", "<html></html>".bytes)
        ]
        
        when: "we attempt to upload non-PDF files"
        def errors = testFiles.collect { file ->
            try {
                uploadService.uploadPdf(file, "test-user")
                null
            } catch (UploadException e) {
                e.message
            }
        }
        
        then: "all error messages are present and user-friendly"
        errors.every { message ->
            message != null &&
            message.length() > 0 &&
            !message.contains("Exception") &&
            !message.contains("Stack")
        }
    }
}
