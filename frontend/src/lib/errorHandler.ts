import { AxiosError } from 'axios';

export type ErrorType = 'FILE_TYPE' | 'FILE_SIZE' | 'NETWORK' | 'SERVER' | 'PROCESSING' | 'VALIDATION' | 'NOT_FOUND';

export interface ErrorInfo {
  message: string;
  type: ErrorType;
  isRetryable: boolean;
}

/**
 * Error handler utility for categorizing and formatting errors
 * Implements Requirements 10.1, 10.2
 */
export class ErrorHandler {
  /**
   * Parse and categorize an error from API calls
   */
  static parseApiError(error: unknown): ErrorInfo {
    // Network errors (no response from server)
    if (error instanceof AxiosError) {
      if (error.code === 'ERR_NETWORK' || !error.response) {
        return {
          message: 'Upload failed due to network issues. Please check your connection and try again',
          type: 'NETWORK',
          isRetryable: true,
        };
      }

      // HTTP status code errors
      const status = error.response?.status;
      const serverMessage = error.response?.data?.message;

      switch (status) {
        case 400:
          // Validation errors
          return {
            message: serverMessage || 'Invalid request. Please check your input and try again',
            type: 'VALIDATION',
            isRetryable: false,
          };

        case 404:
          // Not found errors
          return {
            message: serverMessage || 'The requested resource was not found',
            type: 'NOT_FOUND',
            isRetryable: false,
          };

        case 413:
          // Payload too large
          return {
            message: 'File size exceeds 50MB limit. Please select a smaller file',
            type: 'FILE_SIZE',
            isRetryable: false,
          };

        case 415:
          // Unsupported media type
          return {
            message: 'Please select a PDF file',
            type: 'FILE_TYPE',
            isRetryable: false,
          };

        case 500:
        case 502:
        case 503:
        case 504:
          // Server errors
          return {
            message: serverMessage || 'Server error occurred. Please try again later',
            type: 'SERVER',
            isRetryable: true,
          };

        default:
          return {
            message: serverMessage || 'An unexpected error occurred. Please try again',
            type: 'SERVER',
            isRetryable: true,
          };
      }
    }

    // Generic errors
    if (error instanceof Error) {
      return {
        message: error.message || 'An unexpected error occurred',
        type: 'SERVER',
        isRetryable: false,
      };
    }

    // Unknown errors
    return {
      message: 'An unexpected error occurred. Please try again',
      type: 'SERVER',
      isRetryable: false,
    };
  }

  /**
   * Parse upload-specific errors
   */
  static parseUploadError(error: unknown): ErrorInfo {
    const errorInfo = this.parseApiError(error);

    // Customize messages for upload context
    if (errorInfo.type === 'NETWORK') {
      return {
        ...errorInfo,
        message: 'Upload failed due to network issues. Please try again',
      };
    }

    if (errorInfo.type === 'SERVER') {
      return {
        ...errorInfo,
        message: 'Upload failed. Please try again later',
      };
    }

    return errorInfo;
  }

  /**
   * Parse redaction processing errors
   */
  static parseProcessingError(error: unknown): ErrorInfo {
    const errorInfo = this.parseApiError(error);

    // Customize messages for processing context
    if (errorInfo.type === 'NETWORK') {
      return {
        ...errorInfo,
        message: 'Processing failed due to network issues. Please try again',
      };
    }

    if (errorInfo.type === 'SERVER') {
      return {
        ...errorInfo,
        message: 'Redaction processing failed. Your original PDF is safe. Please try again',
      };
    }

    if (errorInfo.type === 'VALIDATION') {
      return {
        ...errorInfo,
        message: 'Invalid redaction areas detected. Please redraw your redactions',
      };
    }

    return errorInfo;
  }

  /**
   * Validate file before upload
   */
  static validateFile(file: File): ErrorInfo | null {
    // Validate file type
    if (file.type !== 'application/pdf') {
      return {
        message: 'Please select a PDF file',
        type: 'FILE_TYPE',
        isRetryable: false,
      };
    }

    // Validate file size (50MB limit)
    const maxSize = 50 * 1024 * 1024; // 50MB in bytes
    if (file.size > maxSize) {
      return {
        message: 'File size exceeds 50MB limit. Please select a smaller file',
        type: 'FILE_SIZE',
        isRetryable: false,
      };
    }

    return null;
  }
}
