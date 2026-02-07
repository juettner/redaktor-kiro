package com.pdfredaction.service;

import com.pdfredaction.model.RedactionArea;
import com.pdfredaction.model.RedactionResult;

import java.util.List;
import java.util.UUID;

/**
 * Service interface for processing PDF redactions
 * Validates: Requirements 4.1, 4.2, 4.3, 4.4, 7.2
 */
public interface RedactionService {
    
    /**
     * Process redaction areas on a PDF and create a new redacted PDF
     * 
     * @param pdfId The UUID of the original PDF document
     * @param redactions List of redaction areas to apply
     * @return RedactionResult containing the redacted PDF ID and metadata
     * @throws com.pdfredaction.exception.RedactionException if processing fails
     */
    RedactionResult processRedactions(UUID pdfId, List<RedactionArea> redactions);
}
