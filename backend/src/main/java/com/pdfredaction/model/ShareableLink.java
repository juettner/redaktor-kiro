package com.pdfredaction.model;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "shareable_links")
@EntityListeners(AuditingEntityListener.class)
public class ShareableLink {
    
    @Id
    @Column(length = 255)
    private String linkToken;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "redacted_pdf_id", nullable = false)
    private RedactedPdf redactedPdf;
    
    @CreatedDate
    @Column(updatable = false)
    private Instant createdAt;
    
    @Column(nullable = false)
    private Long accessCount = 0L;
    
    @Column
    private Instant lastAccessedAt;
    
    // Constructors
    public ShareableLink() {
    }
    
    public ShareableLink(String linkToken, RedactedPdf redactedPdf) {
        this.linkToken = linkToken;
        this.redactedPdf = redactedPdf;
        this.accessCount = 0L;
    }
    
    public ShareableLink(RedactedPdf redactedPdf) {
        this(UUID.randomUUID().toString(), redactedPdf);
    }
    
    // Getters and Setters
    public String getLinkToken() {
        return linkToken;
    }
    
    public void setLinkToken(String linkToken) {
        this.linkToken = linkToken;
    }
    
    public RedactedPdf getRedactedPdf() {
        return redactedPdf;
    }
    
    public void setRedactedPdf(RedactedPdf redactedPdf) {
        this.redactedPdf = redactedPdf;
    }
    
    public Instant getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
    
    public Long getAccessCount() {
        return accessCount;
    }
    
    public void setAccessCount(Long accessCount) {
        this.accessCount = accessCount;
    }
    
    public Instant getLastAccessedAt() {
        return lastAccessedAt;
    }
    
    public void setLastAccessedAt(Instant lastAccessedAt) {
        this.lastAccessedAt = lastAccessedAt;
    }
    
    public void incrementAccessCount() {
        this.accessCount++;
        this.lastAccessedAt = Instant.now();
    }
}
