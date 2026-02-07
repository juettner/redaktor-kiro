package com.pdfredaction.repository;

import com.pdfredaction.model.PdfDocument;
import com.pdfredaction.model.PdfStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface PdfDocumentRepository extends JpaRepository<PdfDocument, UUID> {
    
    /**
     * Find PDFs by upload date range and status
     * Validates: Requirements 7.5
     */
    @Query("SELECT p FROM PdfDocument p WHERE p.uploadTimestamp BETWEEN :startDate AND :endDate AND p.status = :status")
    List<PdfDocument> findByUploadTimestampBetweenAndStatus(
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate,
            @Param("status") PdfStatus status
    );
    
    /**
     * Find PDFs by upload date range
     */
    List<PdfDocument> findByUploadTimestampBetween(Instant startDate, Instant endDate);
    
    /**
     * Find PDFs by status
     */
    List<PdfDocument> findByStatus(PdfStatus status);
    
    /**
     * Find PDFs by S3 key
     */
    PdfDocument findByS3Key(String s3Key);
}
