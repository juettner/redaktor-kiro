'use client';

import React from 'react';

export type ErrorType = 'FILE_TYPE' | 'FILE_SIZE' | 'NETWORK' | 'SERVER' | 'PROCESSING' | 'VALIDATION' | 'NOT_FOUND';

export interface ErrorDisplayProps {
  error: string;
  type?: ErrorType;
  onRetry?: () => void;
  onDismiss?: () => void;
  className?: string;
}

/**
 * ErrorDisplay component for showing user-friendly error messages
 * Implements Requirements 1.5, 4.4, 8.3, 10.1, 10.2
 */
export default function ErrorDisplay({
  error,
  type = 'SERVER',
  onRetry,
  onDismiss,
  className = '',
}: ErrorDisplayProps) {
  const isRetryable = type === 'NETWORK' || type === 'SERVER';

  return (
    <div
      className={`p-4 bg-red-50 border-l-4 border-gov-red rounded-lg ${className}`}
      role="alert"
      aria-live="assertive"
    >
      <div className="flex">
        <div className="flex-shrink-0">
          <svg
            className="h-5 w-5 text-gov-red"
            viewBox="0 0 20 20"
            fill="currentColor"
            aria-hidden="true"
          >
            <path
              fillRule="evenodd"
              d="M10 18a8 8 0 100-16 8 8 0 000 16zM8.707 7.293a1 1 0 00-1.414 1.414L8.586 10l-1.293 1.293a1 1 0 101.414 1.414L10 11.414l1.293 1.293a1 1 0 001.414-1.414L11.414 10l1.293-1.293a1 1 0 00-1.414-1.414L10 8.586 8.707 7.293z"
              clipRule="evenodd"
            />
          </svg>
        </div>
        <div className="ml-3 flex-1">
          <p className="text-sm font-semibold text-gov-red">{error}</p>
          <div className="mt-2 flex gap-3">
            {isRetryable && onRetry && (
              <button
                onClick={onRetry}
                className="text-sm font-semibold text-gov-blue-medium hover:text-gov-blue-dark transition-colors focus:outline-none focus:underline"
                aria-label="Retry the failed operation"
              >
                Try Again →
              </button>
            )}
            {onDismiss && (
              <button
                onClick={onDismiss}
                className="text-sm font-semibold text-gray-600 hover:text-gray-800 transition-colors focus:outline-none focus:underline"
                aria-label="Dismiss error message"
              >
                Dismiss
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
