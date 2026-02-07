import type { Metadata } from 'next'
import './globals.css'

export const metadata: Metadata = {
  title: 'PDF Redaction Tool',
  description: 'Securely redact PDF documents',
}

export default function RootLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <html lang="en">
      <body className="font-sans">
        {children}
        <footer className="bg-gov-blue-dark text-white py-6 mt-auto">
          <div className="max-w-gov mx-auto px-4 text-center">
            <p className="text-sm">
              <strong>Data Security:</strong> All files are encrypted at rest and in transit. 
              We do not access or analyze your document contents.
            </p>
          </div>
        </footer>
      </body>
    </html>
  )
}
