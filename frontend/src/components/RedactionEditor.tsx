'use client';

import { useState, useRef, useEffect } from 'react';
import { Document, Page } from 'react-pdf';
import 'react-pdf/dist/Page/AnnotationLayer.css';
import 'react-pdf/dist/Page/TextLayer.css';
import { RedactionArea } from '@/types';

// Import PDF.js configuration
import '@/lib/pdfConfig';

interface RedactionEditorProps {
  pdfUrl: string;
  onLoadSuccess?: (numPages: number) => void;
  onLoadError?: (error: Error) => void;
  onRedactionsChange?: (redactions: RedactionArea[]) => void;
}

export default function RedactionEditor({
  pdfUrl,
  onLoadSuccess,
  onLoadError,
  onRedactionsChange,
}: RedactionEditorProps) {
  const [numPages, setNumPages] = useState<number>(0);
  const [currentPage, setCurrentPage] = useState<number>(1);
  const [pageInput, setPageInput] = useState<string>('1');
  const [loading, setLoading] = useState<boolean>(true);
  const [zoom, setZoom] = useState<number>(1.0); // 1.0 = 100%
  
  // Redaction state
  const [redactions, setRedactions] = useState<RedactionArea[]>([]);
  const [isDrawing, setIsDrawing] = useState<boolean>(false);
  const [startPoint, setStartPoint] = useState<{ x: number; y: number } | null>(null);
  const [currentRect, setCurrentRect] = useState<{ x: number; y: number; width: number; height: number } | null>(null);
  const [hoveredRedactionIndex, setHoveredRedactionIndex] = useState<number>(-1);
  
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const pageContainerRef = useRef<HTMLDivElement>(null);

  const handleDocumentLoadSuccess = ({ numPages }: { numPages: number }) => {
    setNumPages(numPages);
    setLoading(false);
    if (onLoadSuccess) {
      onLoadSuccess(numPages);
    }
  };

  const handleDocumentLoadError = (error: Error) => {
    setLoading(false);
    console.error('Error loading PDF:', error);
    if (onLoadError) {
      onLoadError(error);
    }
  };

  const goToPreviousPage = () => {
    if (currentPage > 1) {
      const newPage = currentPage - 1;
      setCurrentPage(newPage);
      setPageInput(newPage.toString());
    }
  };

  const goToNextPage = () => {
    if (currentPage < numPages) {
      const newPage = currentPage + 1;
      setCurrentPage(newPage);
      setPageInput(newPage.toString());
    }
  };

  const handlePageInputChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setPageInput(e.target.value);
  };

  const handlePageInputSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const pageNumber = parseInt(pageInput, 10);
    if (!isNaN(pageNumber) && pageNumber >= 1 && pageNumber <= numPages) {
      setCurrentPage(pageNumber);
    } else {
      // Reset to current page if invalid
      setPageInput(currentPage.toString());
    }
  };

  const handleZoomIn = () => {
    setZoom((prevZoom) => Math.min(prevZoom + 0.1, 2.0)); // Max 200%
  };

  const handleZoomOut = () => {
    setZoom((prevZoom) => Math.max(prevZoom - 0.1, 0.5)); // Min 50%
  };

  const handleZoomReset = () => {
    setZoom(1.0); // Reset to 100%
  };

  const getZoomPercentage = () => {
    return Math.round(zoom * 100);
  };

  // Get canvas coordinates from mouse event
  const getCanvasCoordinates = (e: React.MouseEvent<HTMLCanvasElement>) => {
    const canvas = canvasRef.current;
    if (!canvas) return null;

    const rect = canvas.getBoundingClientRect();
    const x = e.clientX - rect.left;
    const y = e.clientY - rect.top;
    return { x, y };
  };

  // Handle mouse down - start drawing or delete redaction
  const handleMouseDown = (e: React.MouseEvent<HTMLCanvasElement>) => {
    const coords = getCanvasCoordinates(e);
    if (!coords) return;

    // Check if clicking on an existing redaction area
    const clickedRedactionIndex = redactions.findIndex((redaction) => {
      if (redaction.page !== currentPage) return false;
      
      return (
        coords.x >= redaction.x &&
        coords.x <= redaction.x + redaction.width &&
        coords.y >= redaction.y &&
        coords.y <= redaction.y + redaction.height
      );
    });

    if (clickedRedactionIndex !== -1) {
      // Delete the clicked redaction
      const updatedRedactions = redactions.filter((_, index) => index !== clickedRedactionIndex);
      setRedactions(updatedRedactions);
      
      if (onRedactionsChange) {
        onRedactionsChange(updatedRedactions);
      }
      return;
    }

    // Start drawing new redaction
    setIsDrawing(true);
    setStartPoint(coords);
    setCurrentRect(null);
  };

  // Handle mouse move - update current rectangle
  const handleMouseMove = (e: React.MouseEvent<HTMLCanvasElement>) => {
    const coords = getCanvasCoordinates(e);
    if (!coords) return;

    if (isDrawing && startPoint) {
      const width = coords.x - startPoint.x;
      const height = coords.y - startPoint.y;

      setCurrentRect({
        x: width >= 0 ? startPoint.x : coords.x,
        y: height >= 0 ? startPoint.y : coords.y,
        width: Math.abs(width),
        height: Math.abs(height),
      });
    } else {
      // Check if hovering over an existing redaction
      const hoveredIndex = redactions.findIndex((redaction) => {
        if (redaction.page !== currentPage) return false;
        
        return (
          coords.x >= redaction.x &&
          coords.x <= redaction.x + redaction.width &&
          coords.y >= redaction.y &&
          coords.y <= redaction.y + redaction.height
        );
      });

      setHoveredRedactionIndex(hoveredIndex);
    }
  };

  // Handle mouse up - finalize redaction area
  const handleMouseUp = (e: React.MouseEvent<HTMLCanvasElement>) => {
    if (!isDrawing || !startPoint) return;

    const coords = getCanvasCoordinates(e);
    if (!coords) return;

    const width = coords.x - startPoint.x;
    const height = coords.y - startPoint.y;

    // Only create redaction if there's a meaningful size (at least 5px in each dimension)
    if (Math.abs(width) >= 5 && Math.abs(height) >= 5) {
      const newRedaction: RedactionArea = {
        page: currentPage,
        x: width >= 0 ? startPoint.x : coords.x,
        y: height >= 0 ? startPoint.y : coords.y,
        width: Math.abs(width),
        height: Math.abs(height),
      };

      const updatedRedactions = [...redactions, newRedaction];
      setRedactions(updatedRedactions);
      
      if (onRedactionsChange) {
        onRedactionsChange(updatedRedactions);
      }
    }

    setIsDrawing(false);
    setStartPoint(null);
    setCurrentRect(null);
  };

  // Handle mouse leave - cancel drawing
  const handleMouseLeave = () => {
    if (isDrawing) {
      setIsDrawing(false);
      setStartPoint(null);
      setCurrentRect(null);
    }
  };

  // Redraw canvas with all redaction areas
  useEffect(() => {
    const canvas = canvasRef.current;
    const pageContainer = pageContainerRef.current;
    if (!canvas || !pageContainer) return;

    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    // Get the actual rendered PDF page dimensions
    const pdfPage = pageContainer.querySelector('.react-pdf__Page');
    if (!pdfPage) return;

    const pdfRect = pdfPage.getBoundingClientRect();
    const containerRect = pageContainer.getBoundingClientRect();

    // Set canvas size to match PDF page
    canvas.width = pdfRect.width;
    canvas.height = pdfRect.height;

    // Position canvas over PDF
    canvas.style.left = `${pdfRect.left - containerRect.left}px`;
    canvas.style.top = `${pdfRect.top - containerRect.top}px`;

    // Clear canvas
    ctx.clearRect(0, 0, canvas.width, canvas.height);

    // Draw existing redactions for current page
    redactions
      .filter((r) => r.page === currentPage)
      .forEach((redaction, index) => {
        const globalIndex = redactions.findIndex(r => r === redaction);
        const isHovered = globalIndex === hoveredRedactionIndex;
        
        // Use different opacity for hovered redaction
        ctx.fillStyle = isHovered ? 'rgba(0, 0, 0, 0.7)' : 'rgba(0, 0, 0, 0.5)';
        ctx.fillRect(redaction.x, redaction.y, redaction.width, redaction.height);
        
        // Draw border for hovered redaction
        if (isHovered) {
          ctx.strokeStyle = 'rgba(255, 0, 0, 0.8)';
          ctx.lineWidth = 2;
          ctx.strokeRect(redaction.x, redaction.y, redaction.width, redaction.height);
        }
      });

    // Draw current rectangle being drawn
    if (currentRect) {
      ctx.fillStyle = 'rgba(0, 0, 0, 0.5)';
      ctx.fillRect(currentRect.x, currentRect.y, currentRect.width, currentRect.height);
    }
  }, [redactions, currentRect, currentPage, zoom, hoveredRedactionIndex]);

  return (
    <div className="flex flex-col items-center">
      {/* Page Navigation Controls */}
      <div className="mb-4 flex items-center gap-4 bg-white px-6 py-3 rounded-lg shadow-md">
        <button
          onClick={goToPreviousPage}
          disabled={currentPage <= 1}
          className="px-4 py-2 bg-gov-blue-medium text-white rounded hover:bg-gov-blue-dark disabled:bg-gray-300 disabled:cursor-not-allowed transition-colors duration-200"
          aria-label="Previous page"
        >
          ← Previous
        </button>

        <div className="flex items-center gap-2">
          <span className="text-sm text-gov-text">Page</span>
          <form onSubmit={handlePageInputSubmit} className="flex items-center gap-2">
            <input
              type="text"
              value={pageInput}
              onChange={handlePageInputChange}
              className="w-16 px-2 py-1 border border-gray-300 rounded text-center focus:outline-none focus:ring-2 focus:ring-gov-blue-medium"
              aria-label="Page number"
            />
            <span className="text-sm text-gov-text">of {numPages || '...'}</span>
          </form>
        </div>

        <button
          onClick={goToNextPage}
          disabled={currentPage >= numPages}
          className="px-4 py-2 bg-gov-blue-medium text-white rounded hover:bg-gov-blue-dark disabled:bg-gray-300 disabled:cursor-not-allowed transition-colors duration-200"
          aria-label="Next page"
        >
          Next →
        </button>
      </div>

      {/* Zoom Controls */}
      <div className="mb-4 flex items-center gap-4 bg-white px-6 py-3 rounded-lg shadow-md">
        <button
          onClick={handleZoomOut}
          disabled={zoom <= 0.5}
          className="px-4 py-2 bg-gov-blue-medium text-white rounded hover:bg-gov-blue-dark disabled:bg-gray-300 disabled:cursor-not-allowed transition-colors duration-200"
          aria-label="Zoom out"
          title="Zoom out"
        >
          −
        </button>

        <button
          onClick={handleZoomReset}
          className="px-4 py-2 bg-white text-gov-blue-medium border border-gov-blue-medium rounded hover:bg-gov-blue-light transition-colors duration-200"
          aria-label="Reset zoom to 100%"
          title="Reset zoom"
        >
          {getZoomPercentage()}%
        </button>

        <button
          onClick={handleZoomIn}
          disabled={zoom >= 2.0}
          className="px-4 py-2 bg-gov-blue-medium text-white rounded hover:bg-gov-blue-dark disabled:bg-gray-300 disabled:cursor-not-allowed transition-colors duration-200"
          aria-label="Zoom in"
          title="Zoom in"
        >
          +
        </button>
      </div>

      {/* Redaction Counter */}
      <div className="mb-4 bg-white px-6 py-3 rounded-lg shadow-md">
        <span className="text-sm text-gov-text">
          <span className="font-semibold">Redaction Areas:</span> {redactions.length}
        </span>
      </div>

      {/* PDF Document Display with Canvas Overlay */}
      <div className="bg-white rounded-lg shadow-lg p-4">
        {loading && (
          <div className="flex items-center justify-center py-12">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-gov-blue-medium"></div>
          </div>
        )}

        <div ref={pageContainerRef} className="relative">
          <Document
            file={pdfUrl}
            onLoadSuccess={handleDocumentLoadSuccess}
            onLoadError={handleDocumentLoadError}
            loading={
              <div className="flex items-center justify-center py-12">
                <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-gov-blue-medium"></div>
              </div>
            }
            error={
              <div className="text-center py-12">
                <svg
                  className="mx-auto h-12 w-12 text-gov-red mb-4"
                  fill="none"
                  viewBox="0 0 24 24"
                  stroke="currentColor"
                >
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    strokeWidth={2}
                    d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z"
                  />
                </svg>
                <p className="text-gov-red font-semibold">Failed to load PDF</p>
                <p className="text-sm text-gov-text mt-2">
                  Please try again or upload a different file.
                </p>
              </div>
            }
          >
            <Page
              pageNumber={currentPage}
              renderTextLayer={true}
              renderAnnotationLayer={true}
              className="max-w-full"
              width={800 * zoom}
            />
          </Document>

          {/* Canvas overlay for drawing redaction areas */}
          <canvas
            ref={canvasRef}
            className="absolute top-0 left-0"
            onMouseDown={handleMouseDown}
            onMouseMove={handleMouseMove}
            onMouseUp={handleMouseUp}
            onMouseLeave={handleMouseLeave}
            style={{ 
              pointerEvents: 'auto',
              cursor: hoveredRedactionIndex !== -1 ? 'pointer' : 'crosshair'
            }}
          />
        </div>
      </div>

      {/* Page Info */}
      {numPages > 0 && (
        <div className="mt-4 text-sm text-gov-text">
          Viewing page {currentPage} of {numPages}
        </div>
      )}
    </div>
  );
}
