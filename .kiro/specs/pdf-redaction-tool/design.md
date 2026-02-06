# Design Document: PDF Redaction Tool

## Overview

The PDF Redaction Tool is a full-stack web application that enables users to upload PDF documents, mark sensitive areas for redaction, and generate shareable links to permanently redacted versions. The system follows a clean architecture with clear separation between frontend (Next.js/TypeScript), backend (Spring Boot/Java), and storage (AWS S3/PostgreSQL).

The application emphasizes data privacy, security, and a professional user experience modeled after US government websites. All PDFs are encrypted at rest in S3, and the system provides persistent shareable links through a database-backed URL mapping system.

## Architecture

### High-Level Architecture

```mermaid
graph TB
    subgraph "Frontend - Next.js"
        UI[User Interface]
        PDFViewer[PDF Viewer Component]
        RedactionEditor[Redaction Editor]
        LinkDisplay[Link Display Component]
    end
    
    subgraph "Backend - Spring Boot"
        API[REST API Controller]
        UploadService[Upload Service]
        RedactionService[Redaction Service]
        LinkService[Link Generator Service]
        StorageService[Storage Service]
    end
    
    subgraph "Data Layer"
        DB[(PostgreSQL RDS)]
        S3[(AWS S3)]
    end
    
    UI --> API
    PDFViewer --> API
    RedactionEditor --> API
    LinkDisplay --> API
    
    API --> UploadService
    API --> RedactionService
    API --> LinkService
    
    UploadService --> StorageService
    RedactionService --> StorageService
    LinkService --> StorageService
    
    StorageService --> S3
    StorageService --> DB
    
    UploadService --> DB
    RedactionService --> DB
    LinkService --> DB
```

### Technology Stack

**Frontend:**
- Next.js (latest stable) with TypeScript
- React PDF library for PDF rendering
- Tailwind CSS for US government-style UI
- Cypress for E2E testing

**Backend:**
- Java (latest LTS) with Spring Boot
- Spring Data JPA for database access
- Apache PDFBox for PDF manipulation
- Spring Web for REST API
- Spock Framework (Groovy) for testing

**Infrastructure:**
- AWS S3 for PDF storage with server-side encryption
- Amazon RDS for PostgreSQL database
- AWS Elastic Beanstalk or ECS for deployment
- Amazon CloudFront for CDN (optional)

### Deployment Architecture

```mermaid
graph LR
    User[User Browser] --> CF[CloudFront CDN]
    CF --> NextJS[Next.js Frontend]
    NextJS --> ALB[Application Load Balancer]
    ALB --> EB[Elastic Beanstalk / ECS]
    EB --> RDS[(RDS PostgreSQL)]
    EB --> S3[(S3 Bucket)]
```

## Components and Interfaces

### Frontend Components

#### 1. PDF Upload Component
**Responsibility:** Handle file selection and upload initiation

**Interface:**
```typescript
interface UploadComponentProps {
  onUploadComplete: (pdfId: string) => void;
  onUploadError: (error: UploadError) => void;
}

interface UploadError {
  code: 'FILE_TYPE' | 'FILE_SIZE' | 'NETWORK' | 'SERVER';
  message: string;
}
```

**Behavior:**
- Validates file type (PDF only) before upload
- Validates file size (max 50MB) before upload
- Displays upload progress
- Calls backend `/api/pdfs/upload` endpoint with multipart form data

#### 2. PDF Viewer Component
**Responsibility:** Render PDF pages with zoom and navigation

**Interface:**
```typescript
interface PDFViewerProps {
  pdfUrl: string;
  currentPage: number;
  zoom: number; // 0.5 to 2.0
  onPageChange: (page: number) => void;
  onZoomChange: (zoom: number) => void;
}
```

**Behavior:**
- Renders PDF using react-pdf or pdf.js
- Supports page navigation (previous/next, jump to page)
- Supports zoom controls (50% to 200%)
- Maintains scroll position during zoom

#### 3. Redaction Editor Component
**Responsibility:** Allow users to mark redaction areas on PDF pages

**Interface:**
```typescript
interface RedactionEditorProps {
  pdfId: string;
  currentPage: number;
  onRedactionsChange: (redactions: RedactionArea[]) => void;
}

interface RedactionArea {
  page: number;
  x: number;      // top-left x coordinate (PDF units)
  y: number;      // top-left y coordinate (PDF units)
  width: number;  // width in PDF units
  height: number; // height in PDF units
}
```

**Behavior:**
- Overlays canvas on PDF viewer for drawing
- Captures mouse drag events to create rectangles
- Displays semi-transparent overlay for each redaction area
- Allows clicking existing areas to delete them
- Stores redaction areas in component state

#### 4. Redaction Submit Component
**Responsibility:** Submit redaction areas and display shareable link

**Interface:**
```typescript
interface RedactionSubmitProps {
  pdfId: string;
  redactions: RedactionArea[];
  onSubmitComplete: (shareableLink: string) => void;
  onSubmitError: (error: ProcessingError) => void;
}
```

**Behavior:**
- Calls backend `/api/pdfs/{id}/redact` endpoint with redaction areas
- Displays processing indicator
- Shows shareable link on completion
- Provides copy-to-clipboard functionality

### Backend Services

#### 1. Upload Service
**Responsibility:** Handle PDF file uploads and initial storage

**Interface:**
```java
public interface UploadService {
    UploadResult uploadPdf(MultipartFile file, String userId);
    PdfMetadata getPdfMetadata(String pdfId);
}

public class UploadResult {
    private String pdfId;
    private String s3Key;
    private long fileSize;
    private Instant uploadTimestamp;
}
```

**Behavior:**
- Validates file type and size
- Generates unique PDF ID (UUID)
- Uploads to S3 with server-side encryption
- Creates database record with metadata
- Returns PDF ID for frontend use

#### 2. Redaction Service
**Responsibility:** Process redaction areas and create redacted PDFs

**Interface:**
```java
public interface RedactionService {
    RedactionResult processRedactions(String pdfId, List<RedactionArea> redactions);
}

public class RedactionResult {
    private String redactedPdfId;
    private String s3Key;
    private Instant processedTimestamp;
}

public class RedactionArea {
    private int page;
    private float x;
    private float y;
    private float width;
    private float height;
}
```

**Behavior:**
- Retrieves original PDF from S3
- Uses Apache PDFBox to load PDF
- Draws solid black rectangles over specified areas
- Saves redacted PDF to S3 with new key
- Creates database record linking original and redacted PDFs
- Returns redacted PDF ID

**Implementation Notes:**
- PDFBox `PDPageContentStream.addRect()` and `fill()` for black rectangles
- Coordinate system conversion from web coordinates to PDF coordinates
- Ensure complete coverage of redaction areas (no gaps)

#### 3. Link Generator Service
**Responsibility:** Create and resolve shareable links

**Interface:**
```java
public interface LinkService {
    String generateShareableLink(String redactedPdfId);
    String resolveLinkToPdfId(String linkToken);
}
```

**Behavior:**
- Generates unique link token (UUID or short hash)
- Stores mapping in database (link_token -> redacted_pdf_id)
- Returns full URL with link token
- Resolves link tokens to S3 URLs for serving PDFs

#### 4. Storage Service
**Responsibility:** Manage S3 operations and database persistence

**Interface:**
```java
public interface StorageService {
    String uploadToS3(InputStream content, String fileName, String contentType);
    InputStream downloadFromS3(String s3Key);
    void savePdfMetadata(PdfMetadata metadata);
    PdfMetadata getPdfMetadata(String pdfId);
}
```

**Behavior:**
- Uses AWS SDK for Java to interact with S3
- Configures server-side encryption (SSE-S3 or SSE-KMS)
- Uses Spring Data JPA repositories for database operations
- Handles transactional consistency between S3 and database

### REST API Endpoints

#### POST /api/pdfs/upload
**Request:** Multipart form data with PDF file
**Response:**
```json
{
  "pdfId": "uuid",
  "uploadTimestamp": "ISO-8601 timestamp",
  "fileSize": 1234567
}
```

#### GET /api/pdfs/{id}
**Response:**
```json
{
  "pdfId": "uuid",
  "s3Url": "presigned S3 URL",
  "pageCount": 10,
  "fileSize": 1234567
}
```

#### POST /api/pdfs/{id}/redact
**Request:**
```json
{
  "redactions": [
    {
      "page": 1,
      "x": 100.0,
      "y": 200.0,
      "width": 150.0,
      "height": 50.0
    }
  ]
}
```
**Response:**
```json
{
  "redactedPdfId": "uuid",
  "shareableLink": "https://domain.com/share/abc123",
  "processedTimestamp": "ISO-8601 timestamp"
}
```

#### GET /share/{linkToken}
**Response:** Redirects to presigned S3 URL or serves PDF directly

## Data Models

### Database Schema

#### pdf_documents Table
```sql
CREATE TABLE pdf_documents (
    id UUID PRIMARY KEY,
    s3_key VARCHAR(512) NOT NULL,
    file_size BIGINT NOT NULL,
    page_count INTEGER,
    upload_timestamp TIMESTAMP NOT NULL,
    original_filename VARCHAR(255),
    status VARCHAR(50) NOT NULL, -- UPLOADED, PROCESSING, REDACTED, ERROR
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_pdf_upload_timestamp ON pdf_documents(upload_timestamp);
CREATE INDEX idx_pdf_status ON pdf_documents(status);
```

#### redacted_pdfs Table
```sql
CREATE TABLE redacted_pdfs (
    id UUID PRIMARY KEY,
    original_pdf_id UUID NOT NULL REFERENCES pdf_documents(id),
    s3_key VARCHAR(512) NOT NULL,
    file_size BIGINT NOT NULL,
    redaction_count INTEGER NOT NULL,
    processed_timestamp TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (original_pdf_id) REFERENCES pdf_documents(id) ON DELETE CASCADE
);

CREATE INDEX idx_redacted_original ON redacted_pdfs(original_pdf_id);
```

#### shareable_links Table
```sql
CREATE TABLE shareable_links (
    link_token VARCHAR(255) PRIMARY KEY,
    redacted_pdf_id UUID NOT NULL REFERENCES redacted_pdfs(id),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    access_count BIGINT DEFAULT 0,
    last_accessed_at TIMESTAMP,
    FOREIGN KEY (redacted_pdf_id) REFERENCES redacted_pdfs(id) ON DELETE CASCADE
);

CREATE INDEX idx_link_redacted_pdf ON shareable_links(redacted_pdf_id);
```

### JPA Entity Models

```java
@Entity
@Table(name = "pdf_documents")
public class PdfDocument {
    @Id
    private UUID id;
    
    @Column(nullable = false)
    private String s3Key;
    
    @Column(nullable = false)
    private Long fileSize;
    
    private Integer pageCount;
    
    @Column(nullable = false)
    private Instant uploadTimestamp;
    
    private String originalFilename;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PdfStatus status;
    
    @CreatedDate
    private Instant createdAt;
    
    @LastModifiedDate
    private Instant updatedAt;
}

@Entity
@Table(name = "redacted_pdfs")
public class RedactedPdf {
    @Id
    private UUID id;
    
    @ManyToOne
    @JoinColumn(name = "original_pdf_id", nullable = false)
    private PdfDocument originalPdf;
    
    @Column(nullable = false)
    private String s3Key;
    
    @Column(nullable = false)
    private Long fileSize;
    
    @Column(nullable = false)
    private Integer redactionCount;
    
    @Column(nullable = false)
    private Instant processedTimestamp;
    
    @CreatedDate
    private Instant createdAt;
}

@Entity
@Table(name = "shareable_links")
public class ShareableLink {
    @Id
    private String linkToken;
    
    @ManyToOne
    @JoinColumn(name = "redacted_pdf_id", nullable = false)
    private RedactedPdf redactedPdf;
    
    @CreatedDate
    private Instant createdAt;
    
    private Long accessCount = 0L;
    
    private Instant lastAccessedAt;
}
```

### S3 Storage Structure

```
bucket-name/
├── originals/
│   └── {uuid}.pdf          # Original uploaded PDFs
└── redacted/
    └── {uuid}.pdf          # Redacted PDFs
```

**S3 Configuration:**
- Server-side encryption enabled (SSE-S3 or SSE-KMS)
- Versioning enabled for data durability
- Lifecycle policy for archiving old files (optional)
- CORS configuration for frontend access


## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Property 1: Valid PDF Upload and Storage
*For any* valid PDF file, uploading it should result in the file being stored in S3 with a corresponding database record containing upload timestamp, file size, and S3 key.

**Validates: Requirements 1.1, 6.1, 6.4, 7.1**

### Property 2: Invalid File Type Rejection
*For any* non-PDF file, attempting to upload it should result in rejection with an appropriate error code.

**Validates: Requirements 1.2**

### Property 3: PDF Viewer Page Navigation Preservation
*For any* PDF and any zoom level, changing the zoom should not change the current page number.

**Validates: Requirements 2.4**

### Property 4: Redaction Area Creation from Drag Events
*For any* valid drag event (with start and end coordinates), the Redaction Editor should create a redaction area with correct x, y, width, and height values.

**Validates: Requirements 3.1**

### Property 5: Redaction Area Deletion
*For any* existing redaction area, clicking on it should remove it from the redaction list.

**Validates: Requirements 3.3**

### Property 6: Redaction Area Persistence Across Navigation
*For any* set of redaction areas created across multiple pages, navigating between pages should preserve all redaction areas without loss.

**Validates: Requirements 3.4**

### Property 7: Redaction Areas on All Pages
*For any* page number in a PDF, the Redaction Editor should allow creating redaction areas on that page.

**Validates: Requirements 3.5**

### Property 8: Redaction Processing Creates New PDF
*For any* PDF with any set of redaction areas, processing the redactions should create a new PDF stored in S3 with a unique identifier and a database record linking it to the original.

**Validates: Requirements 4.1, 4.2, 6.2**

### Property 9: Redaction Area Complete Obscuration
*For any* redaction area on a PDF page, all pixels within that area in the redacted PDF should be solid black (RGB 0,0,0).

**Validates: Requirements 4.3**

### Property 10: Original PDF Preservation on Failure
*For any* redaction processing failure, the original PDF in S3 and its database record should remain unchanged.

**Validates: Requirements 4.4**

### Property 11: Unique Shareable Link Generation
*For any* set of redacted PDFs, all generated shareable links should have unique link tokens.

**Validates: Requirements 5.1, 6.2**

### Property 12: Shareable Link Resolution Round Trip
*For any* redacted PDF, generating a shareable link, storing it in the database, and then resolving the link should return the correct redacted PDF S3 key.

**Validates: Requirements 5.2, 7.3, 7.4**

### Property 13: S3 Server-Side Encryption
*For any* PDF uploaded to S3, the object metadata should indicate server-side encryption is enabled.

**Validates: Requirements 6.3**

### Property 14: Database and S3 Referential Integrity
*For any* PDF document record in the database, the referenced S3 key should correspond to an existing S3 object.

**Validates: Requirements 6.5**

### Property 15: Original-Redacted PDF Relationship
*For any* redacted PDF, the database should contain a foreign key relationship to the original PDF.

**Validates: Requirements 7.2**

### Property 16: PDF Query by Date and Status
*For any* set of PDFs with various upload dates and statuses, querying by a specific date range and status should return only PDFs matching those criteria.

**Validates: Requirements 7.5**

### Property 17: WCAG Color Contrast Compliance
*For any* text element in the UI, the color contrast ratio between text and background should meet or exceed WCAG 2.1 AA standards (4.5:1 for normal text, 3:1 for large text).

**Validates: Requirements 8.4**

### Property 18: Privacy Messaging Compliance Avoidance
*For any* privacy-related messaging in the UI, the text should not contain specific compliance claims (e.g., "HIPAA compliant", "GDPR certified").

**Validates: Requirements 9.5**

### Property 19: Error Type Categorization
*For any* error that occurs, the system should categorize it correctly as either a network error, validation error, processing error, or storage error with distinct error codes.

**Validates: Requirements 10.2**

### Property 20: Error Logging
*For any* error that occurs, the system should create a log entry containing timestamp, error type, error message, and relevant context.

**Validates: Requirements 10.4**

### Property 21: Error Message Sanitization
*For any* user-facing error message, the text should not contain internal system details such as stack traces, SQL queries, file paths, or environment variables.

**Validates: Requirements 10.5**

## Error Handling

### Frontend Error Handling

**Upload Errors:**
- File type validation errors: Display "Please select a PDF file" with file type icon
- File size errors: Display "File size exceeds 50MB limit. Please select a smaller file"
- Network errors: Display "Upload failed due to network issues. Please try again" with retry button
- Server errors: Display "Upload failed. Please try again later"

**Redaction Processing Errors:**
- Processing timeout: Display "Redaction is taking longer than expected. Please try again"
- Server errors: Display "Redaction failed. Your original PDF is safe. Please try again"
- Invalid redaction areas: Display "Invalid redaction areas detected. Please redraw your redactions"

**Link Access Errors:**
- Invalid link token: Display "This link is invalid or has expired"
- PDF not found: Display "The requested PDF could not be found"

**Error Handling Strategy:**
- All errors include actionable guidance
- Network errors are retryable
- Processing errors preserve original data
- Error messages never expose internal details

### Backend Error Handling

**Upload Service Errors:**
```java
public class UploadException extends RuntimeException {
    private final ErrorCode errorCode;
    
    public enum ErrorCode {
        INVALID_FILE_TYPE,
        FILE_TOO_LARGE,
        S3_UPLOAD_FAILED,
        DATABASE_ERROR
    }
}
```

**Redaction Service Errors:**
```java
public class RedactionException extends RuntimeException {
    private final ErrorCode errorCode;
    
    public enum ErrorCode {
        PDF_NOT_FOUND,
        INVALID_REDACTION_AREAS,
        PDF_PROCESSING_FAILED,
        S3_STORAGE_FAILED
    }
}
```

**Error Handling Principles:**
- Use custom exceptions with error codes
- Log all errors with full context (stack trace, request ID, user ID)
- Return appropriate HTTP status codes (400 for validation, 500 for server errors)
- Never expose internal details in API responses
- Implement retry logic for transient S3 failures
- Use database transactions to maintain consistency

**Logging Strategy:**
- Use SLF4J with Logback
- Log levels: ERROR for failures, WARN for retries, INFO for operations, DEBUG for details
- Include correlation IDs for request tracing
- Log structured data (JSON format) for easy parsing
- Sanitize sensitive data (file contents, user data) from logs

## Testing Strategy

### Backend Testing with Spock Framework

**Unit Tests:**
- Test specific examples and edge cases
- Test error conditions and validation logic
- Test individual service methods in isolation
- Use Spock's given-when-then syntax for clarity

**Property-Based Tests:**
- Implement using Spock with custom generators or integrate with QuickTheories/jqwik
- Each property test should run minimum 100 iterations
- Tag each test with feature name and property number
- Example tag format: `@Tag("Feature: pdf-redaction-tool, Property 1: Valid PDF Upload and Storage")`

**Integration Tests:**
- Test REST API endpoints with MockMvc
- Test database operations with test containers (PostgreSQL)
- Test S3 operations with LocalStack or S3Mock
- Test end-to-end flows from upload to link generation

**Test Configuration:**
```groovy
// Example Spock property test structure
@Tag("Feature: pdf-redaction-tool, Property 1")
def "valid PDF upload results in S3 storage and database record"() {
    given: "a random valid PDF file"
    def pdf = generateRandomValidPdf()
    
    when: "the PDF is uploaded"
    def result = uploadService.uploadPdf(pdf, "test-user")
    
    then: "the PDF exists in S3"
    s3Client.doesObjectExist(bucket, result.s3Key)
    
    and: "a database record exists with correct metadata"
    def metadata = pdfRepository.findById(result.pdfId).get()
    metadata.s3Key == result.s3Key
    metadata.fileSize == pdf.size()
    metadata.uploadTimestamp != null
    
    where:
    // Run 100 iterations with different random PDFs
    iteration << (1..100)
}
```

**Property Test Implementation Notes:**
- Use jqwik for Java property-based testing (integrates with JUnit 5)
- Create custom generators for PDFs, redaction areas, and coordinates
- Ensure generators produce valid and edge-case inputs
- Each property from the design should map to exactly one property test

### Frontend Testing with Cypress

**E2E Tests:**
- Test complete user flows (upload → redact → share)
- Test error scenarios (invalid files, network failures)
- Test UI interactions (drag to create redaction areas, zoom, navigation)
- Test accessibility (keyboard navigation, screen reader support)

**Component Tests (Optional):**
- Test individual React components in isolation
- Test PDF viewer rendering
- Test redaction editor interactions

**Cypress Test Examples:**
```typescript
describe('PDF Redaction Flow', () => {
  it('allows user to upload, redact, and generate shareable link', () => {
    // Upload PDF
    cy.visit('/');
    cy.get('input[type="file"]').selectFile('test.pdf');
    cy.contains('Upload successful').should('be.visible');
    
    // Create redaction area
    cy.get('.pdf-viewer').trigger('mousedown', { x: 100, y: 100 });
    cy.get('.pdf-viewer').trigger('mousemove', { x: 250, y: 150 });
    cy.get('.pdf-viewer').trigger('mouseup');
    cy.get('.redaction-overlay').should('have.length', 1);
    
    // Submit redaction
    cy.contains('Apply Redactions').click();
    cy.contains('Processing...').should('be.visible');
    
    // Verify shareable link
    cy.get('.shareable-link').should('contain', 'https://');
    cy.get('.copy-button').click();
    cy.contains('Link copied').should('be.visible');
  });
  
  it('rejects non-PDF files', () => {
    cy.visit('/');
    cy.get('input[type="file"]').selectFile('test.txt');
    cy.contains('Please select a PDF file').should('be.visible');
  });
});
```

**Testing Coverage Goals:**
- Backend: 80%+ code coverage with focus on service layer
- Frontend: E2E tests for all critical user flows
- Property tests for all 21 correctness properties
- Integration tests for all API endpoints

### Test Data Management

**Backend Test Data:**
- Use test fixtures for sample PDFs (small, multi-page, large)
- Generate random test data for property tests
- Use test containers for isolated database testing
- Mock S3 operations with LocalStack for integration tests

**Frontend Test Data:**
- Use Cypress fixtures for sample PDFs
- Mock API responses for unit/component tests
- Use real API for E2E tests (with test environment)

## Security Considerations

### Data Security

**Encryption:**
- S3 server-side encryption (SSE-S3 or SSE-KMS) for all PDFs
- HTTPS/TLS for all data in transit
- Database encryption at rest (RDS encryption)

**Access Control:**
- S3 bucket policies restricting access to application IAM role only
- Presigned URLs with short expiration (15 minutes) for PDF access
- No public S3 bucket access
- Database credentials stored in AWS Secrets Manager

**Data Privacy:**
- No logging of PDF contents
- Minimal metadata collection (no user PII unless required)
- Clear data retention policies
- Shareable links do not expose internal IDs

### Application Security

**Input Validation:**
- File type validation (magic number checking, not just extension)
- File size limits enforced at multiple layers
- Coordinate validation for redaction areas
- SQL injection prevention via parameterized queries (JPA)

**API Security:**
- Rate limiting on upload endpoints
- Request size limits
- CORS configuration for frontend domain only
- CSRF protection for state-changing operations

**Error Handling Security:**
- No stack traces in API responses
- Generic error messages for security-sensitive failures
- Detailed logging server-side only
- No exposure of internal paths or configuration

## Performance Considerations

**Upload Performance:**
- Direct browser-to-S3 upload with presigned URLs (optional optimization)
- Chunked upload for large files
- Progress tracking for user feedback

**Redaction Performance:**
- Asynchronous processing for large PDFs
- Processing timeout of 30 seconds
- Queue-based architecture for scaling (optional: SQS + Lambda)

**Link Access Performance:**
- Database indexing on link_token for fast lookups
- CloudFront CDN for serving redacted PDFs (optional)
- S3 presigned URLs with caching headers

**Scalability:**
- Stateless backend for horizontal scaling
- Database connection pooling
- S3 for unlimited storage scaling
- Consider Lambda for serverless redaction processing

## Deployment Architecture

### AWS Infrastructure

**Compute:**
- Option 1: AWS Elastic Beanstalk (Java platform)
  - Auto-scaling based on CPU/memory
  - Load balancer included
  - Easy deployment with EB CLI
  
- Option 2: ECS with Fargate
  - Containerized deployment
  - More control over infrastructure
  - Better for microservices evolution

**Database:**
- Amazon RDS for PostgreSQL
- Multi-AZ deployment for high availability
- Automated backups enabled
- Instance size: db.t3.medium (adjustable)

**Storage:**
- S3 bucket with versioning enabled
- Lifecycle policies for archiving old PDFs (optional)
- CloudFront distribution for CDN (optional)

**Networking:**
- VPC with public and private subnets
- Application in private subnet
- RDS in private subnet
- NAT Gateway for outbound internet access
- Application Load Balancer in public subnet

### CI/CD Pipeline

**Build:**
- Maven/Gradle for backend build
- npm/yarn for frontend build
- Docker image creation (if using ECS)

**Test:**
- Run Spock tests in CI
- Run Cypress E2E tests against staging
- Code coverage reporting

**Deploy:**
- Staging environment for testing
- Production deployment with blue-green or rolling updates
- Automated rollback on health check failures

### Monitoring and Observability

**Logging:**
- CloudWatch Logs for application logs
- Structured logging (JSON format)
- Log retention policies

**Metrics:**
- CloudWatch metrics for application performance
- Custom metrics: upload count, redaction processing time, error rates
- S3 metrics: storage size, request count

**Alerting:**
- CloudWatch Alarms for error rates, latency, resource utilization
- SNS notifications for critical alerts

**Tracing:**
- AWS X-Ray for distributed tracing (optional)
- Request correlation IDs for debugging

## UI/UX Design Guidelines

### Visual Design

**Color Palette (US Government Style):**
- Primary: #112e51 (dark blue)
- Secondary: #0071bc (medium blue)
- Accent: #e31c3d (red for errors/warnings)
- Background: #f1f1f1 (light gray)
- Text: #212121 (near black)
- Success: #2e8540 (green)

**Typography:**
- Font family: "Source Sans Pro", "Helvetica Neue", Helvetica, Arial, sans-serif
- Headings: 600 weight
- Body: 400 weight
- Font sizes: 16px base, 1.5 line height

**Layout:**
- Clean, spacious layout with ample whitespace
- Maximum content width: 1200px
- Responsive design for mobile, tablet, desktop
- Accessible focus indicators
- High contrast mode support

### User Flow

1. **Landing Page:**
   - Clear headline: "Securely Redact PDF Documents"
   - Privacy assurance messaging
   - Upload button prominently displayed
   - Simple instructions

2. **Upload Page:**
   - Drag-and-drop upload area
   - File selection button
   - File type and size requirements displayed
   - Upload progress indicator

3. **Redaction Editor:**
   - PDF viewer with zoom controls
   - Page navigation (previous/next, page number)
   - Clear instructions: "Click and drag to mark areas for redaction"
   - Redaction area counter
   - "Apply Redactions" button (disabled until at least one area created)
   - "Cancel" button to return to upload

4. **Processing Page:**
   - Loading spinner
   - "Processing your redactions..." message
   - Estimated time remaining (optional)

5. **Completion Page:**
   - Success message: "Your PDF has been redacted"
   - Shareable link displayed prominently
   - Copy to clipboard button
   - Download redacted PDF button (optional)
   - "Redact Another PDF" button

### Accessibility

- WCAG 2.1 AA compliance
- Keyboard navigation support
- Screen reader friendly labels
- Focus management for modals and dynamic content
- Alt text for all images
- Semantic HTML structure
- Skip navigation links

### Privacy Messaging Examples

**Upload Page:**
> "Your documents are encrypted during upload and storage. We use industry-standard security practices to protect your data."

**Processing Page:**
> "Your redactions are being applied. Original and redacted files are stored securely with encryption."

**Completion Page:**
> "Your redacted PDF is ready. The shareable link provides access to the redacted version only. Your original file remains secure."

**Footer:**
> "Data Security: All files are encrypted at rest and in transit. We do not access or analyze your document contents."

Note: Avoid specific compliance claims (HIPAA, GDPR, etc.) unless actual compliance certification is obtained.
