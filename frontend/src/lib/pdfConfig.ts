import { pdfjs } from 'react-pdf';

// Configure PDF.js worker
// This is required for react-pdf to work properly
pdfjs.GlobalWorkerOptions.workerSrc = `//cdnjs.cloudflare.com/ajax/libs/pdf.js/${pdfjs.version}/pdf.worker.min.js`;

export default pdfjs;
