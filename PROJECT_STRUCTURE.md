# PDF Redaction Tool - Project Structure

## Overview

This document describes the complete project structure for the PDF Redaction Tool.

## Directory Structure

```
pdf-redaction-tool/
├── backend/                          # Spring Boot backend application
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/pdfredaction/
│   │   │   │       ├── PdfRedactionApplication.java    # Main application class
│   │   │   │       ├── config/                         # Configuration classes
│   │   │   │       │   └── AwsConfig.java             # AWS S3 configuration
│   │   │   │       ├── controller/                     # REST API controllers (to be created)
│   │   │   │       ├── service/                        # Business logic services (to be created)
│   │   │   │       ├── repository/                     # JPA repositories (to be created)
│   │   │   │       ├── model/                          # JPA entities (to be created)
│   │   │   │       └── exception/                      # Custom exceptions (to be created)
│   │   │   └── resources/
│   │   │       ├── application.yml                     # Main configuration
│   │   │       ├── application-test.yml                # Test configuration
│   │   │       └── db/
│   │   │           └── migration/
│   │   │               └── V1__initial_schema.sql      # Database schema
│   │   └── test/
│   │       └── groovy/
│   │           └── com/pdfredaction/
│   │               └── PdfRedactionApplicationSpec.groovy  # Basic test
│   ├── pom.xml                                         # Maven dependencies
│   ├── .env.example                                    # Environment variables template
│   └── .gitignore                                      # Git ignore rules
│
├── frontend/                         # Next.js frontend application
│   ├── src/
│   │   ├── app/
│   │   │   ├── layout.tsx                             # Root layout
│   │   │   ├── page.tsx                               # Home page
│   │   │   └── globals.css                            # Global styles
│   │   ├── components/                                # React components (to be created)
│   │   └── lib/
│   │       └── api.ts                                 # API client configuration
│   ├── cypress/
│   │   ├── e2e/
│   │   │   ├── upload.cy.ts                           # Upload page E2E tests (18 scenarios)
│   │   │   ├── pdf-viewer.cy.ts                       # PDF Viewer E2E tests (15 scenarios)
│   │   │   ├── redaction-editor.cy.ts                 # Redaction Editor E2E tests (20 scenarios)
│   │   │   ├── completion.cy.ts                       # Completion page E2E tests (18 scenarios)
│   │   │   └── complete-redaction-flow.cy.ts          # Complete workflow E2E tests (5 scenarios)
│   │   └── support/
│   │       ├── e2e.ts                                 # Cypress E2E setup
│   │       └── commands.ts                            # Custom Cypress commands
│   ├── package.json                                   # NPM dependencies
│   ├── tsconfig.json                                  # TypeScript configuration
│   ├── next.config.js                                 # Next.js configuration
│   ├── tailwind.config.ts                             # Tailwind CSS configuration
│   ├── postcss.config.js                              # PostCSS configuration
│   ├── cypress.config.ts                              # Cypress configuration
│   ├── .env.example                                   # Environment variables template
│   ├── .env.local                                     # Local environment variables
│   └── .gitignore                                     # Git ignore rules
│
├── .kiro/                            # Kiro specification files
│   └── specs/
│       └── pdf-redaction-tool/
│           ├── requirements.md                        # Requirements document
│           ├── design.md                              # Design document
│           └── tasks.md                               # Implementation tasks
│
├── docker-compose.yml                # Local PostgreSQL setup
├── README.md                         # Project documentation
├── AWS_SETUP.md                      # AWS infrastructure guide
└── PROJECT_STRUCTURE.md              # This file
```

## Backend Structure Details

### Configuration (`config/`)
- **AwsConfig.java**: Configures AWS S3 client with credentials and region

### Controllers (`controller/`) - To Be Created
- **PdfController**: Handles PDF upload and retrieval endpoints
- **RedactionController**: Handles redaction processing endpoints
- **ShareController**: Handles shareable link resolution

### Services (`service/`)
- **UploadService**: ✅ Manages PDF file uploads and validation (implemented)
  - Interface defines contract for PDF upload operations
  - Implementation provides file type validation (magic number checking)
  - Enforces 50MB file size limit
  - Generates unique PDF IDs and uploads to S3
  - Creates database records with metadata
  - Validates Requirements 1.1, 1.2, 1.3, 6.1, 7.1
  - **Test Coverage**: ValidPdfUploadAndStorageSpec (Property 1), InvalidFileTypeRejectionSpec (Property 2), FileSizeLimitSpec (edge cases)
- **RedactionService**: ✅ Processes PDF redactions using Apache PDFBox (implemented)
  - Interface defines contract for redaction operations
  - Implementation loads PDFs from S3 and applies redactions
  - Draws solid black rectangles over specified RedactionArea coordinates
  - Handles coordinate system conversion from web to PDF coordinates (top-left to bottom-left origin)
  - Validates page numbers and rejects invalid redaction areas
  - Saves redacted PDFs to S3 with unique identifiers
  - Creates database records linking original and redacted PDFs
  - Validates Requirements 4.1, 4.2, 4.3, 4.4, 7.2
  - **Test Coverage**: 
    - RedactionProcessingAndStorageSpec (Property 8: creates new PDF with database record)
    - CompleteRedactionObscurationSpec (Property 9: all pixels in redacted areas are black)
    - OriginalPdfPreservationSpec (Property 10: original PDF preserved on failure)
    - RedactionCoordinateConversionSpec (unit tests for coordinate conversion, boundary conditions, overlapping areas, invalid coordinates, page validation)
- **LinkService**: ✅ Generates and resolves shareable links (interface implemented)
  - Interface defines contract for shareable link operations
  - Generates unique link tokens for redacted PDFs
  - Resolves link tokens to redacted PDF IDs
  - Provides presigned S3 URLs for PDF access (15-minute expiration)
  - Validates Requirements 5.1, 5.2, 7.3, 7.4
  - **Test Coverage**: UniqueLinkGenerationSpec (Property 11), LinkResolutionRoundTripSpec (Property 12)
- **StorageService**: ✅ Manages S3 operations and database persistence (implemented)
  - Interface defines contract for S3 and database operations
  - Implementation provides S3 upload/download with AES256 encryption
  - Handles PDF metadata persistence with transactional support
  - Includes comprehensive error handling and logging
  - Validates Requirements 6.1, 6.2, 6.3, 6.4
  - **Test Coverage**: StorageServiceErrorHandlingSpec (unit tests for network failures, permission errors, bucket not found)

### Repositories (`repository/`) - To Be Created
- **PdfDocumentRepository**: JPA repository for pdf_documents table
- **RedactedPdfRepository**: JPA repository for redacted_pdfs table
- **ShareableLinkRepository**: JPA repository for shareable_links table

### Models (`model/`)
- **PdfDocument**: ✅ Entity for original PDF documents (implemented)
- **PdfStatus**: ✅ Enum for PDF document lifecycle states (implemented)
- **RedactedPdf**: ✅ Entity for redacted PDF documents (implemented)
- **ShareableLink**: ✅ Entity for shareable link mappings (implemented)
- **RedactionArea**: ✅ Model for rectangular redaction areas on PDF pages (implemented)
  - Represents coordinates and dimensions for areas to be redacted
  - Fields: page (int), x (float), y (float), width (float), height (float)
  - Used by RedactionService to process redactions
  - Validates Requirements 4.1, 4.3
- **UploadResult**: ✅ Result object for successful PDF uploads (implemented)
- **RedactionResult**: ✅ Result object for successful redaction processing (implemented)

### Exceptions (`exception/`)
- **StorageException**: ✅ Custom exception for S3 and database storage errors (implemented)
  - Error codes: PERMISSION_ERROR, BUCKET_NOT_FOUND, NETWORK_ERROR, S3_OBJECT_NOT_FOUND, DATABASE_ERROR
- **UploadException**: ✅ Custom exception for upload errors (implemented)
  - Error codes: INVALID_FILE_TYPE, FILE_TOO_LARGE, S3_UPLOAD_FAILED, DATABASE_ERROR, INVALID_FILE_CONTENT
  - Validates Requirements 10.1, 10.2, 10.3
- **RedactionException**: ✅ Custom exception for redaction errors (implemented)
  - Error codes: PDF_NOT_FOUND, INVALID_REDACTION_AREAS, PDF_PROCESSING_FAILED, S3_STORAGE_FAILED
  - Validates Requirements 4.4, 10.1, 10.2
- **LinkNotFoundException**: Custom exception for invalid links (to be created)

## Frontend Structure Details

### Pages (`src/app/`)
- **layout.tsx**: Root layout with global styles and metadata
- **page.tsx**: Landing page with upload functionality (to be enhanced)
- **editor/page.tsx**: ✅ PDF editor page with redaction submission (implemented)
  - Loads PDF metadata from backend API using pdfId query parameter
  - Integrates RedactionEditor component for interactive redaction marking
  - State management: loading, error, pdfMetadata, numPages, redactions, isProcessing, processingError
  - Handles redaction submission to backend API with coordinate conversion
  - Displays processing UI with spinner and status messages
  - Error handling with user-friendly messages and retry functionality
  - Navigates to completion page upon successful redaction processing
  - Validates Requirements 3.1, 3.2, 3.3, 3.4, 3.5, 4.1, 5.1
- **completion/**: Completion page with shareable link (to be created)

### Components (`src/components/`)
- **PDFViewer**: ✅ PDF rendering component with navigation and zoom (implemented)
  - Renders PDF documents page-by-page using react-pdf
  - Provides Previous/Next navigation buttons
  - Supports direct page number input with validation
  - Zoom controls: Zoom In (+), Zoom Out (−), Reset to 100%
  - Zoom range: 50% to 200% in 10% increments
  - Displays current zoom percentage with click-to-reset functionality
  - Displays loading states and error messages
  - Configures PDF.js worker from unpkg CDN
  - Props: pdfUrl (required), onLoadSuccess (optional), onLoadError (optional)
  - Features: text layer rendering, annotation layer rendering, responsive design
  - Validates Requirements 2.1, 2.2, 2.3, 3.3
- **RedactionEditor**: ✅ Interactive PDF redaction component with canvas overlay (implemented)
  - Extends PDFViewer functionality with redaction drawing capabilities
  - Canvas overlay for drawing redaction rectangles with mouse drag
  - Real-time visual feedback with semi-transparent black rectangles (50% opacity)
  - Minimum redaction size validation (5px x 5px)
  - Tracks all redaction areas with page number, x, y, width, height
  - Page navigation: Previous/Next buttons, direct page input
  - Zoom controls: 50% to 200% range in 10% increments
  - Redaction counter displays total number of marked areas
  - Canvas automatically resizes and repositions to match PDF page dimensions
  - Crosshair cursor for precise redaction drawing
  - Handles mouse events: mouseDown, mouseMove, mouseUp, mouseLeave
  - Props: pdfUrl (required), onLoadSuccess (optional), onLoadError (optional), onRedactionsChange (optional)
  - Callback provides array of RedactionArea objects for backend submission
  - Validates Requirements 3.1, 3.2, 3.3, 3.4, 3.5
- **ErrorDisplay**: ✅ User-friendly error message component (implemented)
  - Displays error messages with appropriate styling and icons
  - Supports multiple error types: FILE_TYPE, FILE_SIZE, NETWORK, SERVER, PROCESSING, VALIDATION, NOT_FOUND
  - Conditional retry button for retryable errors (NETWORK, SERVER)
  - Optional dismiss button for clearing error messages
  - Accessible with ARIA attributes (role="alert", aria-live="assertive")
  - Red color scheme with government design system colors
  - Props: error (required), type (optional, default: SERVER), onRetry (optional), onDismiss (optional), className (optional)
  - Validates Requirements 1.5, 4.4, 8.3, 10.1, 10.2
- **UploadComponent**: File upload with drag-and-drop (to be created)
- **RedactionSubmit**: Submit button and processing UI (to be created)
- **CompletionPage**: Display shareable link with copy functionality (to be created)

### Library (`src/lib/`)
- **api.ts**: Axios client configured for backend API

### Styles
- **globals.css**: Global styles with Tailwind CSS and US government design
- **tailwind.config.ts**: Custom color palette, typography, and layout utilities
  - Custom colors: gov-blue-dark, gov-blue-medium, gov-red, gov-gray, gov-text, gov-success
  - Custom font: Source Sans Pro with fallbacks
  - Custom max-width: max-w-gov (1200px) for consistent content width

## Database Schema

### Tables

1. **pdf_documents**
   - Stores original uploaded PDF metadata
   - Fields: id, s3_key, file_size, page_count, upload_timestamp, original_filename, status

2. **redacted_pdfs**
   - Stores redacted PDF metadata
   - Fields: id, original_pdf_id, s3_key, file_size, redaction_count, processed_timestamp
   - Foreign key to pdf_documents

3. **shareable_links**
   - Stores shareable link mappings
   - Fields: link_token, redacted_pdf_id, created_at, access_count, last_accessed_at
   - Foreign key to redacted_pdfs

## Technology Stack

### Backend
- **Language**: Java 21 (LTS)
- **Framework**: Spring Boot 3.2.2
- **Database**: PostgreSQL 16
- **ORM**: Spring Data JPA with Hibernate
- **Migrations**: Flyway for database versioning
- **PDF Processing**: Apache PDFBox 3.0.1
- **Cloud Storage**: AWS SDK for S3 v2.23.9
- **Validation**: Spring Boot Validation
- **Utilities**: Lombok for reducing boilerplate
- **Logging**: Logback with Logstash JSON encoder 7.4 for structured logging
- **Testing**: Spock Framework 2.4-M1 with Groovy 4.0.18
- **Test Database**: H2 in-memory database
- **Build Tool**: Maven with GMavenPlus plugin for Groovy compilation

### Frontend
- **Framework**: Next.js 14.1.0
- **Language**: TypeScript
- **UI Library**: React 18
- **Styling**: Tailwind CSS
- **PDF Rendering**: react-pdf with pdfjs-dist
- **HTTP Client**: Axios
- **Testing**: Cypress

### Infrastructure
- **Database**: Amazon RDS PostgreSQL
- **Storage**: Amazon S3 with server-side encryption
- **Deployment**: AWS Elastic Beanstalk or ECS
- **Local Development**: Docker Compose for PostgreSQL

## Development Workflow

### Backend Development
1. Start PostgreSQL: `docker-compose up -d`
2. Run application: `mvn spring-boot:run`
3. Run tests: `mvn test`
4. Build: `mvn clean package`

### Frontend Development
1. Install dependencies: `npm install`
2. Run dev server: `npm run dev`
3. Build: `npm run build`
4. Run tests: `npm run test`

### Full Stack Development
1. Start PostgreSQL: `docker-compose up -d`
2. Start backend: `cd backend && mvn spring-boot:run`
3. Start frontend: `cd frontend && npm run dev`
4. Access application: http://localhost:3000

## Next Steps

1. ✅ Project structure and dependencies set up
2. ✅ Implement database schema and JPA entities (Task 2)
3. ✅ Implement Storage Service for S3 operations (Task 3)
4. ✅ Implement Upload Service (Task 4)
5. ✅ Implement Redaction Service (Task 5)
6. ⏳ Implement Link Generator Service (Task 6)
7. ⏳ Implement REST API controllers (Task 8)
8. ✅ Implement PDFViewer component (Task 12.1)
9. ✅ Implement RedactionEditor component (Task 13.1)
10. ✅ Implement editor page with redaction submission (Task 14)
11. ⏳ Implement completion page (Task 15)
12. ⏳ Implement remaining frontend components (Tasks 11, 16)
13. ⏳ Write comprehensive tests (Throughout)
14. ⏳ Deploy to AWS (Task 22)

## Configuration Files

### Backend Configuration
- **application.yml**: Main application configuration
- **application-test.yml**: Test-specific configuration
- **.env**: Environment-specific variables (not in git)
- **.env.example**: Template for environment variables

### Frontend Configuration
- **next.config.js**: Next.js configuration
- **tailwind.config.ts**: Tailwind CSS customization
- **tsconfig.json**: TypeScript compiler options
- **cypress.config.ts**: Cypress test configuration
- **.env.local**: Local environment variables (not in git)
- **.env.example**: Template for environment variables

## Environment Variables

### Backend
- `DATABASE_URL`: PostgreSQL connection URL
- `DATABASE_USERNAME`: Database username
- `DATABASE_PASSWORD`: Database password
- `AWS_S3_BUCKET_NAME`: S3 bucket name
- `AWS_REGION`: AWS region
- `AWS_ACCESS_KEY_ID`: AWS access key (optional, uses default provider chain)
- `AWS_SECRET_ACCESS_KEY`: AWS secret key (optional)
- `SERVER_PORT`: Server port (default: 8080)
- `APP_BASE_URL`: Frontend base URL

### Frontend
- `NEXT_PUBLIC_API_URL`: Backend API URL (default: http://localhost:8080/api)

## Testing Strategy

### Backend Tests
- **Unit Tests**: Test individual service methods with Spock
- **Integration Tests**: Test API endpoints with MockMvc and Spring Boot Test
- **Property-Based Tests**: Test correctness properties with Spock (100+ iterations per property)
- **Database Tests**: Test with H2 in-memory database for isolation
- **Test Framework**: Spock 2.4-M1 with Groovy 4.0.18
- **Build Plugin**: GMavenPlus 3.0.2 for compiling Groovy test code

**Implemented Tests:**
- ✅ ValidPdfUploadAndStorageSpec - Property 1: Valid PDF upload and storage
- ✅ InvalidFileTypeRejectionSpec - Property 2: Invalid file type rejection
- ✅ FileSizeLimitSpec - Edge case tests for 50MB file size limit
- ✅ RedactionProcessingAndStorageSpec - Property 8: Redaction processing creates new PDF
- ✅ CompleteRedactionObscurationSpec - Property 9: Redaction area complete obscuration
- ✅ OriginalPdfPreservationSpec - Property 10: Original PDF preservation on failure
- ✅ RedactionCoordinateConversionSpec - Unit tests for coordinate conversion and edge cases
- ✅ StorageServiceErrorHandlingSpec - Unit tests for S3 error handling
- ✅ DatabaseReferentialIntegritySpec - Property 14: Database and S3 referential integrity
- ✅ PdfQueryByDateAndStatusSpec - Property 16: PDF query by date and status
- ✅ S3ServerSideEncryptionSpec - Property 13: S3 server-side encryption

### Frontend Tests
- **E2E Tests**: Test complete user flows with Cypress
- **Component Tests**: Test individual components (optional)
- **Accessibility Tests**: Test WCAG compliance

**Implemented E2E Tests:**
- ✅ Upload page tests (18 scenarios) - File upload, drag-and-drop, validation, error handling
- ✅ PDF Viewer tests (15 scenarios) - Rendering, navigation, zoom controls
- ✅ Redaction Editor tests (20 scenarios) - Drawing redactions, canvas overlay, page navigation
- ✅ Completion page tests (18 scenarios) - Shareable link display, copy to clipboard, error handling
- ✅ Complete redaction flow tests (5 scenarios) - End-to-end user journey from upload to share
  - Full workflow: upload → redact → share with shareable link
  - Multiple redactions on single page (5 redaction areas)
  - Starting new redaction after completing one
  - Page refresh state handling on editor page
  - Workflow state preservation and navigation
- **Total**: 76 comprehensive E2E test scenarios

## Documentation

- **README.md**: Project overview and setup instructions
- **AWS_SETUP.md**: AWS infrastructure setup guide
- **PROJECT_STRUCTURE.md**: This file - detailed project structure
- **requirements.md**: Detailed requirements specification
- **design.md**: Detailed design document with architecture
- **tasks.md**: Implementation task list with dependencies
