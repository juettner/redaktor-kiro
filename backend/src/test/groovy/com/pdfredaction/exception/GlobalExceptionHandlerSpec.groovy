package com.pdfredaction.exception

import com.pdfredaction.controller.PdfController
import com.pdfredaction.service.UploadService
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.http.MediaType
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.web.multipart.MaxUploadSizeExceededException
import spock.lang.Specification
import spock.lang.Tag
import spock.mock.DetachedMockFactory

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

/**
 * Unit tests for GlobalExceptionHandler
 * Tests error handling, error codes, and user-friendly messages
 * Validates: Requirements 10.1, 10.2, 10.3, 10.4, 10.5
 */
@WebMvcTest(controllers = [PdfController, GlobalExceptionHandler])
@ActiveProfiles("test")
@Tag("pdf-redaction-tool")
@Tag("exception-handler")
class GlobalExceptionHandlerSpec extends Specification {
    
    @Autowired
    MockMvc mockMvc
    
    @Autowired
    UploadService uploadService
    
    def "handles UploadException with INVALID_FILE_TYPE error code"() {
        given: "upload service throws UploadException with INVALID_FILE_TYPE"
        def file = new MockMultipartFile(
            "file",
            "test.txt",
            "text/plain",
            "not a pdf".bytes
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new UploadException(
                "Invalid file type",
                UploadException.ErrorCode.INVALID_FILE_TYPE
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('UPLOAD_ERROR'))
              .andExpect(jsonPath('$.message').value('Please select a PDF file. Other file types are not supported.'))
              .andExpect(jsonPath('$.errorCode').value('INVALID_FILE_TYPE'))
              .andExpect(jsonPath('$.correlationId').exists())
              .andExpect(jsonPath('$.timestamp').exists())
        
        and: "error message does not contain internal details (Requirement 10.5)"
        def response = result.andReturn().response.contentAsString
        !response.contains("Exception")
        !response.contains("stack")
        !response.contains("java.")
    }
    
    def "handles UploadException with FILE_TOO_LARGE error code"() {
        given: "upload service throws UploadException with FILE_TOO_LARGE"
        def file = new MockMultipartFile(
            "file",
            "large.pdf",
            "application/pdf",
            new byte[100]
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new UploadException(
                "File too large",
                UploadException.ErrorCode.FILE_TOO_LARGE
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "response contains user-friendly error message with actionable guidance (Requirement 10.3)"
        result.andExpect(jsonPath('$.error').value('UPLOAD_ERROR'))
              .andExpect(jsonPath('$.message').value('File size exceeds 50MB limit. Please select a smaller file.'))
              .andExpect(jsonPath('$.errorCode').value('FILE_TOO_LARGE'))
    }
    
    def "handles UploadException with INVALID_FILE_CONTENT error code"() {
        given: "upload service throws UploadException with INVALID_FILE_CONTENT"
        def file = new MockMultipartFile(
            "file",
            "corrupted.pdf",
            "application/pdf",
            "corrupted".bytes
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new UploadException(
                "Invalid PDF content",
                UploadException.ErrorCode.INVALID_FILE_CONTENT
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('UPLOAD_ERROR'))
              .andExpect(jsonPath('$.message').value('The selected file appears to be corrupted or is not a valid PDF. Please try another file.'))
              .andExpect(jsonPath('$.errorCode').value('INVALID_FILE_CONTENT'))
    }
    
    def "handles UploadException with S3_UPLOAD_FAILED error code"() {
        given: "upload service throws UploadException with S3_UPLOAD_FAILED"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new UploadException(
                "S3 upload failed",
                UploadException.ErrorCode.S3_UPLOAD_FAILED
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 500 INTERNAL SERVER ERROR"
        result.andExpect(status().isInternalServerError())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('UPLOAD_ERROR'))
              .andExpect(jsonPath('$.message').value('Upload failed due to a storage error. Please try again.'))
              .andExpect(jsonPath('$.errorCode').value('S3_UPLOAD_FAILED'))
    }
    
    def "handles UploadException with DATABASE_ERROR error code"() {
        given: "upload service throws UploadException with DATABASE_ERROR"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new UploadException(
                "Database error",
                UploadException.ErrorCode.DATABASE_ERROR
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 500 INTERNAL SERVER ERROR"
        result.andExpect(status().isInternalServerError())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('UPLOAD_ERROR'))
              .andExpect(jsonPath('$.message').value('Upload failed due to a system error. Please try again later.'))
              .andExpect(jsonPath('$.errorCode').value('DATABASE_ERROR'))
    }
    
    def "handles MaxUploadSizeExceededException"() {
        given: "upload service throws MaxUploadSizeExceededException"
        def file = new MockMultipartFile(
            "file",
            "huge.pdf",
            "application/pdf",
            new byte[100]
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new MaxUploadSizeExceededException(52428800) // 50MB
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('FILE_TOO_LARGE'))
              .andExpect(jsonPath('$.message').value('File size exceeds 50MB limit. Please select a smaller file.'))
              .andExpect(jsonPath('$.errorCode').value('FILE_TOO_LARGE'))
    }
    
    def "handles RedactionException with PDF_NOT_FOUND error code"() {
        given: "upload service throws RedactionException with PDF_NOT_FOUND"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new RedactionException(
                "PDF not found",
                RedactionException.ErrorCode.PDF_NOT_FOUND
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 404 NOT FOUND"
        result.andExpect(status().isNotFound())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('REDACTION_ERROR'))
              .andExpect(jsonPath('$.message').value('The PDF file could not be found. Please upload the file again.'))
              .andExpect(jsonPath('$.errorCode').value('PDF_NOT_FOUND'))
    }
    
    def "handles RedactionException with INVALID_REDACTION_AREAS error code"() {
        given: "upload service throws RedactionException with INVALID_REDACTION_AREAS"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new RedactionException(
                "Invalid redaction areas",
                RedactionException.ErrorCode.INVALID_REDACTION_AREAS
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "response contains user-friendly error message with actionable guidance"
        result.andExpect(jsonPath('$.error').value('REDACTION_ERROR'))
              .andExpect(jsonPath('$.message').value('Invalid redaction areas detected. Please redraw your redactions and try again.'))
              .andExpect(jsonPath('$.errorCode').value('INVALID_REDACTION_AREAS'))
    }
    
    def "handles RedactionException with PDF_PROCESSING_FAILED error code"() {
        given: "upload service throws RedactionException with PDF_PROCESSING_FAILED"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new RedactionException(
                "PDF processing failed",
                RedactionException.ErrorCode.PDF_PROCESSING_FAILED
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 500 INTERNAL SERVER ERROR"
        result.andExpect(status().isInternalServerError())
        
        and: "response contains user-friendly error message reassuring about data safety"
        result.andExpect(jsonPath('$.error').value('REDACTION_ERROR'))
              .andExpect(jsonPath('$.message').value('Redaction processing failed. Your original PDF is safe. Please try again.'))
              .andExpect(jsonPath('$.errorCode').value('PDF_PROCESSING_FAILED'))
    }
    
    def "handles StorageException with S3_OBJECT_NOT_FOUND error code"() {
        given: "upload service throws StorageException with S3_OBJECT_NOT_FOUND"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new StorageException(
                "S3 object not found",
                StorageException.ErrorCode.S3_OBJECT_NOT_FOUND
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 404 NOT FOUND"
        result.andExpect(status().isNotFound())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('STORAGE_ERROR'))
              .andExpect(jsonPath('$.message').value('The requested file could not be found.'))
              .andExpect(jsonPath('$.errorCode').value('S3_OBJECT_NOT_FOUND'))
    }
    
    def "handles StorageException with NETWORK_ERROR error code"() {
        given: "upload service throws StorageException with NETWORK_ERROR"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new StorageException(
                "Network error",
                StorageException.ErrorCode.NETWORK_ERROR
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 503 SERVICE UNAVAILABLE (Requirement 10.2 - distinguish network errors)"
        result.andExpect(status().isServiceUnavailable())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('STORAGE_ERROR'))
              .andExpect(jsonPath('$.message').value('Network error occurred. Please check your connection and try again.'))
              .andExpect(jsonPath('$.errorCode').value('NETWORK_ERROR'))
    }
    
    def "handles StorageException with PERMISSION_ERROR error code"() {
        given: "upload service throws StorageException with PERMISSION_ERROR"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new StorageException(
                "Permission denied",
                StorageException.ErrorCode.PERMISSION_ERROR
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 403 FORBIDDEN"
        result.andExpect(status().isForbidden())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('STORAGE_ERROR'))
              .andExpect(jsonPath('$.message').value('Access to the requested file was denied.'))
              .andExpect(jsonPath('$.errorCode').value('PERMISSION_ERROR'))
    }
    
    def "handles LinkNotFoundException with LINK_NOT_FOUND error code"() {
        given: "upload service throws LinkNotFoundException with LINK_NOT_FOUND"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new LinkNotFoundException(
                "Link not found",
                LinkNotFoundException.ErrorCode.LINK_NOT_FOUND
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 404 NOT FOUND"
        result.andExpect(status().isNotFound())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('LINK_NOT_FOUND'))
              .andExpect(jsonPath('$.message').value('This link is invalid or has expired.'))
              .andExpect(jsonPath('$.errorCode').value('LINK_NOT_FOUND'))
    }
    
    def "handles LinkNotFoundException with INVALID_LINK_TOKEN error code"() {
        given: "upload service throws LinkNotFoundException with INVALID_LINK_TOKEN"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new LinkNotFoundException(
                "Invalid link token",
                LinkNotFoundException.ErrorCode.INVALID_LINK_TOKEN
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 404 NOT FOUND"
        result.andExpect(status().isNotFound())
        
        and: "response contains user-friendly error message"
        result.andExpect(jsonPath('$.error').value('LINK_NOT_FOUND'))
              .andExpect(jsonPath('$.message').value('This link is invalid or has expired.'))
              .andExpect(jsonPath('$.errorCode').value('INVALID_LINK_TOKEN'))
    }
    
    def "handles generic Exception with sanitized error message"() {
        given: "upload service throws generic Exception"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new RuntimeException("Internal error with sensitive data: /var/app/config.yml")
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response is 500 INTERNAL SERVER ERROR"
        result.andExpect(status().isInternalServerError())
        
        and: "response contains generic user-friendly error message"
        result.andExpect(jsonPath('$.error').value('SERVER_ERROR'))
              .andExpect(jsonPath('$.message').value('An unexpected error occurred. Please try again later.'))
              .andExpect(jsonPath('$.errorCode').value('INTERNAL_SERVER_ERROR'))
        
        and: "error message does not contain internal details (Requirement 10.5)"
        def response = result.andReturn().response.contentAsString
        !response.contains("/var/app")
        !response.contains("config.yml")
        !response.contains("RuntimeException")
        !response.contains("stack")
    }
    
    def "error responses include correlation ID for debugging"() {
        given: "upload service throws an exception"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new UploadException(
                "Test error",
                UploadException.ErrorCode.S3_UPLOAD_FAILED
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response includes correlation ID (Requirement 10.4)"
        result.andExpect(jsonPath('$.correlationId').exists())
        
        and: "correlation ID is a valid UUID"
        def response = result.andReturn().response.contentAsString
        def correlationId = groovy.json.JsonSlurper.newInstance().parseText(response).correlationId
        UUID.fromString(correlationId) != null
    }
    
    def "error responses include timestamp"() {
        given: "upload service throws an exception"
        def file = new MockMultipartFile(
            "file",
            "test.pdf",
            "application/pdf",
            generateValidPdf()
        )
        
        uploadService.uploadPdf(_, _) >> {
            throw new UploadException(
                "Test error",
                UploadException.ErrorCode.S3_UPLOAD_FAILED
            )
        }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(
            multipart("/api/pdfs/upload")
                .file(file)
        )
        
        then: "response includes timestamp (Requirement 10.4)"
        result.andExpect(jsonPath('$.timestamp').exists())
        
        and: "timestamp is in ISO-8601 format"
        def response = result.andReturn().response.contentAsString
        def timestamp = groovy.json.JsonSlurper.newInstance().parseText(response).timestamp
        timestamp.matches(/\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}.*/)
    }
    
    def "validation errors return 400 BAD REQUEST"() {
        given: "upload service throws validation error"
        def file = new MockMultipartFile("file", "test.pdf", "application/pdf", generateValidPdf())
        uploadService.uploadPdf(_, _) >> { throw new UploadException("Invalid", UploadException.ErrorCode.INVALID_FILE_TYPE) }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(multipart("/api/pdfs/upload").file(file))
        
        then: "response is 400 BAD REQUEST (Requirement 10.2)"
        result.andExpect(status().isBadRequest())
    }
    
    def "network errors return 503 SERVICE UNAVAILABLE"() {
        given: "upload service throws network error"
        def file = new MockMultipartFile("file", "test.pdf", "application/pdf", generateValidPdf())
        uploadService.uploadPdf(_, _) >> { throw new StorageException("Network", StorageException.ErrorCode.NETWORK_ERROR) }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(multipart("/api/pdfs/upload").file(file))
        
        then: "response is 503 SERVICE UNAVAILABLE (Requirement 10.2)"
        result.andExpect(status().isServiceUnavailable())
    }
    
    def "processing errors return 500 INTERNAL SERVER ERROR"() {
        given: "upload service throws processing error"
        def file = new MockMultipartFile("file", "test.pdf", "application/pdf", generateValidPdf())
        uploadService.uploadPdf(_, _) >> { throw new RedactionException("Processing", RedactionException.ErrorCode.PDF_PROCESSING_FAILED) }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(multipart("/api/pdfs/upload").file(file))
        
        then: "response is 500 INTERNAL SERVER ERROR (Requirement 10.2)"
        result.andExpect(status().isInternalServerError())
    }
    
    def "not found errors return 404 NOT FOUND"() {
        given: "upload service throws not found error"
        def file = new MockMultipartFile("file", "test.pdf", "application/pdf", generateValidPdf())
        uploadService.uploadPdf(_, _) >> { throw new LinkNotFoundException("Not found", LinkNotFoundException.ErrorCode.LINK_NOT_FOUND) }
        
        when: "we attempt to upload"
        def result = mockMvc.perform(multipart("/api/pdfs/upload").file(file))
        
        then: "response is 404 NOT FOUND (Requirement 10.2)"
        result.andExpect(status().isNotFound())
    }
    
    // Helper method to generate a valid minimal PDF
    private byte[] generateValidPdf() {
        def pdfHeader = "%PDF-1.4\n"
        def catalog = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n"
        def pages = "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n"
        def page = "3 0 obj\n<< /Type /Page /Parent 2 0 R /Resources << /Font << /F1 << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> >> >> /MediaBox [0 0 612 792] /Contents 4 0 R >>\nendobj\n"
        def content = "4 0 obj\n<< /Length 44 >>\nstream\nBT\n/F1 12 Tf\n100 700 Td\n(Test PDF) Tj\nET\nendstream\nendobj\n"
        
        def body = catalog + pages + page + content
        def xref = "xref\n0 5\n0000000000 65535 f \n"
        
        def offset = pdfHeader.length()
        [catalog, pages, page, content].each { obj ->
            xref += String.format("%010d 00000 n \n", offset)
            offset += obj.length()
        }
        
        def trailer = "trailer\n<< /Size 5 /Root 1 0 R >>\nstartxref\n${offset}\n%%EOF\n"
        
        return (pdfHeader + body + xref + trailer).bytes
    }
    
    @TestConfiguration
    static class MockConfig {
        def factory = new DetachedMockFactory()
        
        @Bean
        UploadService uploadService() {
            return factory.Mock(UploadService)
        }
    }
}
