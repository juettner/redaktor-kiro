'use client';

import { useState, useEffect, Suspense } from 'react';
import { useSearchParams } from 'next/navigation';
import LoadingSpinner from '@/components/LoadingSpinner';

function CompletionContent() {
  const searchParams = useSearchParams();
  const shareableLink = searchParams.get('link');
  
  const [copied, setCopied] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!shareableLink) {
      setError('No shareable link provided');
    }
  }, [shareableLink]);

  const handleCopyLink = async () => {
    if (!shareableLink) return;

    try {
      await navigator.clipboard.writeText(shareableLink);
      setCopied(true);
      setTimeout(() => setCopied(false), 3000);
    } catch (err) {
      console.error('Failed to copy link:', err);
      alert('Failed to copy link. Please copy it manually.');
    }
  };

  if (error || !shareableLink) {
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
              No Shareable Link
            </h2>
            <p className="text-gov-text mb-6">
              {error || 'No shareable link was provided. Please complete the redaction process first.'}
            </p>
            <a
              href="/upload"
              className="inline-block bg-gov-blue-medium hover:bg-gov-blue-dark text-white font-semibold px-6 py-3 rounded-lg transition-colors duration-200"
            >
              Upload New PDF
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
      <div className="max-w-gov mx-auto px-4 py-12" id="main-content">
        {/* Success Header */}
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center w-16 h-16 bg-gov-success rounded-full mb-4">
            <svg
              className="w-8 h-8 text-white"
              fill="none"
              viewBox="0 0 24 24"
              stroke="currentColor"
            >
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M5 13l4 4L19 7"
              />
            </svg>
          </div>
          <h1 className="text-3xl font-semibold text-gov-blue-dark mb-2">
            Your PDF Has Been Redacted
          </h1>
          <p className="text-lg text-gov-text">
            Your redacted PDF is ready to share
          </p>
        </div>

        {/* Shareable Link Section */}
        <div className="bg-white rounded-lg shadow-md p-8 mb-6" role="region" aria-labelledby="shareable-link-heading">
          <h2 className="text-xl font-semibold text-gov-blue-dark mb-4" id="shareable-link-heading">
            Shareable Link
          </h2>
          <p className="text-sm text-gov-text mb-4">
            Share this link to provide access to your redacted PDF. 
            The link provides access to the redacted version only.
          </p>
          
          <div className="flex items-center gap-3 mb-4">
            <input
              type="text"
              value={shareableLink}
              readOnly
              className="flex-1 px-4 py-3 border border-gray-300 rounded-lg bg-gov-gray text-gov-text font-mono text-sm"
              aria-label="Shareable link URL"
            />
            <button
              onClick={handleCopyLink}
              className="bg-gov-blue-medium hover:bg-gov-blue-dark text-white font-semibold px-6 py-3 rounded-lg transition-colors duration-200 whitespace-nowrap"
              aria-label="Copy shareable link to clipboard"
            >
              {copied ? (
                <span className="flex items-center gap-2">
                  <svg className="w-5 h-5" fill="currentColor" viewBox="0 0 20 20">
                    <path fillRule="evenodd" d="M16.707 5.293a1 1 0 010 1.414l-8 8a1 1 0 01-1.414 0l-4-4a1 1 0 011.414-1.414L8 12.586l7.293-7.293a1 1 0 011.414 0z" clipRule="evenodd" />
                  </svg>
                  Copied!
                </span>
              ) : (
                'Copy Link'
              )}
            </button>
          </div>

          {copied && (
            <div className="p-3 bg-green-50 border border-gov-success rounded-lg">
              <p className="text-sm text-gov-success font-semibold">
                Link copied to clipboard!
              </p>
            </div>
          )}
        </div>

        {/* Privacy Information */}
        <div className="bg-white rounded-lg shadow-md p-6 mb-6" role="region" aria-labelledby="privacy-info-heading">
          <h3 className="font-semibold text-gov-blue-dark mb-3" id="privacy-info-heading">
            Security & Privacy
          </h3>
          <div className="space-y-3 text-sm text-gov-text">
            <div className="flex items-start">
              <svg className="h-5 w-5 text-gov-success mr-2 flex-shrink-0 mt-0.5" fill="currentColor" viewBox="0 0 20 20">
                <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clipRule="evenodd" />
              </svg>
              <p>
                <strong>Redacted Content:</strong> The shareable link provides access to the redacted version only. 
                Sensitive information has been permanently removed.
              </p>
            </div>
            <div className="flex items-start">
              <svg className="h-5 w-5 text-gov-success mr-2 flex-shrink-0 mt-0.5" fill="currentColor" viewBox="0 0 20 20">
                <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clipRule="evenodd" />
              </svg>
              <p>
                <strong>Original File Security:</strong> Your original file remains secure and is never exposed through the shareable link.
              </p>
            </div>
            <div className="flex items-start">
              <svg className="h-5 w-5 text-gov-success mr-2 flex-shrink-0 mt-0.5" fill="currentColor" viewBox="0 0 20 20">
                <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clipRule="evenodd" />
              </svg>
              <p>
                <strong>Persistent Link:</strong> This link will remain valid indefinitely and can be shared multiple times.
              </p>
            </div>
            <div className="flex items-start">
              <svg className="h-5 w-5 text-gov-success mr-2 flex-shrink-0 mt-0.5" fill="currentColor" viewBox="0 0 20 20">
                <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clipRule="evenodd" />
              </svg>
              <p>
                <strong>Encrypted Storage:</strong> Your redacted PDF is stored with encryption at rest and served over secure connections.
              </p>
            </div>
          </div>
        </div>

        {/* Action Buttons */}
        <div className="flex flex-col sm:flex-row gap-4 justify-center">
          <a
            href={shareableLink}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-block text-center bg-white hover:bg-gray-50 text-gov-blue-medium border-2 border-gov-blue-medium font-semibold px-6 py-3 rounded-lg transition-colors duration-200"
          >
            View Redacted PDF
          </a>
          <a
            href="/upload"
            className="inline-block text-center bg-gov-blue-medium hover:bg-gov-blue-dark text-white font-semibold px-6 py-3 rounded-lg transition-colors duration-200"
          >
            Redact Another PDF
          </a>
        </div>

        {/* Footer */}
        <div className="mt-8 text-center">
          <a href="/" className="text-gov-blue-medium hover:text-gov-blue-dark font-semibold text-sm">
            ← Back to Home
          </a>
        </div>
      </div>
    </main>
  );
}

export default function CompletionPage() {
  return (
    <Suspense fallback={
      <main className="min-h-screen bg-gov-gray flex items-center justify-center">
        <LoadingSpinner message="Loading..." size="large" />
      </main>
    }>
      <CompletionContent />
    </Suspense>
  );
}
