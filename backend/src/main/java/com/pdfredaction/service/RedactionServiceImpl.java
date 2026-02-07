package com.pdfredaction.service;

import com.pdfredaction.exception.RedactionException;
import com.pdfredaction.model.*;
import com.pdfredaction.repository.PdfDocumentRepository;
import com.pdfredaction.repository.RedactedPdfRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Implementation of RedactionService using Apache PDFBox
 * Validates: Requirements 4.1, 4.2, 4.3, 4.4, 7.2
 */
@Service
public class RedactionServiceImpl implements RedactionService {
    
    private static final Logger logger = LoggerFactory.getLogger(RedactionServiceImpl.class);
    
    private final StorageService storageService;
    private final PdfDocumentRepository pdfDocumentRepository;
    private final RedactedPdfRepository redactedPdfRepository;
    
    public RedactionServiceImpl(
            StorageService storageService,
            PdfDocumentRepository pdfDocumentRepository,
            RedactedPdfRepository redactedPdfRepository) {
        this.storageService = storageService;
        this.pdfDocumentRepository = pdfDocumentRepository;
        this.redactedPdfRepository = redactedPdfRepository;
    }
    
    @Override
    @Transactional
    public RedactionResult processRedactions(UUID pdfId, List<RedactionArea> redactions) {
        logger.info("Processing redactions for PDF ID: {}", pdfId);
        
        // Validate input
        if (redactions == null || redactions.isEmpty()) {
            throw new RedactionException(
                "No redaction areas provided",
                RedactionException.ErrorCode.INVALID_REDACTION_AREAS
            );
        }
        
        // Retrieve original PDF metadata
        PdfDocument originalPdf = pdfDocumentRepository.findById(pdfId)
            .orElseThrow(() -> new RedactionException(
                "PDF not found with ID: " + pdfId,
                RedactionException.ErrorCode.PDF_NOT_FOUND
            ));
        
        PDDocument document = null;
        try {
            // Download original PDF from S3
            InputStream pdfInputStream = storageService.downloadFromS3(originalPdf.getS3Key());
            
            // Load PDF with PDFBox (PDFBox 3.x uses Loader.loadPDF)
            document = org.apache.pdfbox.Loader.loadPDF(pdfInputStream.readAllBytes());
            
            try {
                // Apply redactions
                applyRedactions(document, redactions);
                
                // Save redacted PDF to byte array
                ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
                document.save(outputStream);
                byte[] redactedPdfBytes = outputStream.toByteArray();
                
                // Upload redacted PDF to S3
                String redactedS3Key = "redacted/" + UUID.randomUUID() + ".pdf";
                String uploadedS3Key = storageService.uploadToS3(
                    new ByteArrayInputStream(redactedPdfBytes),
                    redactedS3Key,
                    "application/pdf"
                );
                
                // Create database record
                RedactedPdf redactedPdf = new RedactedPdf(
                    originalPdf,
                    uploadedS3Key,
                    (long) redactedPdfBytes.length,
                    redactions.size()
                );
                
                redactedPdf = redactedPdfRepository.save(redactedPdf);
                
                logger.info("Successfully created redacted PDF with ID: {}", redactedPdf.getId());
                
                return new RedactionResult(
                    redactedPdf.getId(),
                    redactedPdf.getS3Key(),
                    redactedPdf.getProcessedTimestamp()
                );
                
            } finally {
                if (document != null) {
                    document.close();
                }
            }
            
        } catch (RedactionException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Failed to process redactions for PDF ID: {}", pdfId, e);
            throw new RedactionException(
                "Failed to process PDF redactions",
                RedactionException.ErrorCode.PDF_PROCESSING_FAILED,
                e
            );
        }
    }
    
    /**
     * Apply redaction areas to the PDF document
     * Draws solid black rectangles over specified areas
     */
    private void applyRedactions(PDDocument document, List<RedactionArea> redactions) throws Exception {
        for (RedactionArea redaction : redactions) {
            // Validate page number
            int pageIndex = redaction.getPage() - 1; // Convert to 0-based index
            if (pageIndex < 0 || pageIndex >= document.getNumberOfPages()) {
                throw new RedactionException(
                    "Invalid page number: " + redaction.getPage(),
                    RedactionException.ErrorCode.INVALID_REDACTION_AREAS
                );
            }
            
            PDPage page = document.getPage(pageIndex);
            PDRectangle mediaBox = page.getMediaBox();
            
            // Convert coordinates from top-left origin to bottom-left origin (PDF coordinate system)
            float pdfY = mediaBox.getHeight() - redaction.getY() - redaction.getHeight();
            
            // Draw black rectangle
            PDPageContentStream contentStream = new PDPageContentStream(
                document,
                page,
                PDPageContentStream.AppendMode.APPEND,
                true,
                true
            );
            
            try {
                contentStream.setNonStrokingColor(Color.BLACK);
                contentStream.addRect(
                    redaction.getX(),
                    pdfY,
                    redaction.getWidth(),
                    redaction.getHeight()
                );
                contentStream.fill();
            } finally {
                contentStream.close();
            }
        }
    }
}
