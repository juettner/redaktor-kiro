package com.pdfredaction.model;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "redacted_pdfs")
@EntityListeners(AuditingEntityListener.class)
public class RedactedPdf {
    
    @Id
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_pdf_id", nullable = false)
    private PdfDocument originalPdf;
    
    @Column(nullable = false, length = 512)
    private String s3Key;
    
    @Column(nullable = false)
    private Long fileSize;
    
    @Column(nullable = false)
    private Integer redactionCount;
    
    @Column(nullable = false)
    private Instant processedTimestamp;
    
    @CreatedDate
    @Column(updatable = false)
    private Instant createdAt;
    
    // Constructors
    public RedactedPdf() {
        this.id = UUID.randomUUID();
    }
    
    public RedactedPdf(PdfDocument originalPdf, String s3Key, Long fileSize, Integer redactionCount) {
        this();
        this.originalPdf = originalPdf;
        this.s3Key = s3Key;
        this.fileSize = fileSize;
        this.redactionCount = redactionCount;
        this.processedTimestamp = Instant.now();
    }
    
    // Getters and Setters
    public UUID getId() {
        return id;
    }
    
    public void setId(UUID id) {
        this.id = id;
    }
    
    public PdfDocument getOriginalPdf() {
        return originalPdf;
    }
    
    public void setOriginalPdf(PdfDocument originalPdf) {
        this.originalPdf = originalPdf;
    }
    
    public String getS3Key() {
        return s3Key;
    }
    
    public void setS3Key(String s3Key) {
        this.s3Key = s3Key;
    }
    
    public Long getFileSize() {
        return fileSize;
    }
    
    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }
    
    public Integer getRedactionCount() {
        return redactionCount;
    }
    
    public void setRedactionCount(Integer redactionCount) {
        this.redactionCount = redactionCount;
    }
    
    public Instant getProcessedTimestamp() {
        return processedTimestamp;
    }
    
    public void setProcessedTimestamp(Instant processedTimestamp) {
        this.processedTimestamp = processedTimestamp;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
