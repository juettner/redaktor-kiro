package com.pdfredaction.service;

import com.pdfredaction.exception.StorageException;
import com.pdfredaction.model.RedactedPdf;
import com.pdfredaction.model.ShareableLink;
import com.pdfredaction.repository.RedactedPdfRepository;
import com.pdfredaction.repository.ShareableLinkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.time.Duration;
import java.util.UUID;

/**
 * Implementation of LinkService for shareable link generation and resolution
 * Validates: Requirements 5.1, 5.2, 7.3, 7.4
 */
@Service
public class LinkServiceImpl implements LinkService {
    
    private static final Logger logger = LoggerFactory.getLogger(LinkServiceImpl.class);
    private static final Duration PRESIGNED_URL_DURATION = Duration.ofMinutes(15);
    
    private final ShareableLinkRepository shareableLinkRepository;
    private final RedactedPdfRepository redactedPdfRepository;
    private final S3Presigner s3Presigner;
    
    @Value("${aws.s3.bucket-name}")
    private String bucketName;
    
    @Value("${app.link.base-url}")
    private String baseUrl;
    
    @Autowired
    public LinkServiceImpl(
            ShareableLinkRepository shareableLinkRepository,
            RedactedPdfRepository redactedPdfRepository,
            S3Presigner s3Presigner) {
        this.shareableLinkRepository = shareableLinkRepository;
        this.redactedPdfRepository = redactedPdfRepository;
        this.s3Presigner = s3Presigner;
    }
    
    @Override
    @Transactional
    public String generateShareableLink(UUID redactedPdfId) {
        try {
            logger.info("Generating shareable link for redacted PDF: id={}", redactedPdfId);
            
            // Verify the redacted PDF exists
            RedactedPdf redactedPdf = redactedPdfRepository.findById(redactedPdfId)
                    .orElseThrow(() -> new StorageException("Redacted PDF not found: " + redactedPdfId));
            
            // Generate unique link token (UUID)
            String linkToken = UUID.randomUUID().toString();
            
            // Create and save shareable link
            ShareableLink shareableLink = new ShareableLink(linkToken, redactedPdf);
            shareableLinkRepository.save(shareableLink);
            
            // Construct full URL
            String fullUrl = baseUrl + "/share/" + linkToken;
            
            logger.info("Successfully generated shareable link: token={}, redactedPdfId={}", linkToken, redactedPdfId);
            return fullUrl;
            
        } catch (StorageException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error generating shareable link for redacted PDF: id={}", redactedPdfId, e);
            throw new StorageException("Failed to generate shareable link", e);
        }
    }
    
    @Override
    @Transactional(readOnly = true)
    public UUID resolveLinkToPdfId(String linkToken) {
        try {
            logger.info("Resolving link token to PDF ID: token={}", linkToken);
            
            ShareableLink shareableLink = shareableLinkRepository.findByLinkToken(linkToken)
                    .orElseThrow(() -> new StorageException("Invalid or expired link token: " + linkToken));
            
            UUID redactedPdfId = shareableLink.getRedactedPdf().getId();
            
            logger.info("Successfully resolved link token: token={}, redactedPdfId={}", linkToken, redactedPdfId);
            return redactedPdfId;
            
        } catch (StorageException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error resolving link token: token={}", linkToken, e);
            throw new StorageException("Failed to resolve link token", e);
        }
    }
    
    @Override
    @Transactional
    public String getPresignedUrl(String linkToken) {
        try {
            logger.info("Getting presigned URL for link token: token={}", linkToken);
            
            // Resolve link token to shareable link
            ShareableLink shareableLink = shareableLinkRepository.findByLinkToken(linkToken)
                    .orElseThrow(() -> new StorageException("Invalid or expired link token: " + linkToken));
            
            // Increment access count
            shareableLink.incrementAccessCount();
            shareableLinkRepository.save(shareableLink);
            
            // Get S3 key from redacted PDF
            String s3Key = shareableLink.getRedactedPdf().getS3Key();
            
            // Generate presigned URL
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();
            
            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(PRESIGNED_URL_DURATION)
                    .getObjectRequest(getObjectRequest)
                    .build();
            
            PresignedGetObjectRequest presignedRequest = s3Presigner.presignGetObject(presignRequest);
            String presignedUrl = presignedRequest.url().toString();
            
            logger.info("Successfully generated presigned URL: token={}, s3Key={}, accessCount={}", 
                    linkToken, s3Key, shareableLink.getAccessCount());
            
            return presignedUrl;
            
        } catch (StorageException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error generating presigned URL for link token: token={}", linkToken, e);
            throw new StorageException("Failed to generate presigned URL", e);
        }
    }
}
