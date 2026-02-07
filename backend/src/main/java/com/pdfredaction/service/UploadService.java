package com.pdfredaction.service;

import com.pdfredaction.model.UploadResult;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/**
 * Service interface for handling PDF file uploads
 * Validates: Requirements 1.1, 1.2, 1.3, 6.1, 7.1
 */
public interface UploadService {
    
    /**
     * Upload a PDF file with validation and storage
     * 
     * @param file The multipart file to upload
     * @param userId The user ID (optional, can be null for now)
     * @return UploadResult containing PDF ID, S3 key, file size, and timestamp
     * @throws com.pdfredaction.exception.UploadException if validation fails or upload fails
     */
    UploadResult uploadPdf(MultipartFile file, String userId);
    
    /**
     * Get PDF metadata by ID
     * 
     * @param pdfId The UUID of the PDF document
     * @return PdfMetadata containing document information
     */
    com.pdfredaction.model.PdfDocument getPdfMetadata(UUID pdfId);
}
