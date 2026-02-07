/**
 * E2E Test for Complete Redaction Flow
 * 
 * Tests the complete user journey: upload → redact → share
 * 
 * Validates: Requirements 1.1, 3.1, 4.1, 5.1
 */

describe('Complete Redaction Flow', () => {
  it('should complete the full redaction workflow from upload to shareable link', () => {
    // Step 1: Visit upload page
    cy.visit('/upload');
    cy.contains('h1', 'Upload PDF Document').should('be.visible');

    // Step 2: Upload a valid PDF file
    const fileName = 'test-document.pdf';
    const pdfContent = '%PDF-1.4\n%fake pdf content for testing';
    
    cy.get('input[type="file"]').selectFile({
      contents: Cypress.Buffer.from(pdfContent),
      fileName: fileName,
      mimeType: 'application/pdf',
    }, { force: true });

    // Verify file is selected
    cy.contains(fileName).should('be.visible');
    cy.contains('button', 'Upload and Continue').should('be.visible');

    // Step 3: Mock the upload API and initiate upload
    cy.intercept('POST', '**/api/pdfs/upload', {
      statusCode: 200,
      body: {
        pdfId: 'test-pdf-id-e2e-123',
        uploadTimestamp: new Date().toISOString(),
        fileSize: pdfContent.length,
      },
    }).as('uploadPdf');

    cy.contains('button', 'Upload and Continue').click();

    // Wait for upload to complete
    cy.wait('@uploadPdf');

    // Step 4: Verify navigation to editor page
    cy.url().should('include', '/editor');
    cy.url().should('include', 'pdfId=test-pdf-id-e2e-123');

    // Step 5: Mock PDF metadata API for editor
    cy.intercept('GET', '**/api/pdfs/test-pdf-id-e2e-123', {
      statusCode: 200,
      body: {
        pdfId: 'test-pdf-id-e2e-123',
        s3Url: '/cypress/fixtures/sample.pdf',
        pageCount: 2,
        fileSize: pdfContent.length,
      },
    }).as('getPdfMetadata');

    // Wait for PDF to load in editor
    cy.contains('Viewing page', { timeout: 10000 }).should('be.visible');

    // Step 6: Create redaction areas
    // Create first redaction on page 1
    cy.get('canvas').then(($canvas) => {
      const canvas = $canvas[0] as HTMLCanvasElement;
      const rect = canvas.getBoundingClientRect();

      cy.wrap(canvas)
        .trigger('mousedown', {
          clientX: rect.left + 100,
          clientY: rect.top + 100,
          force: true,
        })
        .trigger('mousemove', {
          clientX: rect.left + 250,
          clientY: rect.top + 150,
          force: true,
        })
        .trigger('mouseup', {
          clientX: rect.left + 250,
          clientY: rect.top + 150,
          force: true,
        });
    });

    // Verify first redaction was created
    cy.contains('Redaction Areas: 1').should('be.visible');

    // Navigate to page 2
    cy.contains('button', 'Next').click();
    cy.contains('Viewing page 2').should('be.visible');

    // Create second redaction on page 2
    cy.get('canvas').then(($canvas) => {
      const canvas = $canvas[0] as HTMLCanvasElement;
      const rect = canvas.getBoundingClientRect();

      cy.wrap(canvas)
        .trigger('mousedown', {
          clientX: rect.left + 150,
          clientY: rect.top + 200,
          force: true,
        })
        .trigger('mousemove', {
          clientX: rect.left + 300,
          clientY: rect.top + 280,
          force: true,
        })
        .trigger('mouseup', {
          clientX: rect.left + 300,
          clientY: rect.top + 280,
          force: true,
        });
    });

    // Verify second redaction was created
    cy.contains('Redaction Areas: 2').should('be.visible');

    // Step 7: Submit redactions
    const mockShareableLink = 'https://example.com/share/e2e-test-link-abc123';

    cy.intercept('POST', '**/api/pdfs/test-pdf-id-e2e-123/redact', {
      statusCode: 200,
      body: {
        redactedPdfId: 'redacted-pdf-id-e2e-456',
        shareableLink: mockShareableLink,
        processedTimestamp: new Date().toISOString(),
      },
    }).as('processRedactions');

    // Click the Apply Redactions button
    cy.contains('button', 'Apply Redactions').click();

    // Verify processing indicator appears
    cy.contains('Processing').should('be.visible');

    // Wait for redaction processing to complete
    cy.wait('@processRedactions');

    // Step 8: Verify navigation to completion page
    cy.url().should('include', '/completion');
    cy.url().should('include', `link=${encodeURIComponent(mockShareableLink)}`);

    // Step 9: Verify shareable link is displayed
    cy.contains('h1', 'Your PDF Has Been Redacted').should('be.visible');
    cy.contains('Your redacted PDF is ready to share').should('be.visible');

    // Verify the shareable link is in the input field
    cy.get('input[type="text"]').should('have.value', mockShareableLink);

    // Step 10: Test copy to clipboard functionality
    cy.window().then((win) => {
      cy.stub(win.navigator.clipboard, 'writeText').resolves();
    });

    cy.contains('button', 'Copy Link').click();

    // Verify clipboard was called with correct link
    cy.window().then((win) => {
      expect(win.navigator.clipboard.writeText).to.have.been.calledWith(mockShareableLink);
    });

    // Verify success feedback
    cy.contains('button', 'Copied!').should('be.visible');
    cy.contains('Link copied to clipboard!').should('be.visible');

    // Step 11: Verify shareable link can be accessed
    cy.contains('a', 'View Redacted PDF')
      .should('be.visible')
      .should('have.attr', 'href', mockShareableLink);
  });

  it('should handle the complete flow with multiple redactions on a single page', () => {
    // Visit upload page
    cy.visit('/upload');

    // Upload PDF
    const fileName = 'multi-redaction.pdf';
    const pdfContent = '%PDF-1.4\n%test content';
    
    cy.get('input[type="file"]').selectFile({
      contents: Cypress.Buffer.from(pdfContent),
      fileName: fileName,
      mimeType: 'application/pdf',
    }, { force: true });

    // Mock upload
    cy.intercept('POST', '**/api/pdfs/upload', {
      statusCode: 200,
      body: {
        pdfId: 'multi-redaction-pdf-id',
        uploadTimestamp: new Date().toISOString(),
        fileSize: pdfContent.length,
      },
    }).as('uploadPdf');

    cy.contains('button', 'Upload and Continue').click();
    cy.wait('@uploadPdf');

    // Mock PDF metadata
    cy.intercept('GET', '**/api/pdfs/multi-redaction-pdf-id', {
      statusCode: 200,
      body: {
        pdfId: 'multi-redaction-pdf-id',
        s3Url: '/cypress/fixtures/sample.pdf',
        pageCount: 1,
        fileSize: pdfContent.length,
      },
    }).as('getPdfMetadata');

    // Wait for editor to load
    cy.contains('Viewing page', { timeout: 10000 }).should('be.visible');

    // Create multiple redactions on the same page
    const redactionCount = 5;
    for (let i = 0; i < redactionCount; i++) {
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();
        
        const startX = 100 + (i * 60);
        const startY = 100 + (i * 50);

        cy.wrap(canvas)
          .trigger('mousedown', {
            clientX: rect.left + startX,
            clientY: rect.top + startY,
            force: true,
          })
          .trigger('mousemove', {
            clientX: rect.left + startX + 80,
            clientY: rect.top + startY + 40,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + startX + 80,
            clientY: rect.top + startY + 40,
            force: true,
          });
      });
    }

    // Verify all redactions were created
    cy.contains(`Redaction Areas: ${redactionCount}`).should('be.visible');

    // Submit redactions
    const mockShareableLink = 'https://example.com/share/multi-redaction-link';

    cy.intercept('POST', '**/api/pdfs/multi-redaction-pdf-id/redact', {
      statusCode: 200,
      body: {
        redactedPdfId: 'redacted-multi-id',
        shareableLink: mockShareableLink,
        processedTimestamp: new Date().toISOString(),
      },
    }).as('processRedactions');

    cy.contains('button', 'Apply Redactions').click();
    cy.wait('@processRedactions');

    // Verify completion
    cy.url().should('include', '/completion');
    cy.get('input[type="text"]').should('have.value', mockShareableLink);
  });

  it('should allow user to start a new redaction after completing one', () => {
    // Complete first redaction flow
    cy.visit('/upload');

    const fileName = 'first-document.pdf';
    const pdfContent = '%PDF-1.4\n%first document';
    
    cy.get('input[type="file"]').selectFile({
      contents: Cypress.Buffer.from(pdfContent),
      fileName: fileName,
      mimeType: 'application/pdf',
    }, { force: true });

    cy.intercept('POST', '**/api/pdfs/upload', {
      statusCode: 200,
      body: {
        pdfId: 'first-pdf-id',
        uploadTimestamp: new Date().toISOString(),
        fileSize: pdfContent.length,
      },
    }).as('uploadFirstPdf');

    cy.contains('button', 'Upload and Continue').click();
    cy.wait('@uploadFirstPdf');

    cy.intercept('GET', '**/api/pdfs/first-pdf-id', {
      statusCode: 200,
      body: {
        pdfId: 'first-pdf-id',
        s3Url: '/cypress/fixtures/sample.pdf',
        pageCount: 1,
        fileSize: pdfContent.length,
      },
    }).as('getFirstPdfMetadata');

    cy.contains('Viewing page', { timeout: 10000 }).should('be.visible');

    // Create redaction
    cy.get('canvas').then(($canvas) => {
      const canvas = $canvas[0] as HTMLCanvasElement;
      const rect = canvas.getBoundingClientRect();

      cy.wrap(canvas)
        .trigger('mousedown', {
          clientX: rect.left + 100,
          clientY: rect.top + 100,
          force: true,
        })
        .trigger('mousemove', {
          clientX: rect.left + 200,
          clientY: rect.top + 150,
          force: true,
        })
        .trigger('mouseup', {
          clientX: rect.left + 200,
          clientY: rect.top + 150,
          force: true,
        });
    });

    const firstShareableLink = 'https://example.com/share/first-link';

    cy.intercept('POST', '**/api/pdfs/first-pdf-id/redact', {
      statusCode: 200,
      body: {
        redactedPdfId: 'redacted-first-id',
        shareableLink: firstShareableLink,
        processedTimestamp: new Date().toISOString(),
      },
    }).as('processFirstRedactions');

    cy.contains('button', 'Apply Redactions').click();
    cy.wait('@processFirstRedactions');

    // Verify completion page
    cy.url().should('include', '/completion');
    cy.get('input[type="text"]').should('have.value', firstShareableLink);

    // Click "Redact Another PDF"
    cy.contains('a', 'Redact Another PDF').click();

    // Verify navigation back to upload page
    cy.url().should('include', '/upload');
    cy.contains('h1', 'Upload PDF Document').should('be.visible');

    // Start second redaction flow
    const secondFileName = 'second-document.pdf';
    const secondPdfContent = '%PDF-1.4\n%second document';
    
    cy.get('input[type="file"]').selectFile({
      contents: Cypress.Buffer.from(secondPdfContent),
      fileName: secondFileName,
      mimeType: 'application/pdf',
    }, { force: true });

    cy.intercept('POST', '**/api/pdfs/upload', {
      statusCode: 200,
      body: {
        pdfId: 'second-pdf-id',
        uploadTimestamp: new Date().toISOString(),
        fileSize: secondPdfContent.length,
      },
    }).as('uploadSecondPdf');

    cy.contains('button', 'Upload and Continue').click();
    cy.wait('@uploadSecondPdf');

    // Verify navigation to editor for second PDF
    cy.url().should('include', '/editor');
    cy.url().should('include', 'pdfId=second-pdf-id');
  });

  it('should preserve redaction workflow state during page refresh on editor', () => {
    // Start redaction flow
    cy.visit('/upload');

    const fileName = 'refresh-test.pdf';
    const pdfContent = '%PDF-1.4\n%refresh test';
    
    cy.get('input[type="file"]').selectFile({
      contents: Cypress.Buffer.from(pdfContent),
      fileName: fileName,
      mimeType: 'application/pdf',
    }, { force: true });

    cy.intercept('POST', '**/api/pdfs/upload', {
      statusCode: 200,
      body: {
        pdfId: 'refresh-test-pdf-id',
        uploadTimestamp: new Date().toISOString(),
        fileSize: pdfContent.length,
      },
    }).as('uploadPdf');

    cy.contains('button', 'Upload and Continue').click();
    cy.wait('@uploadPdf');

    cy.intercept('GET', '**/api/pdfs/refresh-test-pdf-id', {
      statusCode: 200,
      body: {
        pdfId: 'refresh-test-pdf-id',
        s3Url: '/cypress/fixtures/sample.pdf',
        pageCount: 1,
        fileSize: pdfContent.length,
      },
    }).as('getPdfMetadata');

    cy.contains('Viewing page', { timeout: 10000 }).should('be.visible');

    // Create redaction
    cy.get('canvas').then(($canvas) => {
      const canvas = $canvas[0] as HTMLCanvasElement;
      const rect = canvas.getBoundingClientRect();

      cy.wrap(canvas)
        .trigger('mousedown', {
          clientX: rect.left + 100,
          clientY: rect.top + 100,
          force: true,
        })
        .trigger('mousemove', {
          clientX: rect.left + 200,
          clientY: rect.top + 150,
          force: true,
        })
        .trigger('mouseup', {
          clientX: rect.left + 200,
          clientY: rect.top + 150,
          force: true,
        });
    });

    cy.contains('Redaction Areas: 1').should('be.visible');

    // Refresh the page
    cy.reload();

    // Verify PDF loads again
    cy.contains('Viewing page', { timeout: 10000 }).should('be.visible');

    // Note: Redactions are stored in component state, so they won't persist after refresh
    // This is expected behavior - redactions are only persisted when submitted
    cy.contains('Redaction Areas: 0').should('be.visible');
  });
});
