package com.pdfredaction.controller;

import com.pdfredaction.exception.UploadException;
import com.pdfredaction.model.PdfDocument;
import com.pdfredaction.model.UploadResult;
import com.pdfredaction.service.StorageService;
import com.pdfredaction.service.UploadService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for PDF upload and retrieval operations
 * Validates: Requirements 1.1, 1.2, 1.3, 1.4, 1.5
 */
@RestController
@RequestMapping("/api/pdfs")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class PdfController {
    
    private static final Logger logger = LoggerFactory.getLogger(PdfController.class);
    
    private final UploadService uploadService;
    private final StorageService storageService;
    private final S3Presigner s3Presigner;
    
    @Value("${aws.s3.bucket-name}")
    private String bucketName;
    
    @Autowired
    public PdfController(UploadService uploadService, StorageService storageService, S3Presigner s3Presigner) {
        this.uploadService = uploadService;
        this.storageService = storageService;
        this.s3Presigner = s3Presigner;
    }
    
    /**
     * Upload a PDF file
     * POST /api/pdfs/upload
     * 
     * @param file The PDF file to upload
     * @return Upload result with PDF ID, timestamp, and file size
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadPdf(@RequestParam("file") MultipartFile file) {
        try {
            logger.info("Received PDF upload request: filename={}, size={}", 
                    file.getOriginalFilename(), file.getSize());
            
            // Validate that file is present
            if (file.isEmpty()) {
                logger.warn("Upload request with empty file");
                return ResponseEntity.badRequest()
                        .body(createErrorResponse("FILE_EMPTY", "Please select a file to upload"));
            }
            
            // Upload the PDF (validation happens in service layer)
            UploadResult result = uploadService.uploadPdf(file, null);
            
            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("pdfId", result.getPdfId().toString());
            response.put("uploadTimestamp", result.getUploadTimestamp().toString());
            response.put("fileSize", result.getFileSize());
            
            logger.info("PDF upload successful: pdfId={}", result.getPdfId());
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
            
        } catch (UploadException e) {
            logger.error("Upload failed: errorCode={}, message={}", e.getErrorCode(), e.getMessage());
            return handleUploadException(e);
        } catch (Exception e) {
            logger.error("Unexpected error during upload", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("SERVER_ERROR", "Upload failed. Please try again later"));
        }
    }
    
    /**
     * Get PDF metadata and presigned URL
     * GET /api/pdfs/{id}
     * 
     * @param id The PDF document ID
     * @return PDF metadata including presigned S3 URL
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getPdf(@PathVariable("id") String id) {
        try {
            logger.info("Received request to get PDF: id={}", id);
            
            // Parse UUID
            UUID pdfId;
            try {
                pdfId = UUID.fromString(id);
            } catch (IllegalArgumentException e) {
                logger.warn("Invalid PDF ID format: {}", id);
                return ResponseEntity.badRequest()
                        .body(createErrorResponse("INVALID_ID", "Invalid PDF ID format"));
            }
            
            // Get PDF metadata
            PdfDocument pdfDocument = storageService.getPdfMetadata(pdfId);
            
            // Generate presigned URL (valid for 15 minutes)
            String presignedUrl = generatePresignedUrl(pdfDocument.getS3Key());
            
            // Build response
            Map<String, Object> response = new HashMap<>();
            response.put("pdfId", pdfDocument.getId().toString());
            response.put("s3Url", presignedUrl);
            response.put("pageCount", pdfDocument.getPageCount());
            response.put("fileSize", pdfDocument.getFileSize());
            response.put("originalFilename", pdfDocument.getOriginalFilename());
            response.put("status", pdfDocument.getStatus().toString());
            response.put("uploadTimestamp", pdfDocument.getUploadTimestamp().toString());
            
            logger.info("Successfully retrieved PDF metadata: pdfId={}", pdfId);
            return ResponseEntity.ok(response);
            
        } catch (com.pdfredaction.exception.StorageException e) {
            logger.error("PDF not found: id={}", id);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(createErrorResponse("PDF_NOT_FOUND", "The requested PDF could not be found"));
        } catch (Exception e) {
            logger.error("Unexpected error retrieving PDF", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("SERVER_ERROR", "Failed to retrieve PDF. Please try again later"));
        }
    }
    
    /**
     * Generate a presigned URL for S3 object access
     */
    private String generatePresignedUrl(String s3Key) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build();
        
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(15))
                .getObjectRequest(getObjectRequest)
                .build();
        
        PresignedGetObjectRequest presignedRequest = s3Presigner.presignGetObject(presignRequest);
        return presignedRequest.url().toString();
    }
    
    /**
     * Handle UploadException and return appropriate error response
     */
    private ResponseEntity<Map<String, Object>> handleUploadException(UploadException e) {
        return switch (e.getErrorCode()) {
            case INVALID_FILE_TYPE -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(createErrorResponse("INVALID_FILE_TYPE", "Please select a PDF file"));
            case FILE_TOO_LARGE -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(createErrorResponse("FILE_TOO_LARGE", 
                            "File size exceeds 50MB limit. Please select a smaller file"));
            case INVALID_FILE_CONTENT -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(createErrorResponse("INVALID_FILE_CONTENT", 
                            "The file appears to be corrupted or is not a valid PDF"));
            case S3_UPLOAD_FAILED -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("UPLOAD_FAILED", 
                            "Upload failed due to storage issues. Please try again"));
            case DATABASE_ERROR -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("DATABASE_ERROR", 
                            "Upload failed. Please try again later"));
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
}
