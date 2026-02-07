import Link from 'next/link';

export default function Home() {
  return (
    <main className="min-h-screen bg-gov-gray">
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>
      <div className="max-w-gov mx-auto px-4 py-12" id="main-content">
        {/* Header */}
        <div className="text-center mb-12">
          <h1 className="text-4xl font-semibold mb-4 text-gov-blue-dark">
            Securely Redact PDF Documents
          </h1>
          <p className="text-lg text-gov-text mb-8" role="doc-subtitle">
            Upload, redact sensitive information, and share your documents securely
          </p>
        </div>

        {/* Privacy Messaging */}
        <div className="bg-white rounded-lg shadow-md p-8 mb-8" role="region" aria-labelledby="privacy-heading">
          <h2 className="text-2xl font-semibold mb-4 text-gov-blue-dark" id="privacy-heading">
            Data Security & Privacy
          </h2>
          <div className="space-y-3 text-gov-text">
            <p>
              <strong>Encrypted Storage:</strong> Your documents are encrypted during upload and storage. 
              We use industry-standard security practices to protect your data.
            </p>
            <p>
              <strong>Secure Processing:</strong> All files are encrypted at rest and in transit. 
              We do not access or analyze your document contents.
            </p>
            <p>
              <strong>Persistent Links:</strong> Shareable links provide access to redacted versions only. 
              Your original files remain secure and are never exposed.
            </p>
          </div>
        </div>

        {/* Upload Section */}
        <div className="bg-white rounded-lg shadow-md p-8" role="region" aria-labelledby="get-started-heading">
          <h2 className="text-2xl font-semibold mb-6 text-gov-blue-dark" id="get-started-heading">
            Get Started
          </h2>
          <div className="text-center">
            <Link
              href="/upload"
              className="inline-block bg-gov-blue-medium hover:bg-gov-blue-dark text-white font-semibold px-8 py-4 rounded-lg transition-colors duration-200 focus:outline-none focus:ring-2 focus:ring-gov-blue-medium focus:ring-offset-2"
              role="button"
            >
              Upload PDF Document
            </Link>
            <p className="mt-4 text-sm text-gray-600">
              Maximum file size: 50MB • PDF files only
            </p>
          </div>
        </div>
      </div>
    </main>
  );
}
