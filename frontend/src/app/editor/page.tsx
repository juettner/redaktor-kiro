'use client';

import { useState, useEffect, Suspense } from 'react';
import { useSearchParams, useRouter } from 'next/navigation';
import RedactionEditor from '@/components/RedactionEditor';
import ErrorDisplay from '@/components/ErrorDisplay';
import ProcessingIndicator from '@/components/ProcessingIndicator';
import LoadingSpinner from '@/components/LoadingSpinner';
import { pdfApi, PdfMetadata } from '@/lib/api';
import { ErrorHandler } from '@/lib/errorHandler';
import { RedactionArea } from '@/types';
import type { ErrorType } from '@/components/ErrorDisplay';

function EditorContent() {
  const searchParams = useSearchParams();
  const router = useRouter();
  const pdfId = searchParams.get('pdfId');

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [errorType, setErrorType] = useState<ErrorType>('SERVER');
  const [pdfMetadata, setPdfMetadata] = useState<PdfMetadata | null>(null);
  const [numPages, setNumPages] = useState<number>(0);
  const [redactions, setRedactions] = useState<RedactionArea[]>([]);
  const [isProcessing, setIsProcessing] = useState(false);
  const [processingError, setProcessingError] = useState<string | null>(null);
  const [processingErrorType, setProcessingErrorType] = useState<ErrorType>('SERVER');

  useEffect(() => {
    if (!pdfId) {
      setError('No PDF ID provided');
      setLoading(false);
      return;
    }

    // Load PDF metadata from backend
    const loadPdfMetadata = async () => {
      try {
        setLoading(true);
        const metadata = await pdfApi.getPdfMetadata(pdfId);
        setPdfMetadata(metadata);
        setError(null);
      } catch (err) {
        console.error('Error loading PDF metadata:', err);
        const errorInfo = ErrorHandler.parseApiError(err);
        setError(errorInfo.message);
        setErrorType(errorInfo.type);
      } finally {
        setLoading(false);
      }
    };

    loadPdfMetadata();
  }, [pdfId]);

  const handlePdfLoadSuccess = (pages: number) => {
    setNumPages(pages);
  };

  const handlePdfLoadError = (err: Error) => {
    console.error('PDF load error:', err);
    setError('Failed to render PDF. The file may be corrupted.');
  };

  const handleRedactionsChange = (updatedRedactions: RedactionArea[]) => {
    setRedactions(updatedRedactions);
  };

  const handleSubmitRedactions = async () => {
    if (!pdfId || redactions.length === 0) return;

    try {
      setIsProcessing(true);
      setProcessingError(null);

      // Convert canvas coordinates to PDF coordinates
      // The backend expects coordinates in canvas space (top-left origin)
      // and will handle the conversion to PDF space (bottom-left origin)
      const redactionsToSubmit = redactions.map(redaction => ({
        page: redaction.page,
        x: redaction.x,
        y: redaction.y,
        width: redaction.width,
        height: redaction.height,
      }));

      // Call API to process redactions
      const result = await pdfApi.processRedactions(pdfId, redactionsToSubmit);
      
      // Navigate to completion page with shareable link
      router.push(`/completion?link=${encodeURIComponent(result.shareableLink)}`);
      
    } catch (err) {
      console.error('Error processing redactions:', err);
      
      // Parse error using ErrorHandler
      const errorInfo = ErrorHandler.parseProcessingError(err);
      setProcessingError(errorInfo.message);
      setProcessingErrorType(errorInfo.type);
    } finally {
      setIsProcessing(false);
    }
  };

  if (loading) {
    return (
      <main className="min-h-screen bg-gov-gray flex items-center justify-center">
        <LoadingSpinner message="Loading PDF..." size="large" />
      </main>
    );
  }

  if (error || !pdfId) {
    return (
      <main className="min-h-screen bg-gov-gray flex items-center justify-center">
        <div className="max-w-md mx-auto px-4">
          <div className="bg-white rounded-lg shadow-md p-8 text-center">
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
            <h2 className="text-xl font-semibold text-gov-blue-dark mb-2">
              Error Loading PDF
            </h2>
            <p className="text-gov-text mb-6">
              {error || 'No PDF ID provided. Please upload a PDF first.'}
            </p>
            <a
              href="/upload"
              className="inline-block bg-gov-blue-medium hover:bg-gov-blue-dark text-white font-semibold px-6 py-3 rounded-lg transition-colors duration-200"
            >
              Upload PDF
            </a>
          </div>
        </div>
      </main>
    );
  }

  return (
    <main className="min-h-screen bg-gov-gray">
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>
      <div className="max-w-gov mx-auto px-4 py-6" id="main-content">
        {/* Header */}
        <div className="mb-6 flex items-center justify-between">
          <div>
            <h1 className="text-2xl font-semibold text-gov-blue-dark">
              Redaction Editor
            </h1>
            <p className="text-sm text-gov-text" role="doc-subtitle">
              Click and drag to mark areas for redaction
            </p>
          </div>
          <a
            href="/upload"
            className="text-gov-blue-medium hover:text-gov-blue-dark font-semibold"
          >
            ← Upload New PDF
          </a>
        </div>

        {/* PDF Metadata Info */}
        {pdfMetadata && (
          <div className="mb-4 bg-white rounded-lg shadow-md p-4" role="region" aria-label="PDF document information">
            <div className="flex items-center justify-between text-sm text-gov-text">
              <div>
                <span className="font-semibold">Pages:</span> {numPages || pdfMetadata.pageCount || '...'}
              </div>
              <div>
                <span className="font-semibold">File Size:</span>{' '}
                {(pdfMetadata.fileSize / 1024 / 1024).toFixed(2)} MB
              </div>
              <div>
                <span className="font-semibold">PDF ID:</span> {pdfId}
              </div>
            </div>
          </div>
        )}

        {/* PDF Viewer */}
        <div className="bg-gov-gray rounded-lg p-4">
          {pdfMetadata && pdfMetadata.s3Url && (
            <RedactionEditor
              pdfUrl={pdfMetadata.s3Url}
              onLoadSuccess={handlePdfLoadSuccess}
              onLoadError={handlePdfLoadError}
              onRedactionsChange={handleRedactionsChange}
            />
          )}
        </div>

        {/* Instructions Panel */}
        <div className="mt-6 bg-white rounded-lg shadow-md p-6" role="region" aria-labelledby="instructions-heading">
          <h3 className="font-semibold text-gov-blue-dark mb-3" id="instructions-heading">
            How to Use the Redaction Editor
          </h3>
          <ol className="space-y-2 text-sm text-gov-text list-decimal list-inside">
            <li>View your PDF document in the viewer above</li>
            <li>Navigate between pages using the page controls</li>
            <li>Use zoom controls to adjust the view (50% - 200%)</li>
            <li>Click and drag on the PDF to create redaction areas</li>
            <li>Redaction areas appear as semi-transparent black rectangles</li>
            <li>Click on existing redaction areas to delete them</li>
            <li>Redaction areas are preserved when navigating between pages</li>
            <li>When finished, click &quot;Apply Redactions&quot; to process your PDF</li>
            <li>Receive a shareable link to your redacted PDF</li>
          </ol>
        </div>

        {/* Submit Button and Processing UI */}
        <div className="mt-6 bg-white rounded-lg shadow-md p-6">
          {processingError && (
            <ErrorDisplay
              error={processingError}
              type={processingErrorType}
              onRetry={handleSubmitRedactions}
              onDismiss={() => setProcessingError(null)}
              className="mb-4"
            />
          )}

          {isProcessing ? (
            <ProcessingIndicator
              title="Processing Your Redactions"
              message="Please wait while we apply your redactions to the PDF..."
              estimatedTime="This may take a few moments depending on the file size"
            />
          ) : (
            <div className="text-center">
              <h3 className="text-lg font-semibold text-gov-blue-dark mb-2">
                Ready to Apply Redactions
              </h3>
              <p className="text-sm text-gov-text mb-4">
                {redactions.length === 0
                  ? 'Create at least one redaction area to continue'
                  : `You have marked ${redactions.length} area${redactions.length === 1 ? '' : 's'} for redaction`}
              </p>
              <button
                onClick={handleSubmitRedactions}
                disabled={redactions.length === 0}
                className="px-8 py-3 bg-gov-blue-medium text-white font-semibold rounded-lg hover:bg-gov-blue-dark disabled:bg-gray-300 disabled:cursor-not-allowed transition-colors duration-200 shadow-md"
              >
                {redactions.length === 0 ? 'No Redactions to Apply' : 'Apply Redactions'}
              </button>
              {redactions.length === 0 && (
                <p className="text-xs text-gov-text mt-2">
                  Click and drag on the PDF above to create redaction areas
                </p>
              )}
            </div>
          )}
        </div>
      </div>
    </main>
  );
}

export default function EditorPage() {
  return (
    <Suspense fallback={
      <main className="min-h-screen bg-gov-gray flex items-center justify-center">
        <LoadingSpinner message="Loading..." size="large" />
      </main>
    }>
      <EditorContent />
    </Suspense>
  );
}
