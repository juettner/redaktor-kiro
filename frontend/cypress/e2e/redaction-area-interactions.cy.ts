/**
 * E2E Test for Redaction Area Interactions
 * 
 * Tests creating, viewing, and deleting redaction areas, including multi-page redaction
 * 
 * Validates: Requirements 3.1, 3.3, 3.4, 3.5
 */

describe('Redaction Area Interactions', () => {
  beforeEach(() => {
    // Mock the PDF metadata API
    cy.intercept('GET', '**/api/pdfs/*', {
      statusCode: 200,
      body: {
        pdfId: 'test-pdf-interactions',
        s3Url: '/cypress/fixtures/sample.pdf',
        pageCount: 2,
        fileSize: 1024 * 100,
      },
    }).as('getPdfMetadata');

    // Visit editor page with test PDF ID
    cy.visit('/editor?pdfId=test-pdf-interactions');
    cy.wait('@getPdfMetadata');
    
    // Wait for PDF to load
    cy.contains('Viewing page', { timeout: 10000 }).should('be.visible');
  });

  describe('Creating Redaction Areas', () => {
    it('should create a redaction area by clicking and dragging', () => {
      // Verify initial state
      cy.contains('Redaction Areas: 0').should('be.visible');

      // Create redaction by dragging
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
            clientY: rect.top + 180,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + 250,
            clientY: rect.top + 180,
            force: true,
          });
      });

      // Verify redaction was created
      cy.contains('Redaction Areas: 1').should('be.visible');
    });

    it('should create multiple redaction areas on the same page', () => {
      const redactionCount = 4;

      for (let i = 0; i < redactionCount; i++) {
        cy.get('canvas').then(($canvas) => {
          const canvas = $canvas[0] as HTMLCanvasElement;
          const rect = canvas.getBoundingClientRect();
          
          const startX = 100 + (i * 70);
          const startY = 100 + (i * 60);

          cy.wrap(canvas)
            .trigger('mousedown', {
              clientX: rect.left + startX,
              clientY: rect.top + startY,
              force: true,
            })
            .trigger('mousemove', {
              clientX: rect.left + startX + 60,
              clientY: rect.top + startY + 40,
              force: true,
            })
            .trigger('mouseup', {
              clientX: rect.left + startX + 60,
              clientY: rect.top + startY + 40,
              force: true,
            });
        });

        // Verify count increases
        cy.contains(`Redaction Areas: ${i + 1}`).should('be.visible');
      }

      // Verify final count
      cy.contains(`Redaction Areas: ${redactionCount}`).should('be.visible');
    });

    it('should create redaction areas of different sizes', () => {
      const redactionSizes = [
        { width: 50, height: 30 },   // Small
        { width: 150, height: 80 },  // Medium
        { width: 300, height: 150 }, // Large
      ];

      redactionSizes.forEach((size, index) => {
        cy.get('canvas').then(($canvas) => {
          const canvas = $canvas[0] as HTMLCanvasElement;
          const rect = canvas.getBoundingClientRect();
          
          const startX = 100;
          const startY = 100 + (index * 180);

          cy.wrap(canvas)
            .trigger('mousedown', {
              clientX: rect.left + startX,
              clientY: rect.top + startY,
              force: true,
            })
            .trigger('mousemove', {
              clientX: rect.left + startX + size.width,
              clientY: rect.top + startY + size.height,
              force: true,
            })
            .trigger('mouseup', {
              clientX: rect.left + startX + size.width,
              clientY: rect.top + startY + size.height,
              force: true,
            });
        });
      });

      // Verify all redactions were created
      cy.contains(`Redaction Areas: ${redactionSizes.length}`).should('be.visible');
    });

    it('should create redaction with reverse drag (right to left)', () => {
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();

        // Drag from right to left
        cy.wrap(canvas)
          .trigger('mousedown', {
            clientX: rect.left + 300,
            clientY: rect.top + 200,
            force: true,
          })
          .trigger('mousemove', {
            clientX: rect.left + 150,
            clientY: rect.top + 100,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + 150,
            clientY: rect.top + 100,
            force: true,
          });
      });

      // Redaction should still be created
      cy.contains('Redaction Areas: 1').should('be.visible');
    });

    it('should show visual feedback while dragging', () => {
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();

        // Start dragging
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
          });

        // Canvas should show the dragging state
        // (Visual feedback is rendered on canvas, hard to test directly)
        
        // Complete the drag
        cy.wrap(canvas)
          .trigger('mouseup', {
            clientX: rect.left + 200,
            clientY: rect.top + 150,
            force: true,
          });
      });

      cy.contains('Redaction Areas: 1').should('be.visible');
    });

    it('should not create redaction for very small drags', () => {
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();

        // Very small drag (< 5px)
        cy.wrap(canvas)
          .trigger('mousedown', {
            clientX: rect.left + 100,
            clientY: rect.top + 100,
            force: true,
          })
          .trigger('mousemove', {
            clientX: rect.left + 102,
            clientY: rect.top + 102,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + 102,
            clientY: rect.top + 102,
            force: true,
          });
      });

      // Should not create redaction
      cy.contains('Redaction Areas: 0').should('be.visible');
    });
  });

  describe('Viewing Redaction Areas', () => {
    it('should display redaction areas with semi-transparent overlay', () => {
      // Create a redaction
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

      // Redaction should be visible on canvas
      cy.get('canvas').should('exist');
      cy.contains('Redaction Areas: 1').should('be.visible');
    });

    it('should display redaction counter', () => {
      // Initially 0
      cy.contains('Redaction Areas: 0').should('be.visible');

      // Create redactions
      for (let i = 1; i <= 3; i++) {
        cy.get('canvas').then(($canvas) => {
          const canvas = $canvas[0] as HTMLCanvasElement;
          const rect = canvas.getBoundingClientRect();

          cy.wrap(canvas)
            .trigger('mousedown', {
              clientX: rect.left + 100 + (i * 50),
              clientY: rect.top + 100,
              force: true,
            })
            .trigger('mousemove', {
              clientX: rect.left + 150 + (i * 50),
              clientY: rect.top + 140,
              force: true,
            })
            .trigger('mouseup', {
              clientX: rect.left + 150 + (i * 50),
              clientY: rect.top + 140,
              force: true,
            });
        });

        // Counter should update
        cy.contains(`Redaction Areas: ${i}`).should('be.visible');
      }
    });

    it('should show all redaction areas when returning to a page', () => {
      // Create redaction on page 1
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

      // Navigate to page 2
      cy.contains('button', 'Next').click();
      cy.contains('Viewing page 2').should('be.visible');

      // Navigate back to page 1
      cy.contains('button', 'Previous').click();
      cy.contains('Viewing page 1').should('be.visible');

      // Redaction should still be visible
      cy.contains('Redaction Areas: 1').should('be.visible');
    });
  });

  describe('Deleting Redaction Areas', () => {
    it('should delete a redaction area when clicked', () => {
      // Create redaction
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();
        const centerX = 200;
        const centerY = 200;

        cy.wrap(canvas)
          .trigger('mousedown', {
            clientX: rect.left + centerX - 50,
            clientY: rect.top + centerY - 30,
            force: true,
          })
          .trigger('mousemove', {
            clientX: rect.left + centerX + 50,
            clientY: rect.top + centerY + 30,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + centerX + 50,
            clientY: rect.top + centerY + 30,
            force: true,
          });
      });

      cy.contains('Redaction Areas: 1').should('be.visible');

      // Click on the redaction to delete it
      cy.get('canvas').click(200, 200, { force: true });

      // Redaction should be deleted
      cy.contains('Redaction Areas: 0').should('be.visible');
    });

    it('should delete specific redaction from multiple redactions', () => {
      // Create 3 redactions
      const redactions = [
        { x: 100, y: 100, width: 60, height: 40 },
        { x: 200, y: 150, width: 70, height: 50 },
        { x: 320, y: 220, width: 80, height: 60 },
      ];

      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();

        redactions.forEach((r) => {
          cy.wrap(canvas)
            .trigger('mousedown', {
              clientX: rect.left + r.x,
              clientY: rect.top + r.y,
              force: true,
            })
            .trigger('mousemove', {
              clientX: rect.left + r.x + r.width,
              clientY: rect.top + r.y + r.height,
              force: true,
            })
            .trigger('mouseup', {
              clientX: rect.left + r.x + r.width,
              clientY: rect.top + r.y + r.height,
              force: true,
            });
        });
      });

      cy.contains('Redaction Areas: 3').should('be.visible');

      // Delete the middle redaction
      const middleRedaction = redactions[1];
      const clickX = middleRedaction.x + middleRedaction.width / 2;
      const clickY = middleRedaction.y + middleRedaction.height / 2;
      
      cy.get('canvas').click(clickX, clickY, { force: true });

      // Should have 2 redactions left
      cy.contains('Redaction Areas: 2').should('be.visible');
    });

    it('should delete all redactions one by one', () => {
      const redactionCount = 3;
      const redactions: Array<{ x: number; y: number; width: number; height: number }> = [];

      // Create multiple redactions
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();

        for (let i = 0; i < redactionCount; i++) {
          const r = {
            x: 100 + (i * 90),
            y: 100 + (i * 70),
            width: 60,
            height: 40,
          };
          redactions.push(r);

          cy.wrap(canvas)
            .trigger('mousedown', {
              clientX: rect.left + r.x,
              clientY: rect.top + r.y,
              force: true,
            })
            .trigger('mousemove', {
              clientX: rect.left + r.x + r.width,
              clientY: rect.top + r.y + r.height,
              force: true,
            })
            .trigger('mouseup', {
              clientX: rect.left + r.x + r.width,
              clientY: rect.top + r.y + r.height,
              force: true,
            });
        }
      });

      cy.contains(`Redaction Areas: ${redactionCount}`).should('be.visible');

      // Delete all redactions
      redactions.forEach((r, index) => {
        const clickX = r.x + r.width / 2;
        const clickY = r.y + r.height / 2;
        
        cy.get('canvas').click(clickX, clickY, { force: true });
        
        const remaining = redactionCount - index - 1;
        cy.contains(`Redaction Areas: ${remaining}`).should('be.visible');
      });

      // All redactions should be deleted
      cy.contains('Redaction Areas: 0').should('be.visible');
    });

    it('should not delete redaction when clicking outside redaction areas', () => {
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
            clientX: rect.left + 150,
            clientY: rect.top + 130,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + 150,
            clientY: rect.top + 130,
            force: true,
          });
      });

      cy.contains('Redaction Areas: 1').should('be.visible');

      // Click outside the redaction area
      cy.get('canvas').click(400, 400, { force: true });

      // Redaction should still exist
      cy.contains('Redaction Areas: 1').should('be.visible');
    });
  });

  describe('Multi-Page Redaction', () => {
    it('should allow creating redactions on multiple pages', () => {
      // Create redaction on page 1
      cy.contains('Viewing page 1').should('be.visible');
      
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

      // Navigate to page 2
      cy.contains('button', 'Next').click();
      cy.contains('Viewing page 2').should('be.visible');

      // Create redaction on page 2
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();

        cy.wrap(canvas)
          .trigger('mousedown', {
            clientX: rect.left + 150,
            clientY: rect.top + 150,
            force: true,
          })
          .trigger('mousemove', {
            clientX: rect.left + 250,
            clientY: rect.top + 200,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + 250,
            clientY: rect.top + 200,
            force: true,
          });
      });

      // Total count should be 2
      cy.contains('Redaction Areas: 2').should('be.visible');
    });

    it('should preserve redactions when navigating between pages', () => {
      // Create redaction on page 1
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
            clientX: rect.left + 150,
            clientY: rect.top + 130,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + 150,
            clientY: rect.top + 130,
            force: true,
          });
      });

      cy.contains('Redaction Areas: 1').should('be.visible');

      // Navigate to page 2 and back multiple times
      for (let i = 0; i < 3; i++) {
        cy.contains('button', 'Next').click();
        cy.contains('Viewing page 2').should('be.visible');
        cy.contains('Redaction Areas: 1').should('be.visible');

        cy.contains('button', 'Previous').click();
        cy.contains('Viewing page 1').should('be.visible');
        cy.contains('Redaction Areas: 1').should('be.visible');
      }
    });

    it('should allow deleting redactions from different pages', () => {
      // Create redaction on page 1
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();

        cy.wrap(canvas)
          .trigger('mousedown', {
            clientX: rect.left + 150,
            clientY: rect.top + 150,
            force: true,
          })
          .trigger('mousemove', {
            clientX: rect.left + 200,
            clientY: rect.top + 180,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + 200,
            clientY: rect.top + 180,
            force: true,
          });
      });

      cy.contains('Redaction Areas: 1').should('be.visible');

      // Navigate to page 2
      cy.contains('button', 'Next').click();
      cy.contains('Viewing page 2').should('be.visible');

      // Create redaction on page 2
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();

        cy.wrap(canvas)
          .trigger('mousedown', {
            clientX: rect.left + 150,
            clientY: rect.top + 150,
            force: true,
          })
          .trigger('mousemove', {
            clientX: rect.left + 200,
            clientY: rect.top + 180,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + 200,
            clientY: rect.top + 180,
            force: true,
          });
      });

      cy.contains('Redaction Areas: 2').should('be.visible');

      // Delete redaction on page 2
      cy.get('canvas').click(175, 165, { force: true });
      cy.contains('Redaction Areas: 1').should('be.visible');

      // Navigate back to page 1
      cy.contains('button', 'Previous').click();
      cy.contains('Viewing page 1').should('be.visible');

      // Delete redaction on page 1
      cy.get('canvas').click(175, 165, { force: true });
      cy.contains('Redaction Areas: 0').should('be.visible');
    });

    it('should create redactions on all available pages', () => {
      const totalPages = 2;

      for (let page = 1; page <= totalPages; page++) {
        if (page > 1) {
          cy.contains('button', 'Next').click();
        }
        
        cy.contains(`Viewing page ${page}`).should('be.visible');

        // Create redaction on current page
        cy.get('canvas').then(($canvas) => {
          const canvas = $canvas[0] as HTMLCanvasElement;
          const rect = canvas.getBoundingClientRect();

          cy.wrap(canvas)
            .trigger('mousedown', {
              clientX: rect.left + 100 + (page * 20),
              clientY: rect.top + 100 + (page * 20),
              force: true,
            })
            .trigger('mousemove', {
              clientX: rect.left + 160 + (page * 20),
              clientY: rect.top + 140 + (page * 20),
              force: true,
            })
            .trigger('mouseup', {
              clientX: rect.left + 160 + (page * 20),
              clientY: rect.top + 140 + (page * 20),
              force: true,
            });
        });

        cy.contains(`Redaction Areas: ${page}`).should('be.visible');
      }
    });
  });

  describe('Redaction Workflow Integration', () => {
    it('should disable submit button when no redactions exist', () => {
      // Initially no redactions
      cy.contains('Redaction Areas: 0').should('be.visible');

      // Submit button should be disabled
      cy.contains('button', 'Apply Redactions').should('be.disabled');
    });

    it('should enable submit button when at least one redaction exists', () => {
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

      // Submit button should be enabled
      cy.contains('button', 'Apply Redactions').should('not.be.disabled');
    });

    it('should disable submit button after deleting all redactions', () => {
      // Create redaction
      cy.get('canvas').then(($canvas) => {
        const canvas = $canvas[0] as HTMLCanvasElement;
        const rect = canvas.getBoundingClientRect();

        cy.wrap(canvas)
          .trigger('mousedown', {
            clientX: rect.left + 150,
            clientY: rect.top + 150,
            force: true,
          })
          .trigger('mousemove', {
            clientX: rect.left + 200,
            clientY: rect.top + 180,
            force: true,
          })
          .trigger('mouseup', {
            clientX: rect.left + 200,
            clientY: rect.top + 180,
            force: true,
          });
      });

      cy.contains('Redaction Areas: 1').should('be.visible');
      cy.contains('button', 'Apply Redactions').should('not.be.disabled');

      // Delete the redaction
      cy.get('canvas').click(175, 165, { force: true });

      cy.contains('Redaction Areas: 0').should('be.visible');
      cy.contains('button', 'Apply Redactions').should('be.disabled');
    });
  });
});
