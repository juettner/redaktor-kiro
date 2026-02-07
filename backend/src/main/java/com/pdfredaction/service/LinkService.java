package com.pdfredaction.service;

import java.util.UUID;

/**
 * Service interface for generating and resolving shareable links
 * Validates: Requirements 5.1, 5.2, 7.3, 7.4
 */
public interface LinkService {
    
    /**
     * Generate a unique shareable link for a redacted PDF
     * 
     * @param redactedPdfId The UUID of the redacted PDF
     * @return The full shareable URL with link token
     */
    String generateShareableLink(UUID redactedPdfId);
    
    /**
     * Resolve a link token to the redacted PDF ID
     * 
     * @param linkToken The unique link token
     * @return The UUID of the redacted PDF
     */
    UUID resolveLinkToPdfId(String linkToken);
    
    /**
     * Get a presigned S3 URL for accessing the redacted PDF
     * 
     * @param linkToken The unique link token
     * @return A presigned S3 URL valid for 15 minutes
     */
    String getPresignedUrl(String linkToken);
}
