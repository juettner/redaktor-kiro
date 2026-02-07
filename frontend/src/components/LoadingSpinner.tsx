'use client';

import React from 'react';

export interface LoadingSpinnerProps {
  message?: string;
  size?: 'small' | 'medium' | 'large';
  className?: string;
}

/**
 * LoadingSpinner component for displaying loading indicators during operations
 * Implements Requirements 8.3
 */
export default function LoadingSpinner({
  message = 'Loading...',
  size = 'medium',
  className = '',
}: LoadingSpinnerProps) {
  const sizeClasses = {
    small: 'h-6 w-6 border-2',
    medium: 'h-12 w-12 border-b-2',
    large: 'h-16 w-16 border-b-4',
  };

  return (
    <div className={`text-center ${className}`} role="status" aria-live="polite">
      <div
        className={`animate-spin rounded-full border-gov-blue-medium mx-auto mb-4 ${sizeClasses[size]}`}
        aria-hidden="true"
      />
      <p className="text-gov-text">{message}</p>
      <span className="sr-only">{message}</span>
    </div>
  );
}
