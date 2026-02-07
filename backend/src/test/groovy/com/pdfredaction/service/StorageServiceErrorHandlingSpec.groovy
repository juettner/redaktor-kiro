package com.pdfredaction.service

import com.pdfredaction.exception.StorageException
import com.pdfredaction.model.PdfDocument
import com.pdfredaction.model.PdfStatus
import com.pdfredaction.repository.PdfDocumentRepository
import org.springframework.beans.factory.annotation.Value
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.*
import spock.lang.Specification
import spock.lang.Tag

/**
 * Unit tests for S3 error handling
 * Tests network failures, permission errors, bucket not found
 * Validates: Requirements 10.2, 10.4
 */
@Tag("pdf-redaction-tool")
@Tag("unit-test")
class StorageServiceErrorHandlingSpec extends Specification {
    
    S3Client s3Client
    PdfDocumentRepository pdfDocumentRepository
    StorageServiceImpl storageService
    String bucketName = "test-bucket"
    
    def setup() {
        s3Client = Mock(S3Client)
        pdfDocumentRepository = Mock(PdfDocumentRepository)
        storageService = new StorageServiceImpl(s3Client, pdfDocumentRepository)
        storageService.bucketName = bucketName
    }
    
    def "uploadToS3 throws StorageException with PERMISSION_ERROR when access is denied"() {
        given: "a PDF file to upload"
        def content = new ByteArrayInputStream("test content".bytes)
        def fileName = "test.pdf"
        def contentType = "application/pdf"
        
        and: "S3 client throws access denied exception"
        s3Client.putObject(_ as PutObjectRequest, _ as software.amazon.awssdk.core.sync.RequestBody) >> {
            throw S3Exception.builder()
                .message("Access Denied")
                .statusCode(403)
                .build()
        }
        
        when: "we attempt to upload"
        storageService.uploadToS3(content, fileName, contentType)
        
        then: "a StorageException is thrown"
        def exception = thrown(StorageException)
        exception.message.contains("Access Denied")
        exception.errorCode == StorageException.ErrorCode.PERMISSION_ERROR
    }
    
    def "uploadToS3 throws StorageException with BUCKET_NOT_FOUND when bucket doesn't exist"() {
        given: "a PDF file to upload"
        def content = new ByteArrayInputStream("test content".bytes)
        def fileName = "test.pdf"
        def contentType = "application/pdf"
        
        and: "S3 client throws NoSuchBucket exception"
        s3Client.putObject(_ as PutObjectRequest, _ as software.amazon.awssdk.core.sync.RequestBody) >> {
            throw S3Exception.builder()
                .message("The specified bucket does not exist: NoSuchBucket")
                .statusCode(404)
                .build()
        }
        
        when: "we attempt to upload"
        storageService.uploadToS3(content, fileName, contentType)
        
        then: "a StorageException is thrown"
        def exception = thrown(StorageException)
        exception.message.contains("NoSuchBucket")
        exception.errorCode == StorageException.ErrorCode.BUCKET_NOT_FOUND
    }
    
    def "uploadToS3 throws StorageException with NETWORK_ERROR on network failure"() {
        given: "a PDF file to upload"
        def content = new ByteArrayInputStream("test content".bytes)
        def fileName = "test.pdf"
        def contentType = "application/pdf"
        
        and: "S3 client throws network timeout exception"
        s3Client.putObject(_ as PutObjectRequest, _ as software.amazon.awssdk.core.sync.RequestBody) >> {
            throw S3Exception.builder()
                .message("Network timeout occurred")
                .statusCode(500)
                .build()
        }
        
        when: "we attempt to upload"
        storageService.uploadToS3(content, fileName, contentType)
        
        then: "a StorageException is thrown"
        def exception = thrown(StorageException)
        exception.message.contains("timeout")
        exception.errorCode == StorageException.ErrorCode.NETWORK_ERROR
    }
    
    def "downloadFromS3 throws StorageException with S3_OBJECT_NOT_FOUND when key doesn't exist"() {
        given: "an S3 key that doesn't exist"
        def s3Key = "originals/nonexistent.pdf"
        
        and: "S3 client throws NoSuchKey exception"
        s3Client.getObject(_ as GetObjectRequest) >> {
            throw NoSuchKeyException.builder()
                .message("The specified key does not exist")
                .build()
        }
        
        when: "we attempt to download"
        storageService.downloadFromS3(s3Key)
        
        then: "a StorageException is thrown"
        def exception = thrown(StorageException)
        exception.message.contains("not found")
        exception.errorCode == StorageException.ErrorCode.S3_OBJECT_NOT_FOUND
    }
    
    def "downloadFromS3 throws StorageException with PERMISSION_ERROR when access is denied"() {
        given: "an S3 key"
        def s3Key = "originals/test.pdf"
        
        and: "S3 client throws access denied exception"
        s3Client.getObject(_ as GetObjectRequest) >> {
            throw S3Exception.builder()
                .message("Access Denied")
                .statusCode(403)
                .build()
        }
        
        when: "we attempt to download"
        storageService.downloadFromS3(s3Key)
        
        then: "a StorageException is thrown"
        def exception = thrown(StorageException)
        exception.message.contains("Access Denied")
        exception.errorCode == StorageException.ErrorCode.PERMISSION_ERROR
    }
    
    def "doesS3ObjectExist returns false when key doesn't exist"() {
        given: "an S3 key that doesn't exist"
        def s3Key = "originals/nonexistent.pdf"
        
        and: "S3 client throws NoSuchKey exception"
        s3Client.headObject(_ as HeadObjectRequest) >> {
            throw NoSuchKeyException.builder()
                .message("The specified key does not exist")
                .build()
        }
        
        when: "we check if the object exists"
        def exists = storageService.doesS3ObjectExist(s3Key)
        
        then: "it returns false"
        !exists
    }
    
    def "doesS3ObjectExist throws StorageException on S3 error other than NoSuchKey"() {
        given: "an S3 key"
        def s3Key = "originals/test.pdf"
        
        and: "S3 client throws access denied exception"
        s3Client.headObject(_ as HeadObjectRequest) >> {
            throw S3Exception.builder()
                .message("Access Denied")
                .statusCode(403)
                .build()
        }
        
        when: "we check if the object exists"
        storageService.doesS3ObjectExist(s3Key)
        
        then: "a StorageException is thrown"
        def exception = thrown(StorageException)
        exception.message.contains("Access Denied")
    }
    
    def "savePdfMetadata throws StorageException with DATABASE_ERROR on database failure"() {
        given: "PDF metadata to save"
        def pdfDoc = new PdfDocument(
            "originals/test.pdf",
            1024L,
            "test.pdf",
            PdfStatus.UPLOADED
        )
        
        and: "repository throws exception"
        pdfDocumentRepository.save(_ as PdfDocument) >> {
            throw new RuntimeException("Database connection failed")
        }
        
        when: "we attempt to save metadata"
        storageService.savePdfMetadata(pdfDoc)
        
        then: "a StorageException is thrown"
        def exception = thrown(StorageException)
        exception.message.contains("Failed to save PDF metadata")
    }
    
    def "getPdfMetadata throws StorageException when PDF not found"() {
        given: "a PDF ID that doesn't exist"
        def pdfId = UUID.randomUUID()
        
        and: "repository returns empty"
        pdfDocumentRepository.findById(pdfId) >> Optional.empty()
        
        when: "we attempt to get metadata"
        storageService.getPdfMetadata(pdfId)
        
        then: "a StorageException is thrown"
        def exception = thrown(StorageException)
        exception.message.contains("not found")
    }
    
    def "error handling preserves error details for logging"() {
        given: "a PDF file to upload"
        def content = new ByteArrayInputStream("test content".bytes)
        def fileName = "test.pdf"
        def contentType = "application/pdf"
        
        and: "S3 client throws exception with specific error details"
        def originalException = S3Exception.builder()
            .message("Specific error: Request ID 12345")
            .statusCode(500)
            .build()
        
        s3Client.putObject(_ as PutObjectRequest, _ as software.amazon.awssdk.core.sync.RequestBody) >> {
            throw originalException
        }
        
        when: "we attempt to upload"
        storageService.uploadToS3(content, fileName, contentType)
        
        then: "the exception preserves the original cause"
        def exception = thrown(StorageException)
        exception.cause == originalException
        exception.message.contains("Request ID 12345")
    }
}
