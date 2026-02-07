-- Create pdf_documents table
CREATE TABLE pdf_documents (
    id UUID PRIMARY KEY,
    s3_key VARCHAR(512) NOT NULL,
    file_size BIGINT NOT NULL,
    page_count INTEGER,
    upload_timestamp TIMESTAMP NOT NULL,
    original_filename VARCHAR(255),
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_pdf_upload_timestamp ON pdf_documents(upload_timestamp);
CREATE INDEX idx_pdf_status ON pdf_documents(status);

-- Create redacted_pdfs table
CREATE TABLE redacted_pdfs (
    id UUID PRIMARY KEY,
    original_pdf_id UUID NOT NULL,
    s3_key VARCHAR(512) NOT NULL,
    file_size BIGINT NOT NULL,
    redaction_count INTEGER NOT NULL,
    processed_timestamp TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_original_pdf FOREIGN KEY (original_pdf_id) 
        REFERENCES pdf_documents(id) ON DELETE CASCADE
);

CREATE INDEX idx_redacted_original ON redacted_pdfs(original_pdf_id);

-- Create shareable_links table
CREATE TABLE shareable_links (
    link_token VARCHAR(255) PRIMARY KEY,
    redacted_pdf_id UUID NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    access_count BIGINT DEFAULT 0,
    last_accessed_at TIMESTAMP,
    CONSTRAINT fk_redacted_pdf FOREIGN KEY (redacted_pdf_id) 
        REFERENCES redacted_pdfs(id) ON DELETE CASCADE
);

CREATE INDEX idx_link_redacted_pdf ON shareable_links(redacted_pdf_id);
