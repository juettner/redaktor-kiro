package com.pdfredaction.controller;

import com.pdfredaction.exception.StorageException;
import com.pdfredaction.service.LinkService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for shareable link resolution
 * Validates: Requirements 5.2, 7.4
 */
@RestController
@RequestMapping("/share")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class ShareController {
    
    private static final Logger logger = LoggerFactory.getLogger(ShareController.class);
    
    private final LinkService linkService;
    
    @Autowired
    public ShareController(LinkService linkService) {
        this.linkService = linkService;
    }
    
    /**
     * Resolve shareable link and redirect to presigned S3 URL
     * GET /share/{linkToken}
     * 
     * This endpoint:
     * 1. Resolves the link token to a redacted PDF
     * 2. Increments the access count
     * 3. Updates the last accessed timestamp
     * 4. Generates a presigned S3 URL
     * 5. Redirects the user to the presigned URL
     * 
     * @param linkToken The unique link token
     * @return Redirect to presigned S3 URL
     */
    @GetMapping("/{linkToken}")
    public RedirectView resolveLink(@PathVariable("linkToken") String linkToken) {
        try {
            logger.info("Received link resolution request: linkToken={}", linkToken);
            
            // Validate link token format
            if (linkToken == null || linkToken.trim().isEmpty()) {
                logger.warn("Empty link token provided");
                throw new StorageException("Invalid link token");
            }
            
            // Get presigned URL (this also increments access count and updates timestamp)
            String presignedUrl = linkService.getPresignedUrl(linkToken);
            
            logger.info("Successfully resolved link token: linkToken={}", linkToken);
            
            // Redirect to presigned S3 URL
            RedirectView redirectView = new RedirectView();
            redirectView.setUrl(presignedUrl);
            redirectView.setStatusCode(HttpStatus.FOUND); // 302 redirect
            return redirectView;
            
        } catch (StorageException e) {
            logger.error("Link resolution failed: linkToken={}, error={}", linkToken, e.getMessage());
            // For invalid links, redirect to an error page or return error response
            // Since we're using RedirectView, we'll throw the exception to be handled by exception handler
            throw e;
        } catch (Exception e) {
            logger.error("Unexpected error during link resolution: linkToken={}", linkToken, e);
            throw new StorageException("Failed to resolve link", e);
        }
    }
    
    /**
     * Exception handler for StorageException
     * Returns a user-friendly error response for invalid or expired links
     */
    @ExceptionHandler(StorageException.class)
    public ResponseEntity<Map<String, Object>> handleStorageException(StorageException e) {
        logger.error("Storage exception in ShareController: {}", e.getMessage());
        
        Map<String, Object> error = new HashMap<>();
        error.put("error", "INVALID_LINK");
        error.put("message", "This link is invalid or has expired");
        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    
    /**
     * Exception handler for generic exceptions
     * Returns a generic error response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception e) {
        logger.error("Unexpected exception in ShareController", e);
        
        Map<String, Object> error = new HashMap<>();
        error.put("error", "SERVER_ERROR");
        error.put("message", "The requested PDF could not be found");
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }
}
