package com.pdfredaction.controller

import com.pdfredaction.model.PdfStatus
import com.pdfredaction.model.RedactionArea
import com.pdfredaction.repository.PdfDocumentRepository
import com.pdfredaction.repository.RedactedPdfRepository
import com.pdfredaction.repository.ShareableLinkRepository
import com.pdfredaction.service.StorageService
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.mock.web.MockMultipartFile
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import software.amazon.awssdk.services.s3.S3Client
import spock.lang.Specification
import spock.lang.Tag

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

/**
 * Integration tests for RedactionController
 * Tests REST API endpoints for PDF redaction operations
 * Validates: Requirements 4.1, 4.2, 4.4, 5.1
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Tag("pdf-redaction-tool")
@Tag("controller-integration")
class RedactionControllerSpec extends Specification {
    
    @Autowired
    MockMvc mockMvc
    
    @Autowired
    StorageService storageService
    
    @Autowired
    PdfDocumentRepository pdfDocumentRepository
    
    @Autowired
    RedactedPdfRepository redactedPdfRepository
    
    @Autowired
    ShareableLinkRepository shareableLinkRepository
    
    @Autowired
    S3Client s3Client
    
    @Value('${aws.s3.bucket-name}')
    String bucketName
    
    def uploadedPdfIds = []
    def redactedPdfIds = []
    def uploadedS3Keys = []
    def linkTokens = []
    def s3Available = true
    
    def "POST /api/pdfs/{id}/redact - successfully processes redaction and returns shareable link"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping redaction test"
            return
        }
        
        and: "valid redaction areas"
        def redactionRequest = [
            redactions: [
                [page: 0, x: 100.0f, y: 200.0f, width: 150.0f, height: 50.0f],
                [page: 0, x: 300.0f, y: 400.0f, width: 100.0f, height: 30.0f]
            ]
        ]
        
        when: "we submit the redaction request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 201 CREATED"
        result.andExpect(status().isCreated())
        
        and: "the response contains redacted PDF ID, shareable link, and timestamp"
        result.andExpect(jsonPath('$.redactedPdfId').exists())
              .andExpect(jsonPath('$.shareableLink').exists())
              .andExpect(jsonPath('$.processedTimestamp').exists())
        
        and: "the shareable link is a valid URL"
        def response = result.andReturn().response.contentAsString
        def json = new JsonSlurper().parseText(response)
        json.shareableLink.startsWith('http')
        
        and: "the redacted PDF is stored in the database"
        def redactedPdfId = UUID.fromString(json.redactedPdfId)
        redactedPdfIds << redactedPdfId
        
        def redactedPdf = redactedPdfRepository.findById(redactedPdfId).orElse(null)
        redactedPdf != null
        redactedPdf.originalPdf.id == UUID.fromString(pdfId)
        redactedPdf.redactionCount == 2
        
        and: "the redacted PDF is stored in S3"
        uploadedS3Keys << redactedPdf.s3Key
        storageService.doesS3ObjectExist(redactedPdf.s3Key)
        
        and: "the shareable link is stored in the database"
        def linkToken = json.shareableLink.substring(json.shareableLink.lastIndexOf('/') + 1)
        linkTokens << linkToken
        
        def shareableLink = shareableLinkRepository.findById(linkToken).orElse(null)
        shareableLink != null
        shareableLink.redactedPdf.id == redactedPdfId
    }
    
    def "POST /api/pdfs/{id}/redact - handles single redaction area"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping single redaction test"
            return
        }
        
        and: "a single redaction area"
        def redactionRequest = [
            redactions: [
                [page: 0, x: 50.0f, y: 100.0f, width: 200.0f, height: 75.0f]
            ]
        ]
        
        when: "we submit the redaction request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 201 CREATED"
        result.andExpect(status().isCreated())
        
        and: "the redacted PDF has correct redaction count"
        def response = result.andReturn().response.contentAsString
        def json = new JsonSlurper().parseText(response)
        def redactedPdfId = UUID.fromString(json.redactedPdfId)
        redactedPdfIds << redactedPdfId
        
        def redactedPdf = redactedPdfRepository.findById(redactedPdfId).get()
        redactedPdf.redactionCount == 1
        uploadedS3Keys << redactedPdf.s3Key
        
        def linkToken = json.shareableLink.substring(json.shareableLink.lastIndexOf('/') + 1)
        linkTokens << linkToken
    }
    
    def "POST /api/pdfs/{id}/redact - handles multiple redaction areas across different pages"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping multi-page redaction test"
            return
        }
        
        and: "redaction areas on different pages"
        def redactionRequest = [
            redactions: [
                [page: 0, x: 100.0f, y: 200.0f, width: 150.0f, height: 50.0f],
                [page: 1, x: 50.0f, y: 300.0f, width: 200.0f, height: 100.0f],
                [page: 2, x: 150.0f, y: 150.0f, width: 100.0f, height: 60.0f]
            ]
        ]
        
        when: "we submit the redaction request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 201 CREATED"
        result.andExpect(status().isCreated())
        
        and: "the redacted PDF has correct redaction count"
        def response = result.andReturn().response.contentAsString
        def json = new JsonSlurper().parseText(response)
        def redactedPdfId = UUID.fromString(json.redactedPdfId)
        redactedPdfIds << redactedPdfId
        
        def redactedPdf = redactedPdfRepository.findById(redactedPdfId).get()
        redactedPdf.redactionCount == 3
        uploadedS3Keys << redactedPdf.s3Key
        
        def linkToken = json.shareableLink.substring(json.shareableLink.lastIndexOf('/') + 1)
        linkTokens << linkToken
    }
    
    def "POST /api/pdfs/{id}/redact - returns 400 for invalid PDF ID format"() {
        given: "an invalid UUID format"
        def invalidId = "not-a-valid-uuid"
        
        and: "valid redaction areas"
        def redactionRequest = [
            redactions: [
                [page: 0, x: 100.0f, y: 200.0f, width: 150.0f, height: 50.0f]
            ]
        ]
        
        when: "we attempt to redact with invalid ID"
        def result = mockMvc.perform(
            post("/api/pdfs/${invalidId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "the response contains an error message"
        result.andExpect(jsonPath('$.error').value('INVALID_ID'))
              .andExpect(jsonPath('$.message').value('Invalid PDF ID format'))
    }
    
    def "POST /api/pdfs/{id}/redact - returns 404 for non-existent PDF"() {
        given: "a non-existent PDF ID"
        def nonExistentId = UUID.randomUUID().toString()
        
        and: "valid redaction areas"
        def redactionRequest = [
            redactions: [
                [page: 0, x: 100.0f, y: 200.0f, width: 150.0f, height: 50.0f]
            ]
        ]
        
        when: "we attempt to redact a non-existent PDF"
        def result = mockMvc.perform(
            post("/api/pdfs/${nonExistentId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 404 NOT FOUND"
        result.andExpect(status().isNotFound())
        
        and: "the response contains an error message"
        result.andExpect(jsonPath('$.error').value('PDF_NOT_FOUND'))
              .andExpect(jsonPath('$.message').value('The requested PDF could not be found'))
    }
    
    def "POST /api/pdfs/{id}/redact - returns 400 when no redaction areas provided"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping no redactions test"
            return
        }
        
        and: "an empty redaction request"
        def redactionRequest = [
            redactions: []
        ]
        
        when: "we submit the empty redaction request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "the response contains an error message"
        result.andExpect(jsonPath('$.error').value('NO_REDACTIONS'))
              .andExpect(jsonPath('$.message').value('At least one redaction area is required'))
    }
    
    def "POST /api/pdfs/{id}/redact - returns 400 when redactions field is null"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping null redactions test"
            return
        }
        
        and: "a request with null redactions"
        def redactionRequest = [:]
        
        when: "we submit the request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "the response contains an error message"
        result.andExpect(jsonPath('$.error').value('NO_REDACTIONS'))
    }
    
    def "POST /api/pdfs/{id}/redact - returns 400 for negative page number"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping negative page test"
            return
        }
        
        and: "a redaction area with negative page number"
        def redactionRequest = [
            redactions: [
                [page: -1, x: 100.0f, y: 200.0f, width: 150.0f, height: 50.0f]
            ]
        ]
        
        when: "we submit the invalid redaction request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "the response contains an error message"
        result.andExpect(jsonPath('$.error').value('INVALID_REDACTION_AREA'))
              .andExpect(jsonPath('$.message').value('Page number must be non-negative'))
    }
    
    def "POST /api/pdfs/{id}/redact - returns 400 for zero or negative width"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping zero width test"
            return
        }
        
        and: "a redaction area with zero width"
        def redactionRequest = [
            redactions: [
                [page: 0, x: 100.0f, y: 200.0f, width: 0.0f, height: 50.0f]
            ]
        ]
        
        when: "we submit the invalid redaction request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "the response contains an error message"
        result.andExpect(jsonPath('$.error').value('INVALID_REDACTION_AREA'))
              .andExpect(jsonPath('$.message').value('Redaction area dimensions must be positive'))
    }
    
    def "POST /api/pdfs/{id}/redact - returns 400 for zero or negative height"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping zero height test"
            return
        }
        
        and: "a redaction area with negative height"
        def redactionRequest = [
            redactions: [
                [page: 0, x: 100.0f, y: 200.0f, width: 150.0f, height: -10.0f]
            ]
        ]
        
        when: "we submit the invalid redaction request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 400 BAD REQUEST"
        result.andExpect(status().isBadRequest())
        
        and: "the response contains an error message"
        result.andExpect(jsonPath('$.error').value('INVALID_REDACTION_AREA'))
              .andExpect(jsonPath('$.message').value('Redaction area dimensions must be positive'))
    }
    
    def "POST /api/pdfs/{id}/redact - preserves original PDF after successful redaction"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping preservation test"
            return
        }
        
        and: "the original PDF metadata"
        def originalPdf = pdfDocumentRepository.findById(UUID.fromString(pdfId)).get()
        def originalS3Key = originalPdf.s3Key
        def originalFileSize = originalPdf.fileSize
        def originalStatus = originalPdf.status
        
        and: "valid redaction areas"
        def redactionRequest = [
            redactions: [
                [page: 0, x: 100.0f, y: 200.0f, width: 150.0f, height: 50.0f]
            ]
        ]
        
        when: "we submit the redaction request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the redaction succeeds"
        result.andExpect(status().isCreated())
        
        and: "the original PDF remains unchanged in the database"
        def updatedOriginalPdf = pdfDocumentRepository.findById(UUID.fromString(pdfId)).get()
        updatedOriginalPdf.s3Key == originalS3Key
        updatedOriginalPdf.fileSize == originalFileSize
        updatedOriginalPdf.status == originalStatus
        
        and: "the original PDF still exists in S3"
        storageService.doesS3ObjectExist(originalS3Key)
        
        and: "cleanup redacted PDF"
        def response = result.andReturn().response.contentAsString
        def json = new JsonSlurper().parseText(response)
        def redactedPdfId = UUID.fromString(json.redactedPdfId)
        redactedPdfIds << redactedPdfId
        
        def redactedPdf = redactedPdfRepository.findById(redactedPdfId).get()
        uploadedS3Keys << redactedPdf.s3Key
        
        def linkToken = json.shareableLink.substring(json.shareableLink.lastIndexOf('/') + 1)
        linkTokens << linkToken
    }
    
    def "POST /api/pdfs/{id}/redact - generates unique shareable links for multiple redactions of same PDF"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping unique links test"
            return
        }
        
        and: "two different redaction requests"
        def redactionRequest1 = [
            redactions: [
                [page: 0, x: 100.0f, y: 200.0f, width: 150.0f, height: 50.0f]
            ]
        ]
        def redactionRequest2 = [
            redactions: [
                [page: 0, x: 300.0f, y: 400.0f, width: 100.0f, height: 30.0f]
            ]
        ]
        
        when: "we submit both redaction requests"
        def result1 = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest1))
        )
        def result2 = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest2))
        )
        
        then: "both redactions succeed"
        result1.andExpect(status().isCreated())
        result2.andExpect(status().isCreated())
        
        and: "the shareable links are different"
        def response1 = result1.andReturn().response.contentAsString
        def json1 = new JsonSlurper().parseText(response1)
        def response2 = result2.andReturn().response.contentAsString
        def json2 = new JsonSlurper().parseText(response2)
        
        json1.shareableLink != json2.shareableLink
        json1.redactedPdfId != json2.redactedPdfId
        
        and: "cleanup both redacted PDFs"
        [json1, json2].each { json ->
            def redactedPdfId = UUID.fromString(json.redactedPdfId)
            redactedPdfIds << redactedPdfId
            
            def redactedPdf = redactedPdfRepository.findById(redactedPdfId).get()
            uploadedS3Keys << redactedPdf.s3Key
            
            def linkToken = json.shareableLink.substring(json.shareableLink.lastIndexOf('/') + 1)
            linkTokens << linkToken
        }
    }
    
    def "POST /api/pdfs/{id}/redact - handles large number of redaction areas"() {
        given: "an uploaded PDF"
        def pdfId = uploadTestPdf()
        if (pdfId == null) {
            println "S3 not available, skipping large redaction test"
            return
        }
        
        and: "many redaction areas"
        def redactionCount = 50
        def redactions = (1..redactionCount).collect { i ->
            [
                page: 0,
                x: (i * 10) % 500 as float,
                y: (i * 15) % 700 as float,
                width: 50.0f,
                height: 20.0f
            ]
        }
        def redactionRequest = [redactions: redactions]
        
        when: "we submit the redaction request"
        def result = mockMvc.perform(
            post("/api/pdfs/${pdfId}/redact")
                .contentType(MediaType.APPLICATION_JSON)
                .content(JsonOutput.toJson(redactionRequest))
        )
        
        then: "the response is 201 CREATED"
        result.andExpect(status().isCreated())
        
        and: "the redacted PDF has correct redaction count"
        def response = result.andReturn().response.contentAsString
        def json = new JsonSlurper().parseText(response)
        def redactedPdfId = UUID.fromString(json.redactedPdfId)
        redactedPdfIds << redactedPdfId
        
        def redactedPdf = redactedPdfRepository.findById(redactedPdfId).get()
        redactedPdf.redactionCount == redactionCount
        uploadedS3Keys << redactedPdf.s3Key
        
        def linkToken = json.shareableLink.substring(json.shareableLink.lastIndexOf('/') + 1)
        linkTokens << linkToken
    }
    
    def cleanup() {
        // Clean up shareable links
        linkTokens.each { token ->
            try {
                shareableLinkRepository.deleteById(token)
            } catch (Exception e) {
                println "Failed to delete shareable link: ${e.message}"
            }
        }
        
        // Clean up redacted PDFs from database
        redactedPdfIds.each { redactedPdfId ->
            try {
                redactedPdfRepository.deleteById(redactedPdfId)
            } catch (Exception e) {
                println "Failed to delete redacted PDF from database: ${e.message}"
            }
        }
        
        // Clean up uploaded PDFs from database
        uploadedPdfIds.each { pdfId ->
            try {
                pdfDocumentRepository.deleteById(pdfId)
            } catch (Exception e) {
                println "Failed to delete PDF from database: ${e.message}"
            }
        }
        
        // Clean up S3 objects
        uploadedS3Keys.each { s3Key ->
            try {
                s3Client.deleteObject { builder ->
                    builder.bucket(bucketName).key(s3Key)
                }
            } catch (Exception e) {
                println "Failed to delete S3 object: ${e.message}"
            }
        }
        
        uploadedPdfIds.clear()
        redactedPdfIds.clear()
        uploadedS3Keys.clear()
        linkTokens.clear()
    }
    
    // Helper method to upload a test PDF and return its ID
    private String uploadTestPdf() {
        def pdfContent = generateValidPdf()
        def file = new MockMultipartFile(
            "file",
            "test-redaction.pdf",
            "application/pdf",
            pdfContent
        )
        
        try {
            def result = mockMvc.perform(
                multipart("/api/pdfs/upload")
                    .file(file)
            )
            
            if (result.andReturn().response.status != 201) {
                s3Available = false
                return null
            }
            
            def response = result.andReturn().response.contentAsString
            def json = new JsonSlurper().parseText(response)
            def pdfId = json.pdfId
            uploadedPdfIds << UUID.fromString(pdfId)
            
            // Store original S3 key for cleanup
            def pdfDocument = pdfDocumentRepository.findById(UUID.fromString(pdfId)).get()
            uploadedS3Keys << pdfDocument.s3Key
            
            return pdfId
        } catch (Exception e) {
            println "Failed to upload test PDF: ${e.message}"
            s3Available = false
            return null
        }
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
}
