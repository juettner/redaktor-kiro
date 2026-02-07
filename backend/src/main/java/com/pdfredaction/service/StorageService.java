package com.pdfredaction.service;

import com.pdfredaction.model.PdfDocument;

import java.io.InputStream;
import java.util.UUID;

/**
 * Service interface for managing S3 operations and database persistence
 * Validates: Requirements 6.1, 6.2, 6.3, 6.4
 */
public interface StorageService {
    
    /**
     * Upload content to S3 with server-side encryption
     * 
     * @param content The input stream of the file content
     * @param fileName The name of the file
     * @param contentType The MIME type of the file
     * @return The S3 key where the file was stored
     */
    String uploadToS3(InputStream content, String fileName, String contentType);
    
    /**
     * Download content from S3
     * 
     * @param s3Key The S3 key of the file to download
     * @return InputStream of the file content
     */
    InputStream downloadFromS3(String s3Key);
    
    /**
     * Save PDF metadata to the database
     * 
     * @param metadata The PDF document metadata to persist
     * @return The saved PdfDocument entity
     */
    PdfDocument savePdfMetadata(PdfDocument metadata);
    
    /**
     * Get PDF metadata from the database
     * 
     * @param pdfId The UUID of the PDF document
     * @return The PdfDocument entity
     */
    PdfDocument getPdfMetadata(UUID pdfId);
    
    /**
     * Check if an S3 object exists
     * 
     * @param s3Key The S3 key to check
     * @return true if the object exists, false otherwise
     */
    boolean doesS3ObjectExist(String s3Key);
}
