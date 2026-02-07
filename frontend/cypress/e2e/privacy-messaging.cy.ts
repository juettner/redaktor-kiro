/**
 * Property Test: Privacy Messaging Compliance Avoidance
 * 
 * Property 18: For any privacy-related messaging in the UI, the text should not 
 * contain specific compliance claims (e.g., "HIPAA compliant", "GDPR certified").
 * 
 * Validates: Requirements 9.5
 */

describe('Privacy Messaging Compliance Avoidance', () => {
  // List of forbidden compliance terms and patterns
  const forbiddenTerms = [
    // HIPAA variations
    'HIPAA compliant',
    'HIPAA-compliant',
    'HIPAA certified',
    'HIPAA compliance',
    'HIPAA approved',
    'meets HIPAA',
    'HIPAA standards',
    
    // GDPR variations
    'GDPR compliant',
    'GDPR-compliant',
    'GDPR certified',
    'GDPR compliance',
    'GDPR approved',
    'meets GDPR',
    'GDPR standards',
    
    // SOC variations
    'SOC 2 compliant',
    'SOC2 compliant',
    'SOC 2 certified',
    'SOC2 certified',
    'SOC 2 Type II',
    
    // ISO variations
    'ISO 27001 compliant',
    'ISO 27001 certified',
    'ISO certified',
    'ISO compliant',
    
    // PCI variations
    'PCI compliant',
    'PCI-DSS compliant',
    'PCI certified',
    'PCI-DSS certified',
    
    // FedRAMP variations
    'FedRAMP compliant',
    'FedRAMP certified',
    'FedRAMP authorized',
    
    // General compliance claims
    'certified secure',
    'certified compliant',
    'compliance certified',
    'regulatory compliant',
    'fully compliant',
    'compliance guarantee',
    'guaranteed compliant',
  ];

  // Test pages that contain privacy messaging
  const pages = [
    { url: '/', name: 'Home Page' },
    { url: '/upload', name: 'Upload Page' },
  ];

  // Helper function to check if text contains forbidden terms (case-insensitive)
  const containsForbiddenTerm = (text: string): { found: boolean; term?: string } => {
    const lowerText = text.toLowerCase();
    for (const term of forbiddenTerms) {
      if (lowerText.includes(term.toLowerCase())) {
        return { found: true, term };
      }
    }
    return { found: false };
  };

  pages.forEach(({ url, name }) => {
    describe(name, () => {
      beforeEach(() => {
        cy.visit(url);
      });

      it('should not contain specific compliance claims in any text content', () => {
        // Get all text-containing elements
        const textSelectors = [
          'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
          'p', 'span', 'a', 'button', 'label',
          'li', 'div', 'footer', 'header',
          '[role="note"]', '[role="region"]'
        ];

        const violations: string[] = [];

        textSelectors.forEach((selector) => {
          cy.get('body').then(($body) => {
            const elements = $body.find(selector);
            if (elements.length > 0) {
              elements.each((_, el) => {
                const text = Cypress.$(el).text().trim();
                if (!text) return;

                const result = containsForbiddenTerm(text);
                if (result.found) {
                  const violation = `Found forbidden term "${result.term}" in ${selector}: "${text.substring(0, 100)}..."`;
                  violations.push(violation);
                  cy.log(`❌ VIOLATION: ${violation}`);
                }
              });
            }
          });
        });

        // Assert no violations found after checking all selectors
        cy.then(() => {
          expect(violations, `Found ${violations.length} compliance claim(s):\n${violations.join('\n')}`).to.have.length(0);
        });
      });

      it('should not contain compliance claims in privacy-related sections', () => {
        // Target specific privacy-related sections
        const privacySelectors = [
          '[aria-label*="Security"]',
          '[aria-label*="Privacy"]',
          '[aria-labelledby*="privacy"]',
          '[aria-labelledby*="security"]',
          'footer',
          '.privacy',
          '.security',
        ];

        let violationsFound = 0;
        const violations: string[] = [];

        privacySelectors.forEach((selector) => {
          cy.get('body').then(($body) => {
            if ($body.find(selector).length > 0) {
              cy.get(selector).each(($el) => {
                const text = $el.text().trim();
                if (!text) return;

                const result = containsForbiddenTerm(text);
                if (result.found) {
                  violationsFound++;
                  const violation = `Found forbidden term "${result.term}" in privacy section ${selector}: "${text.substring(0, 100)}..."`;
                  violations.push(violation);
                  cy.log(`❌ VIOLATION: ${violation}`);
                }
              });
            }
          });
        });

        // Assert no violations found
        cy.wrap(violations).should('have.length', 0,
          `Found ${violationsFound} compliance claim(s) in privacy sections:\n${violations.join('\n')}`
        );
      });

      it('should not contain compliance claims in meta tags or attributes', () => {
        // Check meta tags
        cy.get('head').then(($head) => {
          const metaDescription = $head.find('meta[name="description"]');
          if (metaDescription.length > 0) {
            const content = metaDescription.attr('content') || '';
            const result = containsForbiddenTerm(content);
            expect(result.found, `Meta description should not contain compliance claims. Found: "${result.term}"`).to.be.false;
          }
        });

        // Check title
        cy.title().then((title) => {
          const result = containsForbiddenTerm(title);
          expect(result.found, `Page title should not contain compliance claims. Found: "${result.term}"`).to.be.false;
        });

        // Check aria-label attributes if they exist
        cy.get('body').then(($body) => {
          const elementsWithAriaLabel = $body.find('[aria-label]');
          if (elementsWithAriaLabel.length > 0) {
            elementsWithAriaLabel.each((_, el) => {
              const ariaLabel = Cypress.$(el).attr('aria-label') || '';
              const result = containsForbiddenTerm(ariaLabel);
              if (result.found) {
                cy.log(`❌ VIOLATION: Found forbidden term "${result.term}" in aria-label: "${ariaLabel}"`);
              }
              expect(result.found, `aria-label should not contain compliance claims. Found: "${result.term}"`).to.be.false;
            });
          }
        });
      });
    });
  });

  // Property-based test: Generate random privacy messages and verify they don't contain forbidden terms
  describe('Property: Privacy Message Validation', () => {
    it('should validate that acceptable privacy messages do not trigger false positives', () => {
      // Examples of acceptable privacy messaging
      const acceptableMessages = [
        'Your documents are encrypted during upload and storage.',
        'We use industry-standard security practices to protect your data.',
        'Files are encrypted at rest and in transit.',
        'We do not access or analyze your document contents.',
        'Data Retention: Your files are stored securely with encryption.',
        'All files are encrypted at rest and in transit.',
        'Your original file remains secure and is never exposed.',
        'Files remain available through shareable links indefinitely.',
        'Encrypted Storage: Your redacted PDF is stored with encryption.',
        'We use industry-standard encryption and security practices.',
      ];

      acceptableMessages.forEach((message) => {
        const result = containsForbiddenTerm(message);
        expect(result.found, `Acceptable message should not be flagged: "${message}"`).to.be.false;
      });
    });

    it('should detect forbidden compliance claims in sample messages', () => {
      // Examples of unacceptable compliance claims
      const unacceptableMessages = [
        'This service is HIPAA compliant.',
        'We are GDPR certified.',
        'Our platform meets HIPAA standards.',
        'SOC 2 compliant infrastructure.',
        'ISO 27001 certified security.',
        'PCI-DSS compliant payment processing.',
        'FedRAMP authorized cloud services.',
        'Fully compliant with regulatory requirements.',
      ];

      unacceptableMessages.forEach((message) => {
        const result = containsForbiddenTerm(message);
        expect(result.found, `Unacceptable message should be flagged: "${message}"`).to.be.true;
        expect(result.term, `Should identify the forbidden term in: "${message}"`).to.exist;
      });
    });
  });

  // Test completion page when available
  describe('Completion Page', () => {
    // Note: This test requires a valid shareable link
    // In a real scenario, you would need to complete the upload/redaction flow first
    it('should not contain compliance claims in completion page privacy messaging', () => {
      // Skip if we can't access the completion page
      cy.visit('/completion?link=test-link', { failOnStatusCode: false });
      
      cy.get('body').then(($body) => {
        // Only run test if page loaded successfully
        if ($body.find('main').length > 0) {
          const textSelectors = [
            'h1', 'h2', 'h3', 'p', 'span', 'div',
            '[role="region"]', 'footer'
          ];

          const violations: string[] = [];

          textSelectors.forEach((selector) => {
            const elements = $body.find(selector);
            if (elements.length > 0) {
              elements.each((_, el) => {
                const text = Cypress.$(el).text().trim();
                if (!text) return;

                const result = containsForbiddenTerm(text);
                if (result.found) {
                  const violation = `Found forbidden term "${result.term}" in ${selector}: "${text.substring(0, 100)}..."`;
                  violations.push(violation);
                  cy.log(`❌ VIOLATION: ${violation}`);
                }
              });
            }
          });

          // Assert no violations found
          expect(violations, `Found ${violations.length} compliance claim(s):\n${violations.join('\n')}`).to.have.length(0);
        }
      });
    });
  });
});
