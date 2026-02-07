// Error types for user-facing error messages
export type ErrorCode = 'FILE_TYPE' | 'FILE_SIZE' | 'NETWORK' | 'SERVER' | 'PROCESSING';

export interface UploadError {
  code: ErrorCode;
  message: string;
}

export interface ProcessingError {
  code: ErrorCode;
  message: string;
}

// PDF-related types
export interface RedactionArea {
  page: number;
  x: number;      // top-left x coordinate (PDF units)
  y: number;      // top-left y coordinate (PDF units)
  width: number;  // width in PDF units
  height: number; // height in PDF units
}

export interface PdfDocument {
  pdfId: string;
  s3Url: string;
  pageCount: number;
  fileSize: number;
  originalFilename?: string;
}

// API response types
export interface UploadResult {
  pdfId: string;
  uploadTimestamp: string;
  fileSize: number;
}

export interface RedactionResult {
  redactedPdfId: string;
  shareableLink: string;
  processedTimestamp: string;
}
