package com.pdfredaction.repository;

import com.pdfredaction.model.RedactedPdf;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RedactedPdfRepository extends JpaRepository<RedactedPdf, UUID> {
    
    /**
     * Find all redacted PDFs for a given original PDF
     */
    List<RedactedPdf> findByOriginalPdfId(UUID originalPdfId);
    
    /**
     * Find redacted PDF by S3 key
     */
    RedactedPdf findByS3Key(String s3Key);
}
