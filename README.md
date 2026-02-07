# PDF Redaction Tool

A web application that enables users to upload PDF documents, redact sensitive information by blacking out specific areas, and generate shareable links to the redacted versions.

## Project Structure

```
.
├── backend/          # Spring Boot backend application
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   └── resources/
│   │   └── test/
│   └── pom.xml
├── frontend/         # Next.js frontend application
│   ├── src/
│   │   ├── app/
│   │   └── lib/
│   ├── cypress/
│   └── package.json
└── README.md
```

## Technology Stack

### Backend
- Java 21 (LTS)
- Spring Boot 3.2.2
- Spring Data JPA
- Spring Boot Validation
- PostgreSQL with Flyway migrations
- AWS SDK for S3 (v2.23.9)
- Apache PDFBox 3.0.1
- Lombok for reducing boilerplate
- Logback with Logstash JSON encoder 7.4 for structured logging
- Spock Framework 2.4-M1 (Groovy 4.0) for testing
- H2 database for testing

### Frontend
- Next.js 14
- TypeScript
- React 18
- Tailwind CSS with custom US government design system
- react-pdf for PDF rendering
- pdfjs-dist for PDF.js worker
- Cypress for E2E testing

### Infrastructure
- AWS S3 for PDF storage
- Amazon RDS for PostgreSQL
- AWS Elastic Beanstalk or ECS for deployment

## Prerequisites

- Java 21 or higher
- Maven 3.8+
- Node.js 18+ and npm
- PostgreSQL 14+
- AWS Account (for S3 and RDS)

## Key Dependencies

### Backend (Maven)

**Spring Boot Starters:**
- `spring-boot-starter-web` - REST API support
- `spring-boot-starter-data-jpa` - Database access with JPA/Hibernate
- `spring-boot-starter-validation` - Bean validation support
- `spring-boot-starter-test` - Testing utilities

**Database:**
- `postgresql` - PostgreSQL JDBC driver
- `flyway-core` - Database migration management
- `h2` - In-memory database for testing

**AWS & PDF Processing:**
- `aws-sdk-s3` (2.23.9) - AWS S3 client
- `pdfbox` (3.0.1) - PDF manipulation library

**Logging:**
- `logstash-logback-encoder` (7.4) - Structured JSON logging for Logback

**Testing:**
- `spock-core` (2.4-M1) - Spock testing framework
- `spock-spring` (2.4-M1) - Spring integration for Spock
- `groovy` (4.0.18) - Groovy language for Spock tests

**Build Plugins:**
- `spring-boot-maven-plugin` - Spring Boot packaging
- `gmavenplus-plugin` (3.0.2) - Groovy compilation for tests

## Setup Instructions

### Backend Setup

1. Navigate to the backend directory:
   ```bash
   cd backend
   ```

2. Copy the example environment file:
   ```bash
   cp .env.example .env
   ```

3. Update `.env` with your configuration:
   - Database credentials
   - AWS credentials and S3 bucket name
   - Server port (default: 8080)

4. Create the PostgreSQL database:
   ```sql
   CREATE DATABASE pdf_redaction;
   ```

5. Build the project:
   ```bash
   mvn clean install
   ```

6. Run the application:
   ```bash
   mvn spring-boot:run
   ```

The backend will start on `http://localhost:8080`

### Frontend Setup

1. Navigate to the frontend directory:
   ```bash
   cd frontend
   ```

2. Install dependencies:
   ```bash
   npm install
   ```

3. Copy the example environment file:
   ```bash
   cp .env.example .env.local
   ```

4. Update `.env.local` with your backend API URL (default: `http://localhost:8080/api`)

5. Run the development server:
   ```bash
   npm run dev
   ```

The frontend will start on `http://localhost:3000`

## Running Tests

### Backend Tests (Spock)

The backend uses Spock Framework with Groovy for testing. Tests are located in `backend/src/test/groovy/`.

```bash
cd backend
mvn test
```

**Test Types:**
- Unit tests: Test individual service methods
- Integration tests: Test API endpoints with MockMvc
- Property-based tests: Test correctness properties across many inputs
- Database tests: Use H2 in-memory database for isolation

### Frontend Tests (Cypress)

```bash
cd frontend
npm run test        # Run tests headlessly
npm run test:open   # Open Cypress UI
```

**E2E Test Coverage:**
- Upload page tests (18 scenarios) - File upload, drag-and-drop, validation, error handling
- PDF Viewer tests (15 scenarios) - Rendering, navigation, zoom controls
- Redaction Editor tests (20 scenarios) - Drawing redactions, canvas overlay, page navigation
- Completion page tests (18 scenarios) - Shareable link display, copy to clipboard, error handling
- Complete redaction flow tests (5 scenarios) - End-to-end user journey validation
  - Full workflow: upload → redact → share with shareable link
  - Multiple redactions on single page (5 redaction areas)
  - Starting new redaction after completing one
  - Page refresh state handling on editor page
  - Workflow state preservation and navigation

**Total: 76 comprehensive E2E test scenarios**

The complete-redaction-flow tests validate the entire user journey from uploading a PDF through creating redactions to receiving a shareable link, ensuring all components work together seamlessly.

## AWS Configuration

### S3 Bucket Setup

1. Create an S3 bucket in your AWS account
2. Enable server-side encryption (SSE-S3 or SSE-KMS)
3. Configure CORS for frontend access:
   ```json
   [
     {
       "AllowedHeaders": ["*"],
       "AllowedMethods": ["GET", "PUT", "POST"],
       "AllowedOrigins": ["http://localhost:3000"],
       "ExposeHeaders": []
     }
   ]
   ```

### RDS PostgreSQL Setup

1. Create an RDS PostgreSQL instance
2. Configure security groups to allow access from your application
3. Update the backend `.env` file with the RDS endpoint

## Development

### Backend Development

- Main application: `backend/src/main/java/com/pdfredaction/PdfRedactionApplication.java`
- Configuration: `backend/src/main/resources/application.yml`
- Database migrations: `backend/src/main/resources/db/migration/`

**Data Models:**
- `PdfStatus` enum: Defines PDF document lifecycle states
  - `UPLOADED`: Initial state after successful upload
  - `PROCESSING`: PDF is being processed for redaction
  - `REDACTED`: Redaction completed successfully
  - `ERROR`: Processing failed or error occurred
- `RedactionArea`: Represents a rectangular area on a PDF page to be redacted
  - `page` (int): Page number where the redaction should be applied
  - `x` (float): Top-left x coordinate in PDF units
  - `y` (float): Top-left y coordinate in PDF units
  - `width` (float): Width of the redaction area in PDF units
  - `height` (float): Height of the redaction area in PDF units
  - Used by `RedactionService` to process and apply redactions
  - Validates Requirements 4.1, 4.3

**Core Services:**
- `UploadService`: Manages PDF file uploads and validation
  - `uploadPdf()`: Validates and uploads PDF files to S3
  - Performs file type validation using magic number checking
  - Enforces 50MB file size limit
  - Generates unique PDF IDs and creates database records
  - Validates Requirements 1.1, 1.2, 1.3, 6.1, 7.1
- `RedactionService`: Processes PDF redactions using Apache PDFBox
  - `processRedactions()`: Applies redaction areas to PDFs
  - Loads original PDFs from S3 and applies black rectangles over specified areas
  - Handles coordinate system conversion from web to PDF coordinates
  - Saves redacted PDFs to S3 with unique identifiers
  - Creates database records linking original and redacted PDFs
  - Validates Requirements 4.1, 4.2, 4.3, 7.2
- `StorageService`: Manages S3 operations and database persistence
  - `uploadToS3()`: Uploads files to S3 with AES256 server-side encryption
  - `downloadFromS3()`: Downloads files from S3 by S3 key
  - `savePdfMetadata()`: Persists PDF metadata to PostgreSQL
  - `getPdfMetadata()`: Retrieves PDF metadata by UUID
  - `doesS3ObjectExist()`: Checks if an S3 object exists
  - Automatically generates unique S3 keys with `originals/` or `redacted/` prefixes
  - Implements comprehensive error handling with custom `StorageException`
  - Provides structured logging for all operations

**Exception Handling:**
- `UploadException`: Custom exception for upload operation failures
  - Error codes: `INVALID_FILE_TYPE`, `FILE_TOO_LARGE`, `S3_UPLOAD_FAILED`, `DATABASE_ERROR`, `INVALID_FILE_CONTENT`
  - Provides structured error information for proper error handling and user feedback
  - Validates Requirements 10.1, 10.2, 10.3

### Frontend Development

- Pages: `frontend/src/app/`
- Components: `frontend/src/components/`
- API client: `frontend/src/lib/api.ts`
- Styles: `frontend/src/app/globals.css`
- Tailwind configuration: `frontend/tailwind.config.ts`

**Styling Configuration:**

The application uses a custom Tailwind CSS configuration with US government design system colors and typography:

**Custom Colors:**
- `gov-blue-dark`: #112e51 - Primary dark blue for headers and navigation
- `gov-blue-medium`: #0071bc - Medium blue for links and interactive elements
- `gov-red`: #e31c3d - Red for errors and important alerts
- `gov-gray`: #f1f1f1 - Light gray for backgrounds
- `gov-text`: #212121 - Dark gray for body text
- `gov-success`: #2e8540 - Green for success messages

**Custom Typography:**
- Font family: Source Sans Pro (with fallbacks to Helvetica Neue, Helvetica, Arial, sans-serif)

**Custom Layout:**
- `max-w-gov`: 1200px - Maximum content width for consistent layout across pages

These custom utilities can be used in components with Tailwind classes:
```tsx
<div className="max-w-gov mx-auto">  {/* Centered content with 1200px max width */}
<h1 className="text-gov-blue-dark">  {/* Dark blue heading */}
<button className="bg-gov-blue-medium hover:bg-gov-blue-dark">  {/* Blue button */}
```

**Components:**

**PDFViewer Component (`frontend/src/components/PDFViewer.tsx`):**
- Reusable PDF rendering component using react-pdf library
- Features:
  - Page-by-page navigation with Previous/Next buttons
  - Direct page number input with validation
  - Zoom controls: Zoom In (+), Zoom Out (−), Reset to 100%
  - Zoom range: 50% to 200% in 10% increments
  - Click zoom percentage button to reset to 100%
  - Configurable PDF.js worker from unpkg CDN
  - Loading states with spinner animation
  - Error handling with user-friendly error messages
  - Responsive design with dynamic width based on zoom level
  - Text layer and annotation layer rendering enabled
- Props:
  - `pdfUrl` (string, required): URL or path to the PDF file
  - `onLoadSuccess` (optional): Callback when PDF loads successfully, receives number of pages
  - `onLoadError` (optional): Callback when PDF fails to load, receives Error object
- State management:
  - Tracks current page, total pages, zoom level, and loading state
  - Synchronizes page input field with current page
  - Validates page number input before navigation
  - Maintains zoom state across page navigation
- Accessibility:
  - ARIA labels on navigation and zoom buttons
  - Disabled state styling for zoom and navigation boundaries
  - Keyboard navigation support via form submission
  - Descriptive titles on zoom controls
- Validates Requirements 2.1, 2.2, 2.3, 3.3

**RedactionEditor Component (`frontend/src/components/RedactionEditor.tsx`):**
- Interactive PDF redaction component extending PDFViewer functionality
- Features:
  - Canvas overlay for drawing redaction rectangles with mouse drag
  - Real-time visual feedback with semi-transparent black rectangles (50% opacity)
  - Minimum redaction size validation (5px x 5px)
  - Tracks all redaction areas with page number, x, y, width, height
  - Page navigation with redaction persistence across pages
  - Zoom controls (50% to 200%) with automatic canvas repositioning
  - Redaction counter displays total number of marked areas
  - Crosshair cursor for precise redaction drawing
- Props:
  - `pdfUrl` (string, required): URL or path to the PDF file
  - `onLoadSuccess` (optional): Callback when PDF loads successfully
  - `onLoadError` (optional): Callback when PDF fails to load
  - `onRedactionsChange` (optional): Callback providing array of RedactionArea objects
- State management:
  - Tracks redactions array, current drawing state, canvas dimensions
  - Handles mouse events: mouseDown, mouseMove, mouseUp, mouseLeave
  - Automatically resizes canvas to match PDF page dimensions
- Validates Requirements 3.1, 3.2, 3.3, 3.4, 3.5

**Editor Page (`frontend/src/app/editor/page.tsx`):**
- PDF editor page with redaction submission functionality
- Features:
  - Loads PDF metadata from backend API using pdfId query parameter
  - Integrates RedactionEditor component for interactive redaction marking
  - Displays PDF metadata (pages, file size, PDF ID)
  - Comprehensive instructions panel for user guidance
  - Submit button with validation (requires at least one redaction)
  - Processing UI with spinner and status messages
  - Error handling with user-friendly messages and retry functionality
  - Navigates to completion page upon successful processing
- State management:
  - `loading`: Initial PDF metadata loading state
  - `error`: Error message for metadata loading failures
  - `pdfMetadata`: PDF metadata from backend (s3Url, fileSize, pageCount)
  - `numPages`: Total number of pages in the PDF
  - `redactions`: Array of RedactionArea objects from RedactionEditor
  - `isProcessing`: Processing state during redaction submission
  - `processingError`: Error message for redaction processing failures
- API Integration:
  - Calls `pdfApi.getPdfMetadata(pdfId)` to load PDF metadata
  - Calls `pdfApi.processRedactions(pdfId, redactions)` to submit redactions
  - Handles coordinate conversion from canvas to PDF space
  - Parses API error responses for user-friendly error messages
- Error Handling:
  - Missing pdfId parameter validation
  - PDF metadata loading errors with retry option
  - PDF rendering errors with fallback UI
  - Redaction processing errors with retry functionality
  - Network errors with descriptive messages
- Validates Requirements 3.1, 3.2, 3.3, 3.4, 3.5, 4.1, 5.1

**Upload Page (`frontend/src/app/upload/page.tsx`):**
- Implements PDF file upload with drag-and-drop support
- Client-side validation:
  - File type validation (PDF only)
  - File size validation (50MB limit)
- Real-time upload progress tracking
- Integrated with backend API via `pdfApi.uploadPdf()`
- Comprehensive error handling:
  - Network errors with retry functionality
  - Backend validation errors (400 status)
  - File size limit errors (413 status)
  - Generic server errors (500 status)
- Visual feedback:
  - Drag-and-drop hover state
  - Upload progress bar
  - Error messages with actionable guidance
  - Success navigation to editor page
- Privacy and security messaging:
  - Displays encryption and security practices information
  - Communicates data retention policy (files stored indefinitely with encryption)
  - Clarifies that document contents are not accessed or analyzed
  - Provides transparency about file storage and shareable link availability
- Validates Requirements 1.1, 1.2, 1.3, 1.5

## Environment Variables

### Backend
- `DATABASE_URL`: PostgreSQL connection URL
- `DATABASE_USERNAME`: Database username
- `DATABASE_PASSWORD`: Database password
- `AWS_S3_BUCKET_NAME`: S3 bucket name (required by StorageService)
- `AWS_REGION`: AWS region
- `AWS_ACCESS_KEY_ID`: AWS access key
- `AWS_SECRET_ACCESS_KEY`: AWS secret key
- `SERVER_PORT`: Server port (default: 8080)
- `APP_BASE_URL`: Frontend base URL

**Note:** The `StorageService` requires `aws.s3.bucket-name` to be configured in `application.yml` or as an environment variable.

### Frontend
- `NEXT_PUBLIC_API_URL`: Backend API URL (default: `http://localhost:8080/api`)

**Note:** The upload page uses the `pdfApi` client from `@/lib/api` which requires `NEXT_PUBLIC_API_URL` to be properly configured to communicate with the backend.

## License

Proprietary
