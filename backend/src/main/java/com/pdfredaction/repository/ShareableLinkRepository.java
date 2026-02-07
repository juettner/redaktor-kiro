package com.pdfredaction.repository;

import com.pdfredaction.model.ShareableLink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ShareableLinkRepository extends JpaRepository<ShareableLink, String> {
    
    /**
     * Find shareable link by link token
     */
    Optional<ShareableLink> findByLinkToken(String linkToken);
    
    /**
     * Find all shareable links for a given redacted PDF
     */
    List<ShareableLink> findByRedactedPdfId(UUID redactedPdfId);
}
