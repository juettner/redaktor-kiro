# Implementation Plan: PDF Redaction Tool

## Overview

This implementation plan breaks down the PDF Redaction Tool into discrete coding tasks. The approach follows a bottom-up strategy: starting with infrastructure and data models, then building core services, followed by API endpoints, and finally the frontend UI. Each task builds incrementally, with testing integrated throughout to validate functionality early.

## Tasks

- [ ] 1. Set up project structure and dependencies
  - Create Spring Boot backend project with Maven/Gradle
  - Configure PostgreSQL database connection
  - Add dependencies: Spring Web, Spring Data JPA, AWS SDK for Java, Apache PDFBox
  - Create Next.js frontend project with TypeScript
  - Configure AWS S3 bucket and RDS PostgreSQL instance
  - Set up environment configuration files
  - _Requirements: All (foundational)_

- [ ] 2. Implement database schema and JPA entities
  - [ ] 2.1 Create database migration scripts for pdf_documents, redacted_pdfs, and shareable_links tables
    - Write SQL DDL with proper indexes and foreign keys
    - _Requirements: 6.4, 6.5, 7.1, 7.2, 7.3_
  
  - [ ] 2.2 Implement JPA entity classes (PdfDocument, RedactedPdf, ShareableLink)
    - Create entities with proper annotations and relationships
    - _Requirements: 6.4, 6.5, 7.1, 7.2, 7.3_
  
  - [ ] 2.3 Create Spring Data JPA repositories
    - Implement repository interfaces with custom query methods
    - _Requirements: 7.5_
  
  - [ ] 2.4 Write property test for database referential integrity
    - **Property 14: Database and S3 Referential Integrity**
    - **Validates: Requirements 6.5**
  
  - [ ] 2.5 Write property test for PDF querying by date and status
    - **Property 16: PDF Query by Date and Status**
    - **Validates: Requirements 7.5**

- [ ] 3. Implement Storage Service for S3 operations
  - [ ] 3.1 Create StorageService interface and implementation
    - Implement uploadToS3, downloadFromS3, and metadata persistence methods
    - Configure S3 client with server-side encryption
    - _Requirements: 6.1, 6.2, 6.3, 6.4_
  
  - [ ] 3.2 Write property test for S3 server-side encryption
    - **Property 13: S3 Server-Side Encryption**
    - **Validates: Requirements 6.3**
  
  - [ ] 3.3 Write unit tests for S3 error handling
    - Test network failures, permission errors, bucket not found
    - _Requirements: 10.2, 10.4_

- [ ] 4. Implement Upload Service
  - [ ] 4.1 Create UploadService with file validation and S3 upload
    - Implement file type validation (magic number checking)
    - Implement file size validation (50MB limit)
    - Generate unique PDF IDs and upload to S3
    - Create database records with metadata
    - _Requirements: 1.1, 1.2, 1.3, 6.1, 7.1_
  
  - [ ] 4.2 Write property test for valid PDF upload and storage
    - **Property 1: Valid PDF Upload and Storage**
    - **Validates: Requirements 1.1, 6.1, 6.4, 7.1**
  
  - [ ] 4.3 Write property test for invalid file type rejection
    - **Property 2: Invalid File Type Rejection**
    - **Validates: Requirements 1.2**
  
  - [ ] 4.4 Write edge case test for 50MB file size limit
    - Test files at 49MB, 50MB, and 51MB
    - _Requirements: 1.3_

- [ ] 5. Implement Redaction Service
  - [ ] 5.1 Create RedactionService with Apache PDFBox integration
    - Implement PDF loading from S3
    - Implement redaction area processing (draw black rectangles)
    - Handle coordinate system conversion
    - Save redacted PDF to S3
    - Create database record linking original and redacted PDFs
    - _Requirements: 4.1, 4.2, 4.3, 7.2_
  
  - [ ] 5.2 Write property test for redaction processing and storage
    - **Property 8: Redaction Processing Creates New PDF**
    - **Validates: Requirements 4.1, 4.2, 6.2**
  
  - [ ] 5.3 Write property test for complete redaction obscuration
    - **Property 9: Redaction Area Complete Obscuration**
    - **Validates: Requirements 4.3**
  
  - [ ] 5.4 Write property test for original PDF preservation on failure
    - **Property 10: Original PDF Preservation on Failure**
    - **Validates: Requirements 4.4**
  
  - [ ] 5.5 Write unit tests for coordinate conversion and edge cases
    - Test boundary conditions, overlapping areas, invalid coordinates
    - _Requirements: 4.1, 4.3_

- [ ] 6. Implement Link Generator Service
  - [ ] 6.1 Create LinkService for shareable link generation and resolution
    - Generate unique link tokens (UUID)
    - Store link mappings in database
    - Resolve link tokens to S3 presigned URLs
    - _Requirements: 5.1, 5.2, 7.3, 7.4_
  
  - [ ] 6.2 Write property test for unique link generation
    - **Property 11: Unique Shareable Link Generation**
    - **Validates: Requirements 5.1, 6.2**
  
  - [ ] 6.3 Write property test for link resolution round trip
    - **Property 12: Shareable Link Resolution Round Trip**
    - **Validates: Requirements 5.2, 7.3, 7.4**

- [ ] 7. Checkpoint - Ensure all backend service tests pass
  - Run all Spock tests
  - Verify S3 and database integration
  - Ask the user if questions arise

- [ ] 8. Implement REST API controllers
  - [ ] 8.1 Create PdfController with upload endpoint
    - POST /api/pdfs/upload - handle multipart file upload
    - GET /api/pdfs/{id} - return PDF metadata and presigned URL
    - Implement request validation and error handling
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5_
  
  - [ ] 8.2 Create RedactionController with redaction endpoint
    - POST /api/pdfs/{id}/redact - accept redaction areas and process
    - Implement async processing for large PDFs (optional)
    - Return shareable link on completion
    - _Requirements: 4.1, 4.2, 4.4, 5.1_
  
  - [ ] 8.3 Create ShareController for link resolution
    - GET /share/{linkToken} - resolve and redirect to presigned S3 URL
    - Track access count and last accessed timestamp
    - _Requirements: 5.2, 7.4_
  
  - [ ] 8.4 Write integration tests for all API endpoints
    - Test with MockMvc and test containers
    - Test error scenarios and validation
    - _Requirements: All API-related requirements_

- [ ] 9. Implement error handling and logging
  - [ ] 9.1 Create custom exception classes with error codes
    - UploadException, RedactionException, LinkNotFoundException
    - Implement global exception handler with @ControllerAdvice
    - _Requirements: 10.1, 10.2, 10.3_
  
  - [ ] 9.2 Configure logging with SLF4J and Logback
    - Set up structured logging (JSON format)
    - Implement correlation IDs for request tracing
    - Configure log levels and sanitization
    - _Requirements: 10.4_
  
  - [ ] 9.3 Write property test for error type categorization
    - **Property 19: Error Type Categorization**
    - **Validates: Requirements 10.2**
  
  - [ ] 9.4 Write property test for error logging
    - **Property 20: Error Logging**
    - **Validates: Requirements 10.4**
  
  - [ ] 9.5 Write property test for error message sanitization
    - **Property 21: Error Message Sanitization**
    - **Validates: Requirements 10.5**

- [ ] 10. Checkpoint - Ensure all backend tests pass
  - Run full backend test suite
  - Verify API endpoints with manual testing
  - Ask the user if questions arise

- [ ] 11. Set up Next.js frontend project structure
  - Create pages: index (upload), editor, completion
  - Set up TypeScript configuration
  - Install dependencies: react-pdf or pdf.js, Tailwind CSS
  - Configure API client for backend communication
  - _Requirements: 8.1, 8.2_

- [ ] 12. Implement PDF Upload component
  - [ ] 12.1 Create upload UI with drag-and-drop and file selection
    - Implement file type and size validation on client side
    - Display upload progress indicator
    - Handle upload errors with user-friendly messages
    - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5_
  
  - [ ] 12.2 Implement API integration for file upload
    - Call POST /api/pdfs/upload with multipart form data
    - Handle success and error responses
    - Navigate to editor on successful upload
    - _Requirements: 1.1, 1.4_

- [ ] 13. Implement PDF Viewer component
  - [ ] 13.1 Create PDF rendering with react-pdf or pdf.js
    - Display PDF pages at readable resolution
    - Implement page navigation controls (previous/next, page number input)
    - _Requirements: 2.1, 2.2, 2.3_
  
  - [ ] 13.2 Implement zoom controls
    - Add zoom in/out buttons and zoom percentage display
    - Constrain zoom to 50%-200% range
    - Maintain page position during zoom
    - _Requirements: 2.4, 2.5_
  
  - [ ] 13.3 Write property test for zoom preserving page number
    - **Property 3: PDF Viewer Page Navigation Preservation**
    - **Validates: Requirements 2.4**

- [ ] 14. Implement Redaction Editor component
  - [ ] 14.1 Create canvas overlay for drawing redaction areas
    - Capture mouse drag events to create rectangles
    - Display semi-transparent overlays for redaction areas
    - Store redaction areas in component state
    - _Requirements: 3.1, 3.2_
  
  - [ ] 14.2 Implement redaction area management
    - Allow clicking areas to delete them
    - Preserve redaction areas across page navigation
    - Support creating areas on any page
    - Display redaction area counter
    - _Requirements: 3.3, 3.4, 3.5_
  
  - [ ] 14.3 Write property test for redaction area creation
    - **Property 4: Redaction Area Creation from Drag Events**
    - **Validates: Requirements 3.1**
  
  - [ ] 14.4 Write property test for redaction area deletion
    - **Property 5: Redaction Area Deletion**
    - **Validates: Requirements 3.3**
  
  - [ ] 14.5 Write property test for redaction persistence across navigation
    - **Property 6: Redaction Area Persistence Across Navigation**
    - **Validates: Requirements 3.4**
  
  - [ ] 14.6 Write property test for redaction on all pages
    - **Property 7: Redaction Areas on All Pages**
    - **Validates: Requirements 3.5**

- [ ] 15. Implement Redaction Submit component
  - [ ] 15.1 Create submit button and processing UI
    - Disable submit until at least one redaction area exists
    - Display processing indicator during redaction
    - Handle processing errors with retry option
    - _Requirements: 4.1, 4.4_
  
  - [ ] 15.2 Implement API integration for redaction processing
    - Call POST /api/pdfs/{id}/redact with redaction areas
    - Convert canvas coordinates to PDF coordinates
    - Navigate to completion page on success
    - _Requirements: 4.1, 4.2_

- [ ] 16. Implement Completion page with shareable link
  - [ ] 16.1 Create completion UI displaying shareable link
    - Display success message and shareable link prominently
    - Implement copy-to-clipboard functionality
    - Add "Redact Another PDF" button
    - _Requirements: 5.1, 5.4, 5.5_
  
  - [ ] 16.2 Write example test for clipboard copy functionality
    - Test that clicking copy button copies link to clipboard
    - _Requirements: 5.5_

- [ ] 17. Implement UI styling with US government design
  - [ ] 17.1 Apply color scheme and typography
    - Use specified color palette (dark blue, medium blue, red, gray)
    - Apply Source Sans Pro font family
    - Implement responsive layout with max-width 1200px
    - _Requirements: 8.1, 8.2_
  
  - [ ] 17.2 Implement accessibility features
    - Ensure WCAG 2.1 AA color contrast compliance
    - Add keyboard navigation support
    - Implement focus indicators and screen reader labels
    - Add skip navigation links
    - _Requirements: 8.4_
  
  - [ ] 17.3 Write property test for WCAG color contrast
    - **Property 17: WCAG Color Contrast Compliance**
    - **Validates: Requirements 8.4**

- [ ] 18. Implement privacy messaging
  - [ ] 18.1 Add privacy assurance text to upload page
    - Display encryption and security messaging
    - Add data retention policy information
    - Ensure no specific compliance claims (HIPAA, GDPR)
    - _Requirements: 9.1, 9.2, 9.3, 9.4, 9.5_
  
  - [ ] 18.2 Add privacy messaging to footer
    - Display data security statement
    - _Requirements: 9.1, 9.2_
  
  - [ ] 18.3 Write property test for compliance claim avoidance
    - **Property 18: Privacy Messaging Compliance Avoidance**
    - **Validates: Requirements 9.5**

- [ ] 19. Implement frontend error handling
  - [ ] 19.1 Create error display components
    - Implement user-friendly error messages for all error types
    - Add retry buttons for network errors
    - Display loading indicators during operations
    - _Requirements: 1.5, 4.4, 8.3, 10.1, 10.2_
  
  - [ ] 19.2 Write example tests for error message display
    - Test upload errors, processing errors, network errors
    - _Requirements: 1.5, 10.1, 10.2_

- [ ] 20. Checkpoint - Ensure frontend builds and runs
  - Run Next.js development server
  - Verify all pages render correctly
  - Test basic navigation flow
  - Ask the user if questions arise

- [ ] 21. Write Cypress E2E tests
  - [ ] 21.1 Write E2E test for complete redaction flow
    - Test upload → redact → share flow
    - Verify shareable link generation
    - _Requirements: 1.1, 3.1, 4.1, 5.1_
  
  - [ ] 21.2 Write E2E test for file validation errors
    - Test non-PDF file rejection
    - Test file size limit
    - _Requirements: 1.2, 1.3_
  
  - [ ] 21.3 Write E2E test for redaction area interactions
    - Test creating, viewing, and deleting redaction areas
    - Test multi-page redaction
    - _Requirements: 3.1, 3.3, 3.4, 3.5_
  
  - [ ] 21.4 Write E2E test for accessibility
    - Test keyboard navigation
    - Test focus management
    - Verify ARIA labels
    - _Requirements: 8.4_

- [ ] 22. Configure AWS deployment
  - [ ] 22.1 Set up AWS infrastructure
    - Configure S3 bucket with encryption and CORS
    - Set up RDS PostgreSQL instance
    - Configure Elastic Beanstalk or ECS environment
    - Set up IAM roles and policies
    - _Requirements: 6.1, 6.3_
  
  - [ ] 22.2 Configure environment variables and secrets
    - Store database credentials in AWS Secrets Manager
    - Configure S3 bucket names and regions
    - Set up application properties for production
    - _Requirements: 6.1, 6.4_
  
  - [ ] 22.3 Deploy backend and frontend
    - Build and deploy Spring Boot application
    - Build and deploy Next.js application
    - Configure load balancer and health checks
    - _Requirements: All (deployment)_

- [ ] 23. Final checkpoint - End-to-end testing
  - Test complete user flow in deployed environment
  - Verify S3 storage and database persistence
  - Test shareable link access
  - Verify error handling and logging
  - Ensure all tests pass
  - Ask the user if questions arise

## Notes

- All tasks are required for comprehensive implementation
- Each task references specific requirements for traceability
- Property tests validate universal correctness properties (21 properties total)
- Unit tests validate specific examples and edge cases
- Integration tests validate API endpoints and database operations
- E2E tests validate complete user flows
- Checkpoints ensure incremental validation throughout development
