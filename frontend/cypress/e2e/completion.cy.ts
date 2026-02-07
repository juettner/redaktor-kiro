/**
 * E2E Tests for Completion Page
 * 
 * Tests the completion page functionality including shareable link display
 * and copy-to-clipboard functionality.
 * 
 * Validates: Requirements 5.1, 5.4, 5.5
 */

describe('Completion Page', () => {
  const mockShareableLink = 'https://example.com/share/abc123def456';

  beforeEach(() => {
    // Visit completion page with a mock shareable link
    cy.visit(`/completion?link=${encodeURIComponent(mockShareableLink)}`);
  });

  it('should display success message and shareable link', () => {
    // Check success header
    cy.contains('h1', 'Your PDF Has Been Redacted').should('be.visible');
    cy.contains('Your redacted PDF is ready to share').should('be.visible');

    // Check success icon
    cy.get('svg').should('be.visible');

    // Check shareable link section
    cy.contains('h2', 'Shareable Link').should('be.visible');
    cy.contains('Share this link to provide access to your redacted PDF').should('be.visible');

    // Check that the link is displayed in the input field
    cy.get('input[type="text"]').should('have.value', mockShareableLink);
    cy.get('input[type="text"]').should('have.attr', 'readonly');
  });

  it('should copy link to clipboard when copy button is clicked', () => {
    // Stub the clipboard API
    cy.window().then((win) => {
      cy.stub(win.navigator.clipboard, 'writeText').resolves();
    });

    // Click the copy button
    cy.contains('button', 'Copy Link').click();

    // Verify clipboard.writeText was called with the correct link
    cy.window().then((win) => {
      expect(win.navigator.clipboard.writeText).to.have.been.calledWith(mockShareableLink);
    });

    // Verify the button text changes to "Copied!"
    cy.contains('button', 'Copied!').should('be.visible');

    // Verify success message appears
    cy.contains('Link copied to clipboard!').should('be.visible');
  });

  it('should reset copy button text after 3 seconds', () => {
    // Stub the clipboard API
    cy.window().then((win) => {
      cy.stub(win.navigator.clipboard, 'writeText').resolves();
    });

    // Click the copy button
    cy.contains('button', 'Copy Link').click();

    // Verify button shows "Copied!"
    cy.contains('button', 'Copied!').should('be.visible');

    // Wait for 3 seconds and verify button text resets
    cy.wait(3000);
    cy.contains('button', 'Copy Link').should('be.visible');
    cy.contains('button', 'Copied!').should('not.exist');
  });

  it('should handle clipboard copy failure gracefully', () => {
    // Stub the clipboard API to reject
    cy.window().then((win) => {
      cy.stub(win.navigator.clipboard, 'writeText').rejects(new Error('Clipboard access denied'));
    });

    // Stub window.alert to capture the error message
    cy.window().then((win) => {
      cy.stub(win, 'alert').as('alertStub');
    });

    // Click the copy button
    cy.contains('button', 'Copy Link').click();

    // Verify alert was called with error message
    cy.get('@alertStub').should('have.been.calledWith', 'Failed to copy link. Please copy it manually.');
  });

  it('should display privacy and security information', () => {
    // Check security section header
    cy.contains('h3', 'Security & Privacy').should('be.visible');

    // Check all security points
    cy.contains('Redacted Content').should('be.visible');
    cy.contains('The shareable link provides access to the redacted version only').should('be.visible');

    cy.contains('Original File Security').should('be.visible');
    cy.contains('Your original file remains secure').should('be.visible');

    cy.contains('Persistent Link').should('be.visible');
    cy.contains('This link will remain valid indefinitely').should('be.visible');

    cy.contains('Encrypted Storage').should('be.visible');
    cy.contains('Your redacted PDF is stored with encryption').should('be.visible');
  });

  it('should provide "View Redacted PDF" button', () => {
    // Check that the view button exists and has correct attributes
    cy.contains('a', 'View Redacted PDF')
      .should('be.visible')
      .should('have.attr', 'href', mockShareableLink)
      .should('have.attr', 'target', '_blank')
      .should('have.attr', 'rel', 'noopener noreferrer');
  });

  it('should provide "Redact Another PDF" button', () => {
    // Check that the redact another button exists and links to upload page
    cy.contains('a', 'Redact Another PDF')
      .should('be.visible')
      .should('have.attr', 'href', '/upload');
  });

  it('should navigate to upload page when "Redact Another PDF" is clicked', () => {
    // Click the "Redact Another PDF" button
    cy.contains('a', 'Redact Another PDF').click();

    // Verify navigation to upload page
    cy.url().should('include', '/upload');
  });

  it('should provide "Back to Home" link', () => {
    // Check that the back to home link exists
    cy.contains('a', '← Back to Home')
      .should('be.visible')
      .should('have.attr', 'href', '/');
  });

  it('should display error when no shareable link is provided', () => {
    // Visit completion page without a link parameter
    cy.visit('/completion');

    // Should show error message
    cy.contains('No Shareable Link').should('be.visible');
    cy.contains('No shareable link was provided').should('be.visible');

    // Should show error icon
    cy.get('svg').should('be.visible');

    // Should provide link to upload new PDF
    cy.contains('a', 'Upload New PDF')
      .should('be.visible')
      .should('have.attr', 'href', '/upload');
  });

  it('should display error when shareable link is empty', () => {
    // Visit completion page with empty link parameter
    cy.visit('/completion?link=');

    // Should show error message
    cy.contains('No Shareable Link').should('be.visible');
    cy.contains('No shareable link was provided').should('be.visible');
  });

  it('should have proper accessibility attributes', () => {
    // Check that the link input has proper attributes
    cy.get('input[type="text"]')
      .should('have.attr', 'readonly')
      .should('be.visible');

    // Check that buttons are properly labeled
    cy.contains('button', 'Copy Link').should('be.visible');

    // Check that links have proper text content
    cy.contains('a', 'View Redacted PDF').should('be.visible');
    cy.contains('a', 'Redact Another PDF').should('be.visible');
  });

  it('should display the link in a monospace font for readability', () => {
    // Check that the input has monospace font class
    cy.get('input[type="text"]').should('have.class', 'font-mono');
  });

  it('should handle very long shareable links', () => {
    const longLink = 'https://example.com/share/' + 'a'.repeat(200);
    
    // Visit with long link
    cy.visit(`/completion?link=${encodeURIComponent(longLink)}`);

    // Verify the link is displayed correctly
    cy.get('input[type="text"]').should('have.value', longLink);

    // Stub clipboard API
    cy.window().then((win) => {
      cy.stub(win.navigator.clipboard, 'writeText').resolves();
    });

    // Click copy button
    cy.contains('button', 'Copy Link').click();

    // Verify the full link was copied
    cy.window().then((win) => {
      expect(win.navigator.clipboard.writeText).to.have.been.calledWith(longLink);
    });
  });

  it('should handle special characters in shareable link', () => {
    const specialLink = 'https://example.com/share/abc-123_def.456~test';
    
    // Visit with special characters in link
    cy.visit(`/completion?link=${encodeURIComponent(specialLink)}`);

    // Verify the link is displayed correctly
    cy.get('input[type="text"]').should('have.value', specialLink);

    // Stub clipboard API
    cy.window().then((win) => {
      cy.stub(win.navigator.clipboard, 'writeText').resolves();
    });

    // Click copy button
    cy.contains('button', 'Copy Link').click();

    // Verify the link was copied correctly
    cy.window().then((win) => {
      expect(win.navigator.clipboard.writeText).to.have.been.calledWith(specialLink);
    });
  });

  it('should maintain responsive layout on mobile viewport', () => {
    // Set mobile viewport
    cy.viewport('iphone-x');

    // Verify key elements are still visible and properly laid out
    cy.contains('h1', 'Your PDF Has Been Redacted').should('be.visible');
    cy.get('input[type="text"]').should('be.visible');
    cy.contains('button', 'Copy Link').should('be.visible');
    cy.contains('a', 'Redact Another PDF').should('be.visible');
  });

  it('should maintain responsive layout on tablet viewport', () => {
    // Set tablet viewport
    cy.viewport('ipad-2');

    // Verify key elements are still visible and properly laid out
    cy.contains('h1', 'Your PDF Has Been Redacted').should('be.visible');
    cy.get('input[type="text"]').should('be.visible');
    cy.contains('button', 'Copy Link').should('be.visible');
    cy.contains('a', 'Redact Another PDF').should('be.visible');
  });
});
