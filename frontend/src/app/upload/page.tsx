'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import { pdfApi } from '@/lib/api';
import { ErrorHandler } from '@/lib/errorHandler';
import ErrorDisplay from '@/components/ErrorDisplay';
import type { ErrorType } from '@/components/ErrorDisplay';

export default function UploadPage() {
  const router = useRouter();
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [errorType, setErrorType] = useState<ErrorType>('SERVER');
  const [uploadProgress, setUploadProgress] = useState(0);
  const [isDragging, setIsDragging] = useState(false);

  const handleFileSelect = (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    setError(null);

    if (!file) {
      setSelectedFile(null);
      return;
    }

    const validationError = ErrorHandler.validateFile(file);
    if (validationError) {
      setError(validationError.message);
      setErrorType(validationError.type);
      setSelectedFile(null);
      return;
    }

    setSelectedFile(file);
  };

  const handleDrop = (event: React.DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setIsDragging(false);
    
    const file = event.dataTransfer.files?.[0];

    if (!file) return;

    const validationError = ErrorHandler.validateFile(file);
    if (validationError) {
      setError(validationError.message);
      setErrorType(validationError.type);
      setSelectedFile(null);
      return;
    }

    setSelectedFile(file);
    setError(null);
  };

  const handleDragOver = (event: React.DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setIsDragging(true);
  };

  const handleDragLeave = (event: React.DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setIsDragging(false);
  };

  const handleUpload = async () => {
    if (!selectedFile) return;

    setUploading(true);
    setError(null);
    setUploadProgress(0);
    
    try {
      // Upload PDF with progress tracking
      const response = await pdfApi.uploadPdf(selectedFile, (progress) => {
        setUploadProgress(progress);
      });

      // Navigate to editor with PDF ID
      router.push(`/editor?pdfId=${response.pdfId}`);
      
    } catch (err) {
      console.error('Upload error:', err);
      
      // Parse error using ErrorHandler
      const errorInfo = ErrorHandler.parseUploadError(err);
      setError(errorInfo.message);
      setErrorType(errorInfo.type);
      setUploadProgress(0);
    } finally {
      setUploading(false);
    }
  };

  const handleRetry = () => {
    setError(null);
    setUploadProgress(0);
    if (selectedFile) {
      handleUpload();
    }
  };

  return (
    <main className="min-h-screen bg-gov-gray">
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>
      <div className="max-w-gov mx-auto px-4 py-12" id="main-content">
        {/* Header */}
        <div className="mb-8">
          <h1 className="text-3xl font-semibold mb-2 text-gov-blue-dark">
            Upload PDF Document
          </h1>
          <p className="text-gov-text" role="doc-subtitle">
            Select a PDF file to begin the redaction process
          </p>
        </div>

        {/* Privacy Assurance */}
        <div className="bg-blue-50 border-l-4 border-gov-blue-medium rounded-lg p-4 mb-6" role="note" aria-label="Security information">
          <div className="flex">
            <div className="flex-shrink-0">
              <svg className="h-5 w-5 text-gov-blue-medium" viewBox="0 0 20 20" fill="currentColor">
                <path fillRule="evenodd" d="M5 9V7a5 5 0 0110 0v2a2 2 0 012 2v5a2 2 0 01-2 2H5a2 2 0 01-2-2v-5a2 2 0 012-2zm8-2v2H7V7a3 3 0 016 0z" clipRule="evenodd" />
              </svg>
            </div>
            <div className="ml-3">
              <p className="text-sm text-gov-blue-dark mb-2">
                <strong>Your documents are secure.</strong> Files are encrypted during upload and storage. 
                We use industry-standard security practices to protect your data.
              </p>
              <p className="text-sm text-gov-blue-dark">
                <strong>Data Retention:</strong> Your original and redacted PDFs are stored securely with encryption. 
                Files remain available through shareable links indefinitely. We do not access or analyze your document contents.
              </p>
            </div>
          </div>
        </div>

        {/* Upload Area */}
        <div className="bg-white rounded-lg shadow-md p-8 mb-6" role="region" aria-labelledby="upload-heading">
          <h2 id="upload-heading" className="sr-only">Upload PDF file</h2>
          <div
            onDrop={handleDrop}
            onDragOver={handleDragOver}
            onDragLeave={handleDragLeave}
            className={`border-2 border-dashed rounded-lg p-12 text-center transition-all duration-200 ${
              isDragging 
                ? 'border-gov-blue-medium bg-blue-50 scale-[1.02]' 
                : 'border-gray-300 hover:border-gov-blue-medium'
            }`}
          >
            <svg
              className={`mx-auto h-12 w-12 mb-4 transition-colors ${
                isDragging ? 'text-gov-blue-medium' : 'text-gray-400'
              }`}
              stroke="currentColor"
              fill="none"
              viewBox="0 0 48 48"
              aria-hidden="true"
            >
              <path
                d="M28 8H12a4 4 0 00-4 4v20m32-12v8m0 0v8a4 4 0 01-4 4H12a4 4 0 01-4-4v-4m32-4l-3.172-3.172a4 4 0 00-5.656 0L28 28M8 32l9.172-9.172a4 4 0 015.656 0L28 28m0 0l4 4m4-24h8m-4-4v8m-12 4h.02"
                strokeWidth={2}
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
            
            <div className="mb-4">
              <label
                htmlFor="file-upload"
                className="cursor-pointer bg-gov-blue-medium hover:bg-gov-blue-dark text-white font-semibold px-6 py-3 rounded-lg inline-block transition-colors duration-200 disabled:opacity-50 disabled:cursor-not-allowed focus-within:ring-2 focus-within:ring-gov-blue-medium focus-within:ring-offset-2"
              >
                Select PDF File
              </label>
              <input
                id="file-upload"
                name="file-upload"
                type="file"
                accept=".pdf,application/pdf"
                className="sr-only"
                onChange={handleFileSelect}
                disabled={uploading}
                aria-label="Select PDF file for upload"
              />
            </div>
            
            <p className="text-sm text-gray-600">
              or drag and drop your PDF file here
            </p>
          </div>

          {/* Selected File Info */}
          {selectedFile && (
            <div className="mt-6 p-4 bg-gov-gray rounded-lg">
              <div className="flex items-center justify-between">
                <div className="flex items-center">
                  <svg className="h-8 w-8 text-gov-red mr-3" fill="currentColor" viewBox="0 0 20 20">
                    <path fillRule="evenodd" d="M4 4a2 2 0 012-2h4.586A2 2 0 0112 2.586L15.414 6A2 2 0 0116 7.414V16a2 2 0 01-2 2H6a2 2 0 01-2-2V4zm2 6a1 1 0 011-1h6a1 1 0 110 2H7a1 1 0 01-1-1zm1 3a1 1 0 100 2h6a1 1 0 100-2H7z" clipRule="evenodd" />
                  </svg>
                  <div>
                    <p className="font-semibold text-gov-text">{selectedFile.name}</p>
                    <p className="text-sm text-gray-600">
                      {(selectedFile.size / 1024 / 1024).toFixed(2)} MB
                    </p>
                  </div>
                </div>
                {!uploading && (
                  <button
                    onClick={() => {
                      setSelectedFile(null);
                      setError(null);
                    }}
                    className="text-gov-red hover:text-red-700 font-semibold transition-colors"
                    aria-label="Remove selected file"
                  >
                    Remove
                  </button>
                )}
              </div>
            </div>
          )}

          {/* Upload Progress */}
          {uploading && (
            <div className="mt-6">
              <div className="flex items-center justify-between mb-2">
                <span className="text-sm font-semibold text-gov-text">
                  Uploading...
                </span>
                <span className="text-sm font-semibold text-gov-text">
                  {uploadProgress}%
                </span>
              </div>
              <div className="w-full bg-gray-200 rounded-full h-2.5 overflow-hidden">
                <div
                  className="bg-gov-blue-medium h-2.5 rounded-full transition-all duration-300 ease-out"
                  style={{ width: `${uploadProgress}%` }}
                  role="progressbar"
                  aria-valuenow={uploadProgress}
                  aria-valuemin={0}
                  aria-valuemax={100}
                />
              </div>
              <p className="text-xs text-gray-600 mt-2">
                Please wait while your file is being uploaded securely...
              </p>
            </div>
          )}

          {/* Error Message */}
          {error && (
            <ErrorDisplay
              error={error}
              type={errorType}
              onRetry={errorType === 'NETWORK' || errorType === 'SERVER' ? handleRetry : undefined}
              onDismiss={() => setError(null)}
              className="mt-6"
            />
          )}

          {/* Upload Button */}
          {selectedFile && !uploading && (
            <div className="mt-6">
              <button
                onClick={handleUpload}
                className="w-full bg-gov-blue-medium hover:bg-gov-blue-dark text-white font-semibold px-6 py-3 rounded-lg transition-colors duration-200 focus:outline-none focus:ring-2 focus:ring-gov-blue-medium focus:ring-offset-2"
                aria-label="Upload PDF and continue to editor"
              >
                Upload and Continue
              </button>
            </div>
          )}
        </div>

        {/* Requirements */}
        <div className="bg-white rounded-lg shadow-md p-6">
          <h3 className="font-semibold text-gov-blue-dark mb-3">File Requirements</h3>
          <ul className="space-y-2 text-sm text-gov-text">
            <li className="flex items-start">
              <svg className="h-5 w-5 text-gov-success mr-2 flex-shrink-0 mt-0.5" fill="currentColor" viewBox="0 0 20 20">
                <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clipRule="evenodd" />
              </svg>
              <span>PDF files only</span>
            </li>
            <li className="flex items-start">
              <svg className="h-5 w-5 text-gov-success mr-2 flex-shrink-0 mt-0.5" fill="currentColor" viewBox="0 0 20 20">
                <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clipRule="evenodd" />
              </svg>
              <span>Maximum file size: 50MB</span>
            </li>
            <li className="flex items-start">
              <svg className="h-5 w-5 text-gov-success mr-2 flex-shrink-0 mt-0.5" fill="currentColor" viewBox="0 0 20 20">
                <path fillRule="evenodd" d="M10 18a8 8 0 100-16 8 8 0 000 16zm3.707-9.293a1 1 0 00-1.414-1.414L9 10.586 7.707 9.293a1 1 0 00-1.414 1.414l2 2a1 1 0 001.414 0l4-4z" clipRule="evenodd" />
              </svg>
              <span>Files are encrypted during upload and storage</span>
            </li>
          </ul>
        </div>

        {/* Back Link */}
        <div className="mt-6 text-center">
          <a 
            href="/" 
            className="text-gov-blue-medium hover:text-gov-blue-dark font-semibold transition-colors focus:outline-none focus:underline"
          >
            ← Back to Home
          </a>
        </div>
      </div>
    </main>
  );
}
