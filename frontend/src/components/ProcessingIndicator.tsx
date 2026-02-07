'use client';

import React from 'react';

export interface ProcessingIndicatorProps {
  title?: string;
  message?: string;
  estimatedTime?: string;
  className?: string;
}

/**
 * ProcessingIndicator component for displaying processing status during operations
 * Implements Requirements 4.4, 8.3
 */
export default function ProcessingIndicator({
  title = 'Processing',
  message = 'Please wait while we process your request...',
  estimatedTime,
  className = '',
}: ProcessingIndicatorProps) {
  return (
    <div className={`text-center py-8 ${className}`} role="status" aria-live="polite">
      <div
        className="animate-spin rounded-full h-16 w-16 border-b-4 border-gov-blue-medium mx-auto mb-4"
        aria-hidden="true"
      />
      <h3 className="text-xl font-semibold text-gov-blue-dark mb-2">{title}</h3>
      <p className="text-gov-text">{message}</p>
      {estimatedTime && (
        <p className="text-sm text-gov-text mt-2">
          Estimated time: {estimatedTime}
        </p>
      )}
      <span className="sr-only">{title}. {message}</span>
    </div>
  );
}
