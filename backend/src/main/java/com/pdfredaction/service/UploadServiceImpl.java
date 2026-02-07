package com.pdfredaction.service;

import com.pdfredaction.exception.UploadException;
import com.pdfredaction.model.PdfDocument;
import com.pdfredaction.model.PdfStatus;
import com.pdfredaction.model.UploadResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.UUID;

/**
 * Implementation of UploadService for PDF file uploads
 * Validates: Requirements 1.1, 1.2, 1.3, 6.1, 7.1
 */
@Service
public class UploadServiceImpl implements UploadService {
    
    private static final Logger logger = LoggerFactory.getLogger(UploadServiceImpl.class);
    
    // PDF magic numbers (file signatures)
    private static final byte[] PDF_MAGIC_NUMBER = {0x25, 0x50, 0x44, 0x46}; // %PDF
    
    // 50MB file size limit
    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024; // 50MB in bytes
    
    private final StorageService storageService;
    
    @Autowired
    public UploadServiceImpl(StorageService storageService) {
        this.storageService = storageService;
    }
    
    @Override
    @Transactional
    public UploadResult uploadPdf(MultipartFile file, String userId) {
        logger.info("Starting PDF upload: filename={}, size={}", file.getOriginalFilename(), file.getSize());
        
        // Validate file is not empty
        if (file.isEmpty()) {
            logger.error("Upload failed: file is empty");
            throw new UploadException("File is empty", UploadException.ErrorCode.INVALID_FILE_CONTENT);
        }
        
        // Validate file size (50MB limit)
        validateFileSize(file);
        
        // Validate file type using magic number
        validateFileType(file);
        
        try {
            // Generate unique PDF ID
            UUID pdfId = UUID.randomUUID();
            
            // Upload to S3
            String s3Key;
            try (InputStream inputStream = file.getInputStream()) {
                s3Key = storageService.uploadToS3(inputStream, file.getOriginalFilename(), "application/pdf");
            }
            
            // Create database record with metadata
            PdfDocument pdfDocument = new PdfDocument();
            pdfDocument.setId(pdfId);
            pdfDocument.setS3Key(s3Key);
            pdfDocument.setFileSize(file.getSize());
            pdfDocument.setOriginalFilename(file.getOriginalFilename());
            pdfDocument.setStatus(PdfStatus.UPLOADED);
            pdfDocument.setUploadTimestamp(Instant.now());
            
            storageService.savePdfMetadata(pdfDocument);
            
            logger.info("Successfully uploaded PDF: id={}, s3Key={}", pdfId, s3Key);
            
            return new UploadResult(pdfId, s3Key, file.getSize(), pdfDocument.getUploadTimestamp());
            
        } catch (IOException e) {
            logger.error("IO error during PDF upload", e);
            throw new UploadException("Failed to read file content", e, UploadException.ErrorCode.INVALID_FILE_CONTENT);
        } catch (Exception e) {
            logger.error("Unexpected error during PDF upload", e);
            throw new UploadException("Failed to upload PDF", e, UploadException.ErrorCode.S3_UPLOAD_FAILED);
        }
    }
    
    @Override
    public PdfDocument getPdfMetadata(UUID pdfId) {
        logger.info("Retrieving PDF metadata: id={}", pdfId);
        return storageService.getPdfMetadata(pdfId);
    }
    
    /**
     * Validate file size does not exceed 50MB limit
     * Validates: Requirement 1.3
     */
    private void validateFileSize(MultipartFile file) {
        long fileSize = file.getSize();
        if (fileSize > MAX_FILE_SIZE) {
            logger.error("Upload failed: file size {} exceeds limit {}", fileSize, MAX_FILE_SIZE);
            throw new UploadException(
                    String.format("File size exceeds 50MB limit. File size: %d bytes", fileSize),
                    UploadException.ErrorCode.FILE_TOO_LARGE
            );
        }
        logger.debug("File size validation passed: {} bytes", fileSize);
    }
    
    /**
     * Validate file type is PDF using magic number checking
     * Validates: Requirement 1.2
     */
    private void validateFileType(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = new byte[PDF_MAGIC_NUMBER.length];
            int bytesRead = inputStream.read(header);
            
            if (bytesRead < PDF_MAGIC_NUMBER.length) {
                logger.error("Upload failed: file too small to be a valid PDF");
                throw new UploadException("File is not a valid PDF", UploadException.ErrorCode.INVALID_FILE_TYPE);
            }
            
            // Check if file starts with PDF magic number
            for (int i = 0; i < PDF_MAGIC_NUMBER.length; i++) {
                if (header[i] != PDF_MAGIC_NUMBER[i]) {
                    logger.error("Upload failed: file does not have PDF magic number. Filename: {}", 
                            file.getOriginalFilename());
                    throw new UploadException(
                            "File is not a valid PDF. Only PDF files are accepted.",
                            UploadException.ErrorCode.INVALID_FILE_TYPE
                    );
                }
            }
            
            logger.debug("File type validation passed: valid PDF magic number detected");
            
        } catch (IOException e) {
            logger.error("IO error during file type validation", e);
            throw new UploadException("Failed to validate file type", e, UploadException.ErrorCode.INVALID_FILE_CONTENT);
        }
    }
}
