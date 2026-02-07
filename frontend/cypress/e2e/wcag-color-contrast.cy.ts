/**
 * Property Test: WCAG Color Contrast Compliance
 * 
 * Property 17: For any text element in the UI, the color contrast ratio between 
 * text and background should meet or exceed WCAG 2.1 AA standards 
 * (4.5:1 for normal text, 3:1 for large text).
 * 
 * Validates: Requirements 8.4
 */

describe('WCAG Color Contrast Compliance', () => {
  // Helper function to calculate relative luminance
  const getRelativeLuminance = (rgb: number[]): number => {
    const [r, g, b] = rgb.map((val) => {
      const sRGB = val / 255;
      return sRGB <= 0.03928 ? sRGB / 12.92 : Math.pow((sRGB + 0.055) / 1.055, 2.4);
    });
    return 0.2126 * r + 0.7152 * g + 0.0722 * b;
  };

  // Helper function to calculate contrast ratio
  const getContrastRatio = (rgb1: number[], rgb2: number[]): number => {
    const lum1 = getRelativeLuminance(rgb1);
    const lum2 = getRelativeLuminance(rgb2);
    const lighter = Math.max(lum1, lum2);
    const darker = Math.min(lum1, lum2);
    return (lighter + 0.05) / (darker + 0.05);
  };

  // Helper function to parse RGB color string
  const parseRgb = (rgbString: string): number[] => {
    const match = rgbString.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)/);
    if (!match) return [0, 0, 0];
    return [parseInt(match[1]), parseInt(match[2]), parseInt(match[3])];
  };

  // Helper function to check if text is large (18pt+ or 14pt+ bold)
  const isLargeText = (fontSize: string, fontWeight: string): boolean => {
    const size = parseFloat(fontSize);
    const weight = parseInt(fontWeight) || (fontWeight === 'bold' ? 700 : 400);
    
    // 18pt = 24px, 14pt = 18.67px (approximately 19px)
    return size >= 24 || (size >= 19 && weight >= 700);
  };

  // Test pages
  const pages = [
    { url: '/', name: 'Home Page' },
    { url: '/upload', name: 'Upload Page' },
  ];

  pages.forEach(({ url, name }) => {
    describe(name, () => {
      beforeEach(() => {
        cy.visit(url);
      });

      it('should meet WCAG AA contrast requirements for all text elements', () => {
        // Get all text-containing elements
        const textSelectors = [
          'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
          'p', 'span', 'a', 'button', 'label',
          'li', 'td', 'th', 'div'
        ];

        textSelectors.forEach((selector) => {
          cy.get(selector).each(($el) => {
            // Skip if element has no text content
            const text = $el.text().trim();
            if (!text) return;

            // Get computed styles
            const color = $el.css('color');
            const backgroundColor = $el.css('background-color');
            const fontSize = $el.css('font-size');
            const fontWeight = $el.css('font-weight');

            // Parse colors
            const textRgb = parseRgb(color);
            const bgRgb = parseRgb(backgroundColor);

            // If background is transparent, try to get parent background
            let actualBgRgb = bgRgb;
            if (backgroundColor === 'rgba(0, 0, 0, 0)' || backgroundColor === 'transparent') {
              let parent = $el.parent();
              let attempts = 0;
              while (parent.length && attempts < 10) {
                const parentBg = parent.css('background-color');
                if (parentBg !== 'rgba(0, 0, 0, 0)' && parentBg !== 'transparent') {
                  actualBgRgb = parseRgb(parentBg);
                  break;
                }
                parent = parent.parent();
                attempts++;
              }
              
              // If still transparent, assume white background
              if (actualBgRgb[0] === 0 && actualBgRgb[1] === 0 && actualBgRgb[2] === 0) {
                actualBgRgb = [241, 241, 241]; // gov-gray background
              }
            }

            // Calculate contrast ratio
            const contrastRatio = getContrastRatio(textRgb, actualBgRgb);

            // Determine required ratio based on text size
            const large = isLargeText(fontSize, fontWeight);
            const requiredRatio = large ? 3.0 : 4.5;

            // Log for debugging
            cy.log(`Element: ${selector}, Text: "${text.substring(0, 30)}...", Contrast: ${contrastRatio.toFixed(2)}:1, Required: ${requiredRatio}:1, Large: ${large}`);

            // Assert contrast ratio meets requirements
            expect(contrastRatio, `${selector} with text "${text.substring(0, 30)}..." should have contrast ratio >= ${requiredRatio}:1 (actual: ${contrastRatio.toFixed(2)}:1)`).to.be.gte(requiredRatio);
          });
        });
      });

      it('should meet WCAG AA contrast requirements for buttons', () => {
        cy.get('button, a[role="button"]').each(($button) => {
          const text = $button.text().trim();
          if (!text) return;

          // Get computed styles
          const color = $button.css('color');
          const backgroundColor = $button.css('background-color');
          const fontSize = $button.css('font-size');
          const fontWeight = $button.css('font-weight');

          // Parse colors
          const textRgb = parseRgb(color);
          const bgRgb = parseRgb(backgroundColor);

          // Calculate contrast ratio
          const contrastRatio = getContrastRatio(textRgb, bgRgb);

          // Determine required ratio
          const large = isLargeText(fontSize, fontWeight);
          const requiredRatio = large ? 3.0 : 4.5;

          cy.log(`Button: "${text}", Contrast: ${contrastRatio.toFixed(2)}:1, Required: ${requiredRatio}:1`);

          // Assert contrast ratio meets requirements
          expect(contrastRatio, `Button "${text}" should have contrast ratio >= ${requiredRatio}:1 (actual: ${contrastRatio.toFixed(2)}:1)`).to.be.gte(requiredRatio);
        });
      });

      it('should meet WCAG AA contrast requirements for links', () => {
        cy.get('a:not([role="button"])').each(($link) => {
          const text = $link.text().trim();
          if (!text) return;

          // Get computed styles
          const color = $link.css('color');
          const backgroundColor = $link.css('background-color');
          const fontSize = $link.css('font-size');
          const fontWeight = $link.css('font-weight');

          // Parse colors
          const textRgb = parseRgb(color);
          
          // Get background color (may be from parent)
          let bgRgb = parseRgb(backgroundColor);
          if (backgroundColor === 'rgba(0, 0, 0, 0)' || backgroundColor === 'transparent') {
            let parent = $link.parent();
            let attempts = 0;
            while (parent.length && attempts < 10) {
              const parentBg = parent.css('background-color');
              if (parentBg !== 'rgba(0, 0, 0, 0)' && parentBg !== 'transparent') {
                bgRgb = parseRgb(parentBg);
                break;
              }
              parent = parent.parent();
              attempts++;
            }
            
            // Default to gov-gray
            if (bgRgb[0] === 0 && bgRgb[1] === 0 && bgRgb[2] === 0) {
              bgRgb = [241, 241, 241];
            }
          }

          // Calculate contrast ratio
          const contrastRatio = getContrastRatio(textRgb, bgRgb);

          // Determine required ratio
          const large = isLargeText(fontSize, fontWeight);
          const requiredRatio = large ? 3.0 : 4.5;

          cy.log(`Link: "${text}", Contrast: ${contrastRatio.toFixed(2)}:1, Required: ${requiredRatio}:1`);

          // Assert contrast ratio meets requirements
          expect(contrastRatio, `Link "${text}" should have contrast ratio >= ${requiredRatio}:1 (actual: ${contrastRatio.toFixed(2)}:1)`).to.be.gte(requiredRatio);
        });
      });
    });
  });

  // Test government color palette compliance
  describe('Government Color Palette', () => {
    it('should verify primary colors meet WCAG AA standards', () => {
      // Test color combinations used in the design
      const colorTests = [
        {
          name: 'White text on gov-blue-dark (#112e51)',
          text: [255, 255, 255],
          bg: [17, 46, 81],
          minRatio: 4.5,
        },
        {
          name: 'White text on gov-blue-medium (#0071bc)',
          text: [255, 255, 255],
          bg: [0, 113, 188],
          minRatio: 4.5,
        },
        {
          name: 'gov-text (#212121) on white',
          text: [33, 33, 33],
          bg: [255, 255, 255],
          minRatio: 4.5,
        },
        {
          name: 'gov-text (#212121) on gov-gray (#f1f1f1)',
          text: [33, 33, 33],
          bg: [241, 241, 241],
          minRatio: 4.5,
        },
        {
          name: 'gov-blue-medium (#0071bc) on gov-gray (#f1f1f1)',
          text: [0, 113, 188],
          bg: [241, 241, 241],
          minRatio: 4.5,
        },
        {
          name: 'gov-red (#e31c3d) on white',
          text: [227, 28, 61],
          bg: [255, 255, 255],
          minRatio: 4.5,
        },
      ];

      colorTests.forEach(({ name, text, bg, minRatio }) => {
        const contrastRatio = getContrastRatio(text, bg);
        cy.log(`${name}: ${contrastRatio.toFixed(2)}:1 (required: ${minRatio}:1)`);
        expect(contrastRatio, `${name} should have contrast ratio >= ${minRatio}:1`).to.be.gte(minRatio);
      });
    });
  });
});
