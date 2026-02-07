import axios, { AxiosProgressEvent } from 'axios';

const API_URL = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080/api';

export const apiClient = axios.create({
  baseURL: API_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Types for API responses
export interface UploadResponse {
  pdfId: string;
  uploadTimestamp: string;
  fileSize: number;
}

export interface PdfMetadata {
  pdfId: string;
  s3Url: string;
  pageCount: number;
  fileSize: number;
}

export interface RedactionArea {
  page: number;
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface RedactionResponse {
  redactedPdfId: string;
  shareableLink: string;
  processedTimestamp: string;
}

// API functions
export const pdfApi = {
  /**
   * Upload a PDF file
   */
  uploadPdf: async (
    file: File,
    onProgress?: (progress: number) => void
  ): Promise<UploadResponse> => {
    const formData = new FormData();
    formData.append('file', file);

    const response = await apiClient.post<UploadResponse>('/pdfs/upload', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
      onUploadProgress: (progressEvent: AxiosProgressEvent) => {
        if (onProgress && progressEvent.total) {
          const percentCompleted = Math.round(
            (progressEvent.loaded * 100) / progressEvent.total
          );
          onProgress(percentCompleted);
        }
      },
    });

    return response.data;
  },

  /**
   * Get PDF metadata and presigned URL
   */
  getPdfMetadata: async (pdfId: string): Promise<PdfMetadata> => {
    const response = await apiClient.get<PdfMetadata>(`/pdfs/${pdfId}`);
    return response.data;
  },

  /**
   * Submit redaction areas and process the PDF
   */
  processRedactions: async (
    pdfId: string,
    redactions: RedactionArea[]
  ): Promise<RedactionResponse> => {
    const response = await apiClient.post<RedactionResponse>(
      `/pdfs/${pdfId}/redact`,
      { redactions }
    );
    return response.data;
  },
};

export default apiClient;
