'use client';

import { useState } from 'react';
import { Document, Page } from 'react-pdf';
import 'react-pdf/dist/Page/AnnotationLayer.css';
import 'react-pdf/dist/Page/TextLayer.css';

// Import PDF.js configuration
import '@/lib/pdfConfig';

interface PDFViewerProps {
  pdfUrl: string;
  onLoadSuccess?: (numPages: number) => void;
  onLoadError?: (error: Error) => void;
}

export default function PDFViewer({ pdfUrl, onLoadSuccess, onLoadError }: PDFViewerProps) {
  const [numPages, setNumPages] = useState<number>(0);
  const [currentPage, setCurrentPage] = useState<number>(1);
  const [pageInput, setPageInput] = useState<string>('1');
  const [loading, setLoading] = useState<boolean>(true);
  const [zoom, setZoom] = useState<number>(1.0); // 1.0 = 100%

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

      {/* PDF Document Display */}
      <div className="bg-white rounded-lg shadow-lg p-4">
        {loading && (
          <div className="flex items-center justify-center py-12">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-gov-blue-medium"></div>
          </div>
        )}
        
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
              <p className="text-sm text-gov-text mt-2">Please try again or upload a different file.</p>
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
