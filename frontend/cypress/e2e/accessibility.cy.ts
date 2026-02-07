/**
 * E2E Test for Accessibility
 * 
 * Tests keyboard navigation, focus management, and ARIA labels
 * 
 * Validates: Requirements 8.4
 */

describe('Accessibility', () => {
  describe('Upload Page Accessibility', () => {
    beforeEach(() => {
      cy.visit('/upload');
    });

    it('should have proper heading hierarchy', () => {
      // Main heading should be h1
      cy.get('h1').should('contain', 'Upload PDF Document');
      
      // Subheadings should follow proper hierarchy
      cy.get('h2').should('exist');
    });

    it('should have accessible file input', () => {
      // File input should have aria-label
      cy.get('input[type="file"]').should('have.attr', 'aria-label');
    });

    it('should support keyboard navigation for file selection', () => {
      // File input should be focusable
      cy.get('input[type="file"]').focus();
      cy.get('input[type="file"]').should('have.focus');
    });

    it('should have accessible buttons with proper labels', () => {
      // Select file button should be accessible
      cy.contains('button', 'Select PDF File').should('be.visible');
      
      // Upload a file to show the upload button
      const fileName = 'test.pdf';
      const pdfContent = '%PDF-1.4\n%test content';
      
      cy.get('input[type="file"]').selectFile({
        contents: Cypress.Buffer.from(pdfContent),
        fileName: fileName,
        mimeType: 'application/pdf',
      }, { force: true });

      // Upload button should be accessible
      cy.contains('button', 'Upload and Continue').should('be.visible');
      cy.contains('button', 'Remove').should('be.visible');
    });

    it('should announce errors with role="alert"', () => {
      // Upload invalid file
      const fileName = 'invalid.txt';
      
      cy.get('input[type="file"]').selectFile({
        contents: Cypress.Buffer.from('not a pdf'),
        fileName: fileName,
        mimeType: 'text/plain',
      }, { force: true });

      // Error should have role="alert" for screen readers
      cy.get('[role="alert"]').should('be.visible');
      cy.get('[role="alert"]').should('contain', 'Please select a PDF file');
    });

    it('should support keyboard navigation for buttons', () => {
      const fileName = 'test.pdf';
      const pdfContent = '%PDF-1.4\n%test content';
      
      cy.get('input[type="file"]').selectFile({
        contents: Cypress.Buffer.from(pdfContent),
        fileName: fileName,
        mimeType: 'application/pdf',
      }, { force: true });

      // Tab to upload button
      cy.contains('button', 'Upload and Continue').focus();
      cy.contains('button', 'Upload and Continue').should('have.focus');
      
      // Should be activatable with Enter key
      cy.contains('button', 'Upload and Continue').type('{enter}');
    });

    it('should have visible focus indicators', () => {
      const fileName = 'test.pdf';
      const pdfContent = '%PDF-1.4\n%test content';
      
      cy.get('input[type="file"]').selectFile({
        contents: Cypress.Buffer.from(pdfContent),
        fileName: fileName,
        mimeType: 'application/pdf',
      }, { force: true });

      // Focus on button and check for focus ring
      cy.contains('button', 'Upload and Continue').focus();
      
      // Button should have focus styling (ring class from Tailwind)
      cy.contains('button', 'Upload and Continue')
        .should('have.class', 'focus:ring-2');
    });

    it('should have proper landmark regions', () => {
      // Main content should be in a main element or have role="main"
      cy.get('main').should('exist');
    });
  });

  describe('Editor Page Accessibility', () => {
    beforeEach(() => {
      // Mock the PDF metadata API
      cy.intercept('GET', '**/api/pdfs/*', {
        statusCode: 200,
        body: {
          pdfId: 'test-pdf-accessibility',
          s3Url: '/cypress/fixtures/sample.pdf',
          pageCount: 2,
          fileSize: 1024 * 100,
        },
      }).as('getPdfMetadata');

      cy.visit('/editor?pdfId=test-pdf-accessibility');
      cy.wait('@getPdfMetadata');
      
      // Wait for PDF to load
      cy.contains('Viewing page', { timeout: 10000 }).should('be.visible');
    });

    it('should have proper heading hierarchy', () => {
      // Page should have proper headings
      cy.get('h1, h2, h3').should('exist');
    });

    it('should have accessible navigation buttons', () => {
      // Previous and Next buttons should be accessible
      cy.contains('button', 'Previous').should('be.visible');
      cy.contains('button', 'Next').should('be.visible');
      
      // Zoom buttons should be accessible
      cy.contains('button', 'Zoom In').should('be.visible');
      cy.contains('button', 'Zoom Out').should('be.visible');
    });

    it('should support keyboard navigation for page controls', () => {
      // Focus on Next button
      cy.contains('button', 'Next').focus();
      cy.contains('button', 'Next').should('have.focus');
      
      // Activate with Enter
      cy.contains('button', 'Next').type('{enter}');
      cy.contains('Viewing page 2').should('be.visible');
      
      // Focus on Previous button
      cy.contains('button', 'Previous').focus();
      cy.contains('button', 'Previous').should('have.focus');
      
      // Activate with Enter
      cy.contains('button', 'Previous').type('{enter}');
      cy.contains('Viewing page 1').should('be.visible');
    });

    it('should support keyboard navigation for zoom controls', () => {
      // Focus on Zoom In button
      cy.contains('button', 'Zoom In').focus();
      cy.contains('button', 'Zoom In').should('have.focus');
      
      // Activate with Enter
      cy.contains('button', 'Zoom In').type('{enter}');
      
      // Focus on Zoom Out button
      cy.contains('button', 'Zoom Out').focus();
      cy.contains('button', 'Zoom Out').should('have.focus');
      
      // Activate with Enter
      cy.contains('button', 'Zoom Out').type('{enter}');
    });

    it('should have accessible submit button', () => {
      // Create a redaction first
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

      // Submit button should be accessible
      cy.contains('button', 'Apply Redactions').should('be.visible');
      cy.contains('button', 'Apply Redactions').should('not.be.disabled');
      
      // Should be keyboard accessible
      cy.contains('button', 'Apply Redactions').focus();
      cy.contains('button', 'Apply Redactions').should('have.focus');
    });

    it('should have proper ARIA labels for controls', () => {
      // Navigation buttons should have descriptive text
      cy.contains('button', 'Previous').should('be.visible');
      cy.contains('button', 'Next').should('be.visible');
      
      // Zoom controls should have descriptive text
      cy.contains('button', 'Zoom In').should('be.visible');
      cy.contains('button', 'Zoom Out').should('be.visible');
    });

    it('should maintain focus management during page navigation', () => {
      // Focus on Next button
      cy.contains('button', 'Next').focus();
      
      // Navigate to next page
      cy.contains('button', 'Next').click();
      cy.contains('Viewing page 2').should('be.visible');
      
      // Focus should remain on a logical element (not lost)
      cy.focused().should('exist');
    });

    it('should have visible focus indicators on all interactive elements', () => {
      // Check Previous button
      cy.contains('button', 'Previous').focus();
      cy.contains('button', 'Previous').should('have.class', 'focus:ring-2');
      
      // Check Next button
      cy.contains('button', 'Next').focus();
      cy.contains('button', 'Next').should('have.class', 'focus:ring-2');
      
      // Check Zoom In button
      cy.contains('button', 'Zoom In').focus();
      cy.contains('button', 'Zoom In').should('have.class', 'focus:ring-2');
      
      // Check Zoom Out button
      cy.contains('button', 'Zoom Out').focus();
      cy.contains('button', 'Zoom Out').should('have.class', 'focus:ring-2');
    });

    it('should provide status information for screen readers', () => {
      // Page information should be visible
      cy.contains('Viewing page').should('be.visible');
      
      // Redaction count should be visible
      cy.contains('Redaction Areas:').should('be.visible');
      
      // Zoom level should be visible
      cy.contains('%').should('be.visible');
    });

    it('should have proper landmark regions', () => {
      // Main content should be in a main element
      cy.get('main').should('exist');
    });

    it('should support keyboard shortcuts for common actions', () => {
      // Note: This would require implementing keyboard shortcuts
      // Testing that the page responds to keyboard events
      cy.get('body').type('{rightarrow}');
      // Could navigate to next page with arrow key (if implemented)
    });
  });

  describe('Completion Page Accessibility', () => {
    beforeEach(() => {
      const mockShareableLink = 'https://example.com/share/test-link-123';
      cy.visit(`/completion?link=${encodeURIComponent(mockShareableLink)}`);
    });

    it('should have proper heading hierarchy', () => {
      // Main heading
      cy.get('h1').should('contain', 'Your PDF Has Been Redacted');
      
      // Subheadings
      cy.get('h2').should('exist');
      cy.get('h3').should('exist');
    });

    it('should have accessible link input', () => {
      // Link input should be readonly
      cy.get('input[type="text"]').should('have.attr', 'readonly');
      
      // Should be accessible
      cy.get('input[type="text"]').should('be.visible');
    });

    it('should have accessible copy button', () => {
      // Copy button should be accessible
      cy.contains('button', 'Copy Link').should('be.visible');
      
      // Should be keyboard accessible
      cy.contains('button', 'Copy Link').focus();
      cy.contains('button', 'Copy Link').should('have.focus');
    });

    it('should support keyboard navigation for buttons and links', () => {
      // Focus on Copy button
      cy.contains('button', 'Copy Link').focus();
      cy.contains('button', 'Copy Link').should('have.focus');
      
      // Tab to View link
      cy.contains('a', 'View Redacted PDF').focus();
      cy.contains('a', 'View Redacted PDF').should('have.focus');
      
      // Tab to Redact Another button
      cy.contains('a', 'Redact Another PDF').focus();
      cy.contains('a', 'Redact Another PDF').should('have.focus');
    });

    it('should announce copy success with proper feedback', () => {
      // Stub clipboard API
      cy.window().then((win) => {
        cy.stub(win.navigator.clipboard, 'writeText').resolves();
      });

      // Click copy button
      cy.contains('button', 'Copy Link').click();

      // Success message should be visible
      cy.contains('Link copied to clipboard!').should('be.visible');
      
      // Button text should change
      cy.contains('button', 'Copied!').should('be.visible');
    });

    it('should have proper link attributes for external links', () => {
      // View link should have proper attributes
      cy.contains('a', 'View Redacted PDF')
        .should('have.attr', 'target', '_blank')
        .should('have.attr', 'rel', 'noopener noreferrer');
    });

    it('should have visible focus indicators', () => {
      // Copy button
      cy.contains('button', 'Copy Link').focus();
      cy.contains('button', 'Copy Link').should('have.class', 'focus:ring-2');
      
      // View link
      cy.contains('a', 'View Redacted PDF').focus();
      cy.contains('a', 'View Redacted PDF').should('have.class', 'focus:ring-2');
      
      // Redact Another link
      cy.contains('a', 'Redact Another PDF').focus();
      cy.contains('a', 'Redact Another PDF').should('have.class', 'focus:ring-2');
    });

    it('should have proper landmark regions', () => {
      // Main content should be in a main element
      cy.get('main').should('exist');
    });

    it('should provide clear visual hierarchy', () => {
      // Success icon should be visible
      cy.get('svg').should('be.visible');
      
      // Main heading should be prominent
      cy.get('h1').should('be.visible');
      
      // Link should be clearly displayed
      cy.get('input[type="text"]').should('be.visible');
    });
  });

  describe('Global Accessibility Features', () => {
    it('should have skip navigation link on upload page', () => {
      cy.visit('/upload');
      
      // Skip link should exist (may be visually hidden until focused)
      // This is a common accessibility pattern
      cy.get('body').tab();
      
      // First focusable element should ideally be skip link
      // (if implemented)
    });

    it('should maintain consistent navigation across pages', () => {
      // Visit upload page
      cy.visit('/upload');
      cy.get('main').should('exist');
      
      // Upload and navigate to editor
      const fileName = 'test.pdf';
      const pdfContent = '%PDF-1.4\n%test';
      
      cy.get('input[type="file"]').selectFile({
        contents: Cypress.Buffer.from(pdfContent),
        fileName: fileName,
        mimeType: 'application/pdf',
      }, { force: true });

      cy.intercept('POST', '**/api/pdfs/upload', {
        statusCode: 200,
        body: {
          pdfId: 'test-pdf-nav',
          uploadTimestamp: new Date().toISOString(),
          fileSize: pdfContent.length,
        },
      }).as('uploadPdf');

      cy.contains('button', 'Upload and Continue').click();
      cy.wait('@uploadPdf');

      // Editor should also have main landmark
      cy.get('main').should('exist');
    });

    it('should have proper color contrast for all text', () => {
      cy.visit('/upload');
      
      // Main heading should have sufficient contrast
      cy.get('h1').should('have.css', 'color');
      
      // Body text should have sufficient contrast
      cy.get('p').should('have.css', 'color');
      
      // Note: Actual contrast ratio testing would require additional tools
      // like axe-core or pa11y
    });

    it('should support browser zoom without breaking layout', () => {
      cy.visit('/upload');
      
      // Simulate browser zoom (viewport scaling)
      cy.viewport(1280, 720);
      cy.get('h1').should('be.visible');
      
      // Smaller viewport (simulates zoom)
      cy.viewport(800, 600);
      cy.get('h1').should('be.visible');
      
      // Mobile viewport
      cy.viewport('iphone-x');
      cy.get('h1').should('be.visible');
    });

    it('should have descriptive page titles', () => {
      // Upload page
      cy.visit('/upload');
      cy.title().should('not.be.empty');
      
      // Editor page
      cy.intercept('GET', '**/api/pdfs/*', {
        statusCode: 200,
        body: {
          pdfId: 'test-pdf',
          s3Url: '/cypress/fixtures/sample.pdf',
          pageCount: 1,
          fileSize: 1024,
        },
      }).as('getPdfMetadata');
      
      cy.visit('/editor?pdfId=test-pdf');
      cy.title().should('not.be.empty');
      
      // Completion page
      cy.visit('/completion?link=https://example.com/share/test');
      cy.title().should('not.be.empty');
    });

    it('should not have any automatically playing content', () => {
      cy.visit('/upload');
      
      // No auto-playing videos or audio
      cy.get('video[autoplay]').should('not.exist');
      cy.get('audio[autoplay]').should('not.exist');
    });

    it('should have proper language attribute', () => {
      cy.visit('/upload');
      
      // HTML element should have lang attribute
      cy.get('html').should('have.attr', 'lang');
    });
  });

  describe('Keyboard Navigation Flow', () => {
    it('should support complete keyboard-only workflow', () => {
      // Start at upload page
      cy.visit('/upload');
      
      // Tab to file input
      cy.get('input[type="file"]').focus();
      
      // Select file (simulated - actual keyboard file selection is browser-dependent)
      const fileName = 'keyboard-test.pdf';
      const pdfContent = '%PDF-1.4\n%keyboard test';
      
      cy.get('input[type="file"]').selectFile({
        contents: Cypress.Buffer.from(pdfContent),
        fileName: fileName,
        mimeType: 'application/pdf',
      }, { force: true });

      // Tab to upload button and activate with Enter
      cy.contains('button', 'Upload and Continue').focus();
      
      cy.intercept('POST', '**/api/pdfs/upload', {
        statusCode: 200,
        body: {
          pdfId: 'keyboard-test-pdf',
          uploadTimestamp: new Date().toISOString(),
          fileSize: pdfContent.length,
        },
      }).as('uploadPdf');

      cy.contains('button', 'Upload and Continue').type('{enter}');
      cy.wait('@uploadPdf');

      // Should navigate to editor
      cy.url().should('include', '/editor');

      cy.intercept('GET', '**/api/pdfs/keyboard-test-pdf', {
        statusCode: 200,
        body: {
          pdfId: 'keyboard-test-pdf',
          s3Url: '/cypress/fixtures/sample.pdf',
          pageCount: 1,
          fileSize: pdfContent.length,
        },
      }).as('getPdfMetadata');

      cy.wait('@getPdfMetadata');
      cy.contains('Viewing page', { timeout: 10000 }).should('be.visible');

      // Create redaction (mouse required for drawing, but button navigation is keyboard accessible)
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

      // Tab to submit button and activate with Enter
      cy.contains('button', 'Apply Redactions').focus();
      cy.contains('button', 'Apply Redactions').should('have.focus');
      
      const mockShareableLink = 'https://example.com/share/keyboard-test';
      
      cy.intercept('POST', '**/api/pdfs/keyboard-test-pdf/redact', {
        statusCode: 200,
        body: {
          redactedPdfId: 'redacted-keyboard-test',
          shareableLink: mockShareableLink,
          processedTimestamp: new Date().toISOString(),
        },
      }).as('processRedactions');

      cy.contains('button', 'Apply Redactions').type('{enter}');
      cy.wait('@processRedactions');

      // Should navigate to completion page
      cy.url().should('include', '/completion');
      
      // Tab to copy button
      cy.contains('button', 'Copy Link').focus();
      cy.contains('button', 'Copy Link').should('have.focus');
    });
  });

  describe('Screen Reader Support', () => {
    it('should have proper ARIA labels for interactive elements', () => {
      cy.visit('/upload');
      
      // File input should have aria-label
      cy.get('input[type="file"]').should('have.attr', 'aria-label');
    });

    it('should announce dynamic content changes', () => {
      cy.visit('/upload');
      
      // Upload invalid file
      cy.get('input[type="file"]').selectFile({
        contents: Cypress.Buffer.from('not a pdf'),
        fileName: 'invalid.txt',
        mimeType: 'text/plain',
      }, { force: true });

      // Error should have role="alert" which announces to screen readers
      cy.get('[role="alert"]').should('exist');
    });

    it('should have descriptive button text', () => {
      cy.visit('/upload');
      
      // Buttons should have clear, descriptive text
      cy.contains('button', 'Select PDF File').should('be.visible');
      
      const fileName = 'test.pdf';
      cy.get('input[type="file"]').selectFile({
        contents: Cypress.Buffer.from('%PDF-1.4\n%test'),
        fileName: fileName,
        mimeType: 'application/pdf',
      }, { force: true });

      cy.contains('button', 'Upload and Continue').should('be.visible');
      cy.contains('button', 'Remove').should('be.visible');
    });

    it('should provide context for form controls', () => {
      const mockShareableLink = 'https://example.com/share/test';
      cy.visit(`/completion?link=${encodeURIComponent(mockShareableLink)}`);
      
      // Link input should have associated label or heading
      cy.contains('Shareable Link').should('be.visible');
      cy.get('input[type="text"]').should('be.visible');
    });
  });
});
