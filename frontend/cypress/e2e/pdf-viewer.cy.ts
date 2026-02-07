describe('PDF Viewer', () => {
  beforeEach(() => {
    // Mock the API response for PDF metadata
    cy.intercept('GET', '/api/pdfs/*', {
      statusCode: 200,
      body: {
        pdfId: 'test-pdf-id',
        s3Url: '/fixtures/sample.pdf',
        pageCount: 1,
        fileSize: 13264
      }
    }).as('getPdfMetadata');
  });

  it('should display PDF viewer with navigation controls', () => {
    cy.visit('/editor?pdfId=test-pdf-id');

    // Wait for API call
    cy.wait('@getPdfMetadata');

    // Check that the page loaded
    cy.contains('Redaction Editor').should('be.visible');

    // Check for navigation controls
    cy.contains('Previous').should('be.visible');
    cy.contains('Next').should('be.visible');
    cy.contains('Page').should('be.visible');
    cy.contains('of').should('be.visible');
  });

  it('should display page navigation controls with correct initial state', () => {
    cy.visit('/editor?pdfId=test-pdf-id');
    cy.wait('@getPdfMetadata');

    // Previous button should be disabled on first page
    cy.contains('Previous').should('be.disabled');

    // Page input should show page 1
    cy.get('input[aria-label="Page number"]').should('have.value', '1');
  });

  it('should show error when no PDF ID is provided', () => {
    cy.visit('/editor');

    cy.contains('Error Loading PDF').should('be.visible');
    cy.contains('No PDF ID provided').should('be.visible');
    cy.contains('Upload PDF').should('be.visible');
  });

  it('should show error when PDF metadata fails to load', () => {
    cy.intercept('GET', '/api/pdfs/*', {
      statusCode: 404,
      body: { error: 'PDF not found' }
    }).as('getPdfMetadataError');

    cy.visit('/editor?pdfId=invalid-id');
    cy.wait('@getPdfMetadataError');

    cy.contains('Error Loading PDF').should('be.visible');
    cy.contains('Failed to load PDF').should('be.visible');
  });

  it('should display PDF metadata information', () => {
    cy.visit('/editor?pdfId=test-pdf-id');
    cy.wait('@getPdfMetadata');

    // Check for metadata display
    cy.contains('File Size:').should('be.visible');
    cy.contains('0.01 MB').should('be.visible');
    cy.contains('PDF ID:').should('be.visible');
    cy.contains('test-pdf-id').should('be.visible');
  });

  it('should have a link to upload new PDF', () => {
    cy.visit('/editor?pdfId=test-pdf-id');
    cy.wait('@getPdfMetadata');

    cy.contains('Upload New PDF').should('be.visible').and('have.attr', 'href', '/upload');
  });

  it('should display instructions panel', () => {
    cy.visit('/editor?pdfId=test-pdf-id');
    cy.wait('@getPdfMetadata');

    cy.contains('How to Use the Redaction Editor').should('be.visible');
    cy.contains('View your PDF document in the viewer above').should('be.visible');
    cy.contains('Navigate between pages using the page controls').should('be.visible');
  });

  describe('Zoom Controls', () => {
    it('should display zoom controls with initial 100% zoom', () => {
      cy.visit('/editor?pdfId=test-pdf-id');
      cy.wait('@getPdfMetadata');

      // Check for zoom controls
      cy.get('button[aria-label="Zoom out"]').should('be.visible');
      cy.get('button[aria-label="Zoom in"]').should('be.visible');
      cy.get('button[aria-label="Reset zoom to 100%"]').should('be.visible').and('contain', '100%');
    });

    it('should zoom in when zoom in button is clicked', () => {
      cy.visit('/editor?pdfId=test-pdf-id');
      cy.wait('@getPdfMetadata');

      // Initial zoom should be 100%
      cy.get('button[aria-label="Reset zoom to 100%"]').should('contain', '100%');

      // Click zoom in
      cy.get('button[aria-label="Zoom in"]').click();

      // Zoom should increase to 110%
      cy.get('button[aria-label="Reset zoom to 100%"]').should('contain', '110%');
    });

    it('should zoom out when zoom out button is clicked', () => {
      cy.visit('/editor?pdfId=test-pdf-id');
      cy.wait('@getPdfMetadata');

      // Wait for zoom controls to be visible
      cy.get('button[aria-label="Zoom out"]', { timeout: 10000 }).should('be.visible');

      // Initial zoom should be 100%
      cy.get('button[aria-label="Reset zoom to 100%"]').should('contain', '100%');

      // Click zoom out
      cy.get('button[aria-label="Zoom out"]').click();

      // Zoom should decrease to 90%
      cy.get('button[aria-label="Reset zoom to 100%"]').should('contain', '90%');
    });

    it('should reset zoom to 100% when zoom percentage button is clicked', () => {
      cy.visit('/editor?pdfId=test-pdf-id');
      cy.wait('@getPdfMetadata');

      // Wait for zoom controls
      cy.get('button[aria-label="Zoom in"]', { timeout: 10000 }).should('be.visible');

      // Zoom in a few times
      cy.get('button[aria-label="Zoom in"]').click();
      cy.wait(100);
      cy.get('button[aria-label="Zoom in"]').click();
      cy.wait(100);
      cy.get('button[aria-label="Reset zoom to 100%"]').should('contain', '120%');

      // Click reset button
      cy.get('button[aria-label="Reset zoom to 100%"]').click();
      cy.wait(100);

      // Zoom should be back to 100%
      cy.get('button[aria-label="Reset zoom to 100%"]').should('contain', '100%');
    });

    it('should constrain zoom to minimum 50%', () => {
      cy.visit('/editor?pdfId=test-pdf-id');
      cy.wait('@getPdfMetadata');

      // Wait for zoom controls
      cy.get('button[aria-label="Zoom out"]', { timeout: 10000 }).should('be.visible');

      // Click zoom out multiple times to reach minimum
      for (let i = 0; i < 10; i++) {
        cy.get('button[aria-label="Zoom out"]').then($btn => {
          if (!$btn.is(':disabled')) {
            cy.wrap($btn).click();
            cy.wait(50);
          }
        });
      }

      // Zoom should be at minimum 50%
      cy.get('button[aria-label="Reset zoom to 100%"]').should('contain', '50%');

      // Zoom out button should be disabled
      cy.get('button[aria-label="Zoom out"]').should('be.disabled');
    });

    it('should constrain zoom to maximum 200%', () => {
      cy.visit('/editor?pdfId=test-pdf-id');
      cy.wait('@getPdfMetadata');

      // Wait for zoom controls
      cy.get('button[aria-label="Zoom in"]', { timeout: 10000 }).should('be.visible');

      // Click zoom in multiple times to reach maximum
      for (let i = 0; i < 15; i++) {
        cy.get('button[aria-label="Zoom in"]').then($btn => {
          if (!$btn.is(':disabled')) {
            cy.wrap($btn).click();
            cy.wait(50);
          }
        });
      }

      // Zoom should be at maximum 200%
      cy.get('button[aria-label="Reset zoom to 100%"]').should('contain', '200%');

      // Zoom in button should be disabled
      cy.get('button[aria-label="Zoom in"]').should('be.disabled');
    });

    it('should maintain current page when zooming', () => {
      // Use a multi-page PDF for this test
      cy.intercept('GET', '/api/pdfs/*', {
        statusCode: 200,
        body: {
          pdfId: 'test-pdf-id',
          s3Url: '/fixtures/sample.pdf',
          pageCount: 5,
          fileSize: 13264
        }
      }).as('getMultiPagePdf');

      cy.visit('/editor?pdfId=test-pdf-id');
      cy.wait('@getMultiPagePdf');

      // Wait for page controls
      cy.get('button[aria-label="Next page"]', { timeout: 10000 }).should('be.visible');

      // Navigate to page 2 (simpler test)
      cy.get('button[aria-label="Next page"]').click();
      cy.wait(300);
      cy.get('input[aria-label="Page number"]').should('have.value', '2');

      // Zoom in
      cy.get('button[aria-label="Zoom in"]').click();
      cy.wait(300);

      // Page should still be 2
      cy.get('input[aria-label="Page number"]').should('have.value', '2');

      // Zoom out
      cy.get('button[aria-label="Zoom out"]').click();
      cy.wait(300);

      // Page should still be 2
      cy.get('input[aria-label="Page number"]').should('have.value', '2');
    });
  });
});
