package com.pdfredaction.controller;

import com.pdfredaction.exception.RedactionException;
import com.pdfredaction.model.RedactionArea;
import com.pdfredaction.model.RedactionResult;
import com.pdfredaction.service.LinkService;
import com.pdfredaction.service.RedactionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for PDF redaction operations
 * Validates: Requirements 4.1, 4.2, 4.4, 5.1
 */
@RestController
@RequestMapping("/api/pdfs")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class RedactionController {
    
    private static final Logger logger = LoggerFactory.getLogger(RedactionController.class);
    
    private final RedactionService redactionService;
    private final LinkService linkService;
    
    @Autowired
    public RedactionController(RedactionService redactionService, LinkService linkService) {
        this.redactionService = redactionService;
        this.linkService = linkService;
    }
    
    /**
     * Process redaction areas and create a redacted PDF
     * POST /api/pdfs/{id}/redact
     * 
     * @param id The PDF document ID
     * @param request The redaction request containing redaction areas
     * @return Redaction result with shareable link
     */
    @PostMapping(value = "/{id}/redact", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> redactPdf(
            @PathVariable("id") String id,
            @RequestBody RedactionRequest request) {
        try {
            logger.info("Received redaction request: pdfId={}, redactionCount={}", 
                    id, request.getRedactions() != null ? request.getRedactions().size() : 0);
            
            // Parse UUID
            UUID pdfId;
            try {
                pdfId = UUID.fromString(id);
            } catch (IllegalArgumentException e) {
                logger.warn("Invalid PDF ID format: {}", id);
                return ResponseEntity.badRequest()
                        .body(createErrorResponse("INVALID_ID", "Invalid PDF ID format"));
            }
            
            // Validate redaction areas
            if (request.getRedactions() == null || request.getRedactions().isEmpty()) {
                logger.warn("Redaction request with no redaction areas: pdfId={}", pdfId);
                return ResponseEntity.badRequest()
                        .body(createErrorResponse("NO_REDACTIONS", 
                                "At least one redaction area is required"));
            }
            
            // Validate each redaction area
            for (RedactionArea area : request.getRedactions()) {
                if (area.getPage() < 0) {
                    logger.warn("Invalid page number in redaction area: page={}", area.getPage());
                    return ResponseEntity.badRequest()
                            .body(createErrorResponse("INVALID_REDACTION_AREA", 
                                    "Page number must be non-negative"));
                }
                if (area.getWidth() <= 0 || area.getHeight() <= 0) {
                    logger.warn("Invalid dimensions in redaction area: width={}, height={}", 
                            area.getWidth(), area.getHeight());
                    return ResponseEntity.badRequest()
                            .body(createErrorResponse("INVALID_REDACTION_AREA", 
                                    "Redaction area dimensions must be positive"));
                }
            }
            
            // Process redactions
            RedactionResult result = redactionService.processRedactions(pdfId, request.getRedactions());
            
            // Generate shareable link
            String shareableLink = linkService.generateShareableLink(result.getRedactedPdfId());
            
            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("redactedPdfId", result.getRedactedPdfId().toString());
            response.put("shareableLink", shareableLink);
            response.put("processedTimestamp", result.getProcessedTimestamp().toString());
            
            logger.info("Redaction processing successful: pdfId={}, redactedPdfId={}", 
                    pdfId, result.getRedactedPdfId());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
            
        } catch (RedactionException e) {
            logger.error("Redaction failed: errorCode={}, message={}", e.getErrorCode(), e.getMessage());
            return handleRedactionException(e);
        } catch (Exception e) {
            logger.error("Unexpected error during redaction", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("SERVER_ERROR", 
                            "Redaction failed. Your original PDF is safe. Please try again later"));
        }
    }
    
    /**
     * Handle RedactionException and return appropriate error response
     */
    private ResponseEntity<Map<String, Object>> handleRedactionException(RedactionException e) {
        return switch (e.getErrorCode()) {
            case PDF_NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(createErrorResponse("PDF_NOT_FOUND", 
                            "The requested PDF could not be found"));
            case INVALID_REDACTION_AREAS -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(createErrorResponse("INVALID_REDACTION_AREAS", 
                            "Invalid redaction areas detected. Please redraw your redactions"));
            case PDF_PROCESSING_FAILED -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("PROCESSING_FAILED", 
                            "Redaction processing failed. Your original PDF is safe. Please try again"));
            case S3_STORAGE_FAILED -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("STORAGE_FAILED", 
                            "Failed to store redacted PDF. Please try again"));
        };
    }
    
    /**
     * Create a standardized error response
     */
    private Map<String, Object> createErrorResponse(String errorCode, String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("error", errorCode);
        error.put("message", message);
        return error;
    }
    
    /**
     * Request body for redaction endpoint
     */
    public static class RedactionRequest {
        private List<RedactionArea> redactions;
        
        public RedactionRequest() {
        }
        
        public List<RedactionArea> getRedactions() {
            return redactions;
        }
        
        public void setRedactions(List<RedactionArea> redactions) {
            this.redactions = redactions;
        }
    }
}
