package com.pdfredaction.service;

import com.pdfredaction.exception.StorageException;
import com.pdfredaction.model.PdfDocument;
import com.pdfredaction.repository.PdfDocumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.InputStream;
import java.util.UUID;

/**
 * Implementation of StorageService for S3 operations and database persistence
 * Validates: Requirements 6.1, 6.2, 6.3, 6.4
 */
@Service
public class StorageServiceImpl implements StorageService {
    
    private static final Logger logger = LoggerFactory.getLogger(StorageServiceImpl.class);
    
    private final S3Client s3Client;
    private final PdfDocumentRepository pdfDocumentRepository;
    
    @Value("${aws.s3.bucket-name}")
    private String bucketName;
    
    @Autowired
    public StorageServiceImpl(S3Client s3Client, PdfDocumentRepository pdfDocumentRepository) {
        this.s3Client = s3Client;
        this.pdfDocumentRepository = pdfDocumentRepository;
    }
    
    @Override
    public String uploadToS3(InputStream content, String fileName, String contentType) {
        try {
            // Generate unique S3 key
            String s3Key = generateS3Key(fileName);
            
            logger.info("Uploading file to S3: bucket={}, key={}", bucketName, s3Key);
            
            // Create put request with server-side encryption
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .contentType(contentType)
                    .serverSideEncryption(ServerSideEncryption.AES256)
                    .build();
            
            // Upload to S3
            s3Client.putObject(putRequest, RequestBody.fromInputStream(content, content.available()));
            
            logger.info("Successfully uploaded file to S3: key={}", s3Key);
            return s3Key;
            
        } catch (S3Exception e) {
            String errorMessage = e.awsErrorDetails() != null ? e.awsErrorDetails().errorMessage() : e.getMessage();
            logger.error("S3 error during upload: {}", errorMessage, e);
            throw new StorageException("Failed to upload file to S3: " + errorMessage, e);
        } catch (Exception e) {
            logger.error("Unexpected error during S3 upload", e);
            throw new StorageException("Failed to upload file to S3", e);
        }
    }
    
    @Override
    public InputStream downloadFromS3(String s3Key) {
        try {
            logger.info("Downloading file from S3: bucket={}, key={}", bucketName, s3Key);
            
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();
            
            InputStream content = s3Client.getObject(getRequest);
            
            logger.info("Successfully downloaded file from S3: key={}", s3Key);
            return content;
            
        } catch (NoSuchKeyException e) {
            logger.error("S3 object not found: key={}", s3Key, e);
            throw new StorageException("File not found in S3: " + s3Key, e, StorageException.ErrorCode.S3_OBJECT_NOT_FOUND);
        } catch (S3Exception e) {
            String errorMessage = e.awsErrorDetails() != null ? e.awsErrorDetails().errorMessage() : e.getMessage();
            logger.error("S3 error during download: {}", errorMessage, e);
            throw new StorageException("Failed to download file from S3: " + errorMessage, e);
        } catch (Exception e) {
            logger.error("Unexpected error during S3 download", e);
            throw new StorageException("Failed to download file from S3", e);
        }
    }
    
    @Override
    @Transactional
    public PdfDocument savePdfMetadata(PdfDocument metadata) {
        try {
            logger.info("Saving PDF metadata to database: id={}", metadata.getId());
            PdfDocument saved = pdfDocumentRepository.save(metadata);
            logger.info("Successfully saved PDF metadata: id={}", saved.getId());
            return saved;
        } catch (Exception e) {
            logger.error("Error saving PDF metadata to database", e);
            throw new StorageException("Failed to save PDF metadata", e);
        }
    }
    
    @Override
    @Transactional(readOnly = true)
    public PdfDocument getPdfMetadata(UUID pdfId) {
        try {
            logger.info("Retrieving PDF metadata from database: id={}", pdfId);
            return pdfDocumentRepository.findById(pdfId)
                    .orElseThrow(() -> new StorageException("PDF metadata not found: " + pdfId));
        } catch (StorageException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error retrieving PDF metadata from database", e);
            throw new StorageException("Failed to retrieve PDF metadata", e);
        }
    }
    
    @Override
    public boolean doesS3ObjectExist(String s3Key) {
        try {
            logger.debug("Checking if S3 object exists: bucket={}, key={}", bucketName, s3Key);
            
            HeadObjectRequest headRequest = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();
            
            s3Client.headObject(headRequest);
            return true;
            
        } catch (NoSuchKeyException e) {
            logger.debug("S3 object does not exist: key={}", s3Key);
            return false;
        } catch (S3Exception e) {
            String errorMessage = e.awsErrorDetails() != null ? e.awsErrorDetails().errorMessage() : e.getMessage();
            logger.error("S3 error checking object existence: {}", errorMessage, e);
            throw new StorageException("Failed to check S3 object existence: " + errorMessage, e);
        } catch (Exception e) {
            logger.error("Unexpected error checking S3 object existence", e);
            throw new StorageException("Failed to check S3 object existence", e);
        }
    }
    
    /**
     * Generate a unique S3 key for a file
     */
    private String generateS3Key(String fileName) {
        String uuid = UUID.randomUUID().toString();
        String prefix = fileName.toLowerCase().endsWith(".pdf") ? "originals/" : "redacted/";
        return prefix + uuid + ".pdf";
    }
}
