package com.pdfredaction.model;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pdf_documents")
@EntityListeners(AuditingEntityListener.class)
public class PdfDocument {
    
    @Id
    private UUID id;
    
    @Column(nullable = false, length = 512)
    private String s3Key;
    
    @Column(nullable = false)
    private Long fileSize;
    
    @Column
    private Integer pageCount;
    
    @Column(nullable = false)
    private Instant uploadTimestamp;
    
    @Column(length = 255)
    private String originalFilename;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private PdfStatus status;
    
    @CreatedDate
    @Column(updatable = false)
    private Instant createdAt;
    
    @LastModifiedDate
    @Column
    private Instant updatedAt;
    
    // Constructors
    public PdfDocument() {
        this.id = UUID.randomUUID();
    }
    
    public PdfDocument(String s3Key, Long fileSize, String originalFilename, PdfStatus status) {
        this();
        this.s3Key = s3Key;
        this.fileSize = fileSize;
        this.originalFilename = originalFilename;
        this.status = status;
        this.uploadTimestamp = Instant.now();
    }
    
    // Getters and Setters
    public UUID getId() {
        return id;
    }
    
    public void setId(UUID id) {
        this.id = id;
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
    
    public Integer getPageCount() {
        return pageCount;
    }
    
    public void setPageCount(Integer pageCount) {
        this.pageCount = pageCount;
    }
    
    public Instant getUploadTimestamp() {
        return uploadTimestamp;
    }
    
    public void setUploadTimestamp(Instant uploadTimestamp) {
        this.uploadTimestamp = uploadTimestamp;
    }
    
    public String getOriginalFilename() {
        return originalFilename;
    }
    
    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }
    
    public PdfStatus getStatus() {
        return status;
    }
    
    public void setStatus(PdfStatus status) {
        this.status = status;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
    
    public Instant getUpdatedAt() {
        return updatedAt;
    }
    
    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
