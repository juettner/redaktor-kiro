/**
 * Error Handling E2E Tests
 * Tests error message display for upload errors, processing errors, and network errors
 * Implements Requirements 1.5, 10.1, 10.2
 */

describe('Error Handling', () => {
  beforeEach(() => {
    // Intercept API calls for controlled testing
    cy.intercept('POST', '/api/pdfs/upload').as('uploadPdf');
    cy.intercept('GET', '/api/pdfs/*').as('getPdfMetadata');
    cy.intercept('POST', '/api/pdfs/*/redact').as('processRedactions');
  });

  describe('Upload Errors', () => {
    beforeEach(() => {
      cy.visit('/upload');
    });

    it('should display error for non-PDF file type', () => {
      // Select a non-PDF file
      cy.get('input[type="file"]').selectFile('cypress/fixtures/sample.txt', { force: true });

      // Verify error message is displayed
      cy.contains('Please select a PDF file').should('be.visible');
      cy.get('[role="alert"]').should('exist');

      // Verify upload button is not shown
      cy.contains('Upload and Continue').should('not.exist');
    });

    it('should display error for file size exceeding 50MB', () => {
      // Create a mock large file (simulated)
      const largeFile = new File(['x'.repeat(51 * 1024 * 1024)], 'large.pdf', {
        type: 'application/pdf',
      });

      // Intercept file selection with large file
      cy.get('input[type="file"]').then((input) => {
        const dataTransfer = new DataTransfer();
        dataTransfer.items.add(largeFile);
        (input[0] as HTMLInputElement).files = dataTransfer.files;
        input[0].dispatchEvent(new Event('change', { bubbles: true }));
      });

      // Verify error message is displayed
      cy.contains('File size exceeds 50MB limit').should('be.visible');
      cy.get('[role="alert"]').should('exist');
    });

    it('should display error for network failure during upload', () => {
      // Mock network error
      cy.intercept('POST', '/api/pdfs/upload', {
        forceNetworkError: true,
      }).as('uploadPdfNetworkError');

      // Select valid PDF file
      cy.get('input[type="file"]').selectFile('cypress/fixtures/sample.pdf', { force: true });

      // Click upload button
      cy.contains('Upload and Continue').click();

      // Wait for network error
      cy.wait('@uploadPdfNetworkError');

      // Verify error message is displayed
      cy.contains('Upload failed due to network issues').should('be.visible');
      cy.get('[role="alert"]').should('exist');

      // Verify retry button is shown
      cy.contains('Try Again').should('be.visible');
    });

    it('should display error for server error during upload', () => {
      // Mock server error (500)
      cy.intercept('POST', '/api/pdfs/upload', {
        statusCode: 500,
        body: {
          message: 'Internal server error',
        },
      }).as('uploadPdfServerError');

      // Select valid PDF file
      cy.get('input[type="file"]').selectFile('cypress/fixtures/sample.pdf', { force: true });

      // Click upload button
      cy.contains('Upload and Continue').click();

      // Wait for server error
      cy.wait('@uploadPdfServerError');

      // Verify error message is displayed
      cy.contains('Upload failed').should('be.visible');
      cy.get('[role="alert"]').should('exist');

      // Verify retry button is shown
      cy.contains('Try Again').should('be.visible');
    });

    it('should allow retry after network error', () => {
      // First attempt: network error
      cy.intercept('POST', '/api/pdfs/upload', {
        forceNetworkError: true,
      }).as('uploadPdfNetworkError');

      // Select valid PDF file
      cy.get('input[type="file"]').selectFile('cypress/fixtures/sample.pdf', { force: true });

      // Click upload button
      cy.contains('Upload and Continue').click();

      // Wait for network error
      cy.wait('@uploadPdfNetworkError');

      // Verify error is shown
      cy.contains('Upload failed due to network issues').should('be.visible');

      // Second attempt: success
      cy.intercept('POST', '/api/pdfs/upload', {
        statusCode: 200,
        body: {
          pdfId: 'test-pdf-id',
          uploadTimestamp: new Date().toISOString(),
          fileSize: 1024,
        },
      }).as('uploadPdfSuccess');

      // Click retry button
      cy.contains('Try Again').click();

      // Wait for successful upload
      cy.wait('@uploadPdfSuccess');

      // Verify navigation to editor
      cy.url().should('include', '/editor?pdfId=test-pdf-id');
    });

    it('should allow dismissing error messages', () => {
      // Select a non-PDF file to trigger error
      cy.get('input[type="file"]').selectFile('cypress/fixtures/sample.txt', { force: true });

      // Verify error is displayed
      cy.contains('Please select a PDF file').should('be.visible');

      // Click dismiss button
      cy.contains('Dismiss').click();

      // Verify error is dismissed
      cy.contains('Please select a PDF file').should('not.exist');
    });
  });

  describe('Processing Errors', () => {
    beforeEach(() => {
      // Mock successful PDF metadata load
      cy.intercept('GET', '/api/pdfs/test-pdf-id', {
        statusCode: 200,
        body: {
          pdfId: 'test-pdf-id',
          s3Url: 'https://example.com/sample.pdf',
          pageCount: 1,
          fileSize: 1024,
        },
      }).as('getPdfMetadata');

      cy.visit('/editor?pdfId=test-pdf-id');
      cy.wait('@getPdfMetadata');
    });

    it('should display error for processing failure', () => {
      // Mock processing error
      cy.intercept('POST', '/api/pdfs/test-pdf-id/redact', {
        statusCode: 500,
        body: {
          message: 'Redaction processing failed',
        },
      }).as('processRedactionsError');

      // Wait for PDF to load
      cy.get('.react-pdf__Page', { timeout: 10000 }).should('be.visible');

      // Create a redaction area (simulate)
      cy.get('.react-pdf__Page__canvas')
        .trigger('mousedown', { clientX: 100, clientY: 100 })
        .trigger('mousemove', { clientX: 200, clientY: 150 })
        .trigger('mouseup');

      // Click apply redactions button
      cy.contains('Apply Redactions').click();

      // Wait for processing error
      cy.wait('@processRedactionsError');

      // Verify error message is displayed
      cy.contains('Redaction processing failed').should('be.visible');
      cy.contains('Your original PDF is safe').should('be.visible');
      cy.get('[role="alert"]').should('exist');

      // Verify retry button is shown
      cy.contains('Try Again').should('be.visible');
    });

    it('should display error for network failure during processing', () => {
      // Mock network error
      cy.intercept('POST', '/api/pdfs/test-pdf-id/redact', {
        forceNetworkError: true,
      }).as('processRedactionsNetworkError');

      // Wait for PDF to load
      cy.get('.react-pdf__Page', { timeout: 10000 }).should('be.visible');

      // Create a redaction area (simulate)
      cy.get('.react-pdf__Page__canvas')
        .trigger('mousedown', { clientX: 100, clientY: 100 })
        .trigger('mousemove', { clientX: 200, clientY: 150 })
        .trigger('mouseup');

      // Click apply redactions button
      cy.contains('Apply Redactions').click();

      // Wait for network error
      cy.wait('@processRedactionsNetworkError');

      // Verify error message is displayed
      cy.contains('Processing failed due to network issues').should('be.visible');
      cy.get('[role="alert"]').should('exist');

      // Verify retry button is shown
      cy.contains('Try Again').should('be.visible');
    });

    it('should display error for invalid redaction areas', () => {
      // Mock validation error
      cy.intercept('POST', '/api/pdfs/test-pdf-id/redact', {
        statusCode: 400,
        body: {
          message: 'Invalid redaction coordinates',
        },
      }).as('processRedactionsValidationError');

      // Wait for PDF to load
      cy.get('.react-pdf__Page', { timeout: 10000 }).should('be.visible');

      // Create a redaction area (simulate)
      cy.get('.react-pdf__Page__canvas')
        .trigger('mousedown', { clientX: 100, clientY: 100 })
        .trigger('mousemove', { clientX: 200, clientY: 150 })
        .trigger('mouseup');

      // Click apply redactions button
      cy.contains('Apply Redactions').click();

      // Wait for validation error
      cy.wait('@processRedactionsValidationError');

      // Verify error message is displayed
      cy.contains('Invalid redaction areas detected').should('be.visible');
      cy.get('[role="alert"]').should('exist');
    });
  });

  describe('Loading States', () => {
    it('should display loading indicator during PDF metadata load', () => {
      // Mock slow metadata load
      cy.intercept('GET', '/api/pdfs/test-pdf-id', (req) => {
        req.reply((res) => {
          res.delay = 1000;
          res.send({
            statusCode: 200,
            body: {
              pdfId: 'test-pdf-id',
              s3Url: 'https://example.com/sample.pdf',
              pageCount: 1,
              fileSize: 1024,
            },
          });
        });
      }).as('getPdfMetadataSlow');

      cy.visit('/editor?pdfId=test-pdf-id');

      // Verify loading indicator is shown
      cy.contains('Loading PDF...').should('be.visible');
      cy.get('[role="status"]').should('exist');

      // Wait for metadata to load
      cy.wait('@getPdfMetadataSlow');

      // Verify loading indicator is hidden
      cy.contains('Loading PDF...').should('not.exist');
    });

    it('should display processing indicator during redaction processing', () => {
      // Mock successful metadata load
      cy.intercept('GET', '/api/pdfs/test-pdf-id', {
        statusCode: 200,
        body: {
          pdfId: 'test-pdf-id',
          s3Url: 'https://example.com/sample.pdf',
          pageCount: 1,
          fileSize: 1024,
        },
      }).as('getPdfMetadata');

      // Mock slow processing
      cy.intercept('POST', '/api/pdfs/test-pdf-id/redact', (req) => {
        req.reply((res) => {
          res.delay = 1000;
          res.send({
            statusCode: 200,
            body: {
              redactedPdfId: 'redacted-pdf-id',
              shareableLink: 'https://example.com/share/abc123',
              processedTimestamp: new Date().toISOString(),
            },
          });
        });
      }).as('processRedactionsSlow');

      cy.visit('/editor?pdfId=test-pdf-id');
      cy.wait('@getPdfMetadata');

      // Wait for PDF to load
      cy.get('.react-pdf__Page', { timeout: 10000 }).should('be.visible');

      // Create a redaction area (simulate)
      cy.get('.react-pdf__Page__canvas')
        .trigger('mousedown', { clientX: 100, clientY: 100 })
        .trigger('mousemove', { clientX: 200, clientY: 150 })
        .trigger('mouseup');

      // Click apply redactions button
      cy.contains('Apply Redactions').click();

      // Verify processing indicator is shown
      cy.contains('Processing Your Redactions').should('be.visible');
      cy.get('[role="status"]').should('exist');

      // Wait for processing to complete
      cy.wait('@processRedactionsSlow');

      // Verify navigation to completion page
      cy.url().should('include', '/completion');
    });
  });

  describe('Error Message Accessibility', () => {
    beforeEach(() => {
      cy.visit('/upload');
    });

    it('should have proper ARIA attributes for error messages', () => {
      // Select a non-PDF file to trigger error
      cy.get('input[type="file"]').selectFile('cypress/fixtures/sample.txt', { force: true });

      // Verify error has proper ARIA attributes
      cy.get('[role="alert"]').should('exist');
      cy.get('[aria-live="assertive"]').should('exist');
    });

    it('should have proper ARIA attributes for loading indicators', () => {
      // Mock slow upload
      cy.intercept('POST', '/api/pdfs/upload', (req) => {
        req.reply((res) => {
          res.delay = 1000;
          res.send({
            statusCode: 200,
            body: {
              pdfId: 'test-pdf-id',
              uploadTimestamp: new Date().toISOString(),
              fileSize: 1024,
            },
          });
        });
      }).as('uploadPdfSlow');

      // Select valid PDF file
      cy.get('input[type="file"]').selectFile('cypress/fixtures/sample.pdf', { force: true });

      // Click upload button
      cy.contains('Upload and Continue').click();

      // Verify loading indicator has proper ARIA attributes
      cy.get('[role="progressbar"]').should('exist');
      cy.get('[aria-valuenow]').should('exist');
    });
  });
});
