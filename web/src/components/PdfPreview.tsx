import { useEffect, useRef, useState } from 'react';
import { ChevronLeft, ChevronRight, FileText, ZoomIn, ZoomOut } from 'lucide-react';
import { renderPdfPageToCanvas } from '../services/documentParser';

interface PdfPreviewProps {
  pdfData: ArrayBuffer;
  fileName: string;
  totalPages: number;
  extractedText: string;
}

export function PdfPreview({ pdfData, fileName, totalPages, extractedText }: PdfPreviewProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const [pageNumber, setPageNumber] = useState(1);
  const [scale, setScale] = useState(1.15);
  const [rendering, setRendering] = useState(false);
  const [renderError, setRenderError] = useState<string | null>(null);
  const [showText, setShowText] = useState(false);

  useEffect(() => {
    setPageNumber(1);
  }, [pdfData]);

  useEffect(() => {
    let cancelled = false;
    const canvas = canvasRef.current;
    if (!canvas) return undefined;

    setRendering(true);
    setRenderError(null);
    renderPdfPageToCanvas(pdfData, pageNumber, canvas, scale)
      .then(() => {
        if (!cancelled) setRendering(false);
      })
      .catch((err) => {
        if (!cancelled) {
          setRendering(false);
          setRenderError(err instanceof Error ? err.message : 'Unable to render PDF page.');
        }
      });

    return () => {
      cancelled = true;
    };
  }, [pdfData, pageNumber, scale]);

  return (
    <div className="pdf-viewer-frame">
      <div className="pdf-toolbar">
        <div className="flex-row" style={{ gap: 6 }}>
          <button
            type="button"
            className="btn-icon"
            onClick={() => setPageNumber((p) => Math.max(1, p - 1))}
            disabled={pageNumber <= 1 || rendering}
            aria-label="Previous PDF page"
          >
            <ChevronLeft size={18} />
          </button>
          <span className="text-sm mono">
            {pageNumber} / {totalPages}
          </span>
          <button
            type="button"
            className="btn-icon"
            onClick={() => setPageNumber((p) => Math.min(totalPages, p + 1))}
            disabled={pageNumber >= totalPages || rendering}
            aria-label="Next PDF page"
          >
            <ChevronRight size={18} />
          </button>
        </div>

        <span className="text-xs text-secondary" style={{ overflow: 'hidden', textOverflow: 'ellipsis' }}>
          {fileName}
        </span>

        <div className="flex-row" style={{ gap: 4 }}>
          <button
            type="button"
            className="btn-icon"
            onClick={() => setScale((s) => Math.max(0.7, Number((s - 0.15).toFixed(2))))}
            aria-label="Zoom out"
          >
            <ZoomOut size={17} />
          </button>
          <span className="text-xs mono text-secondary">{Math.round(scale * 100)}%</span>
          <button
            type="button"
            className="btn-icon"
            onClick={() => setScale((s) => Math.min(2.0, Number((s + 0.15).toFixed(2))))}
            aria-label="Zoom in"
          >
            <ZoomIn size={17} />
          </button>
          <button
            type="button"
            className={`btn btn-secondary`}
            style={{ minHeight: 36, padding: '0 10px', fontSize: 12 }}
            onClick={() => setShowText((v) => !v)}
          >
            <FileText size={14} />
            {showText ? 'Page View' : 'Extracted Text'}
          </button>
        </div>
      </div>

      {showText ? (
        <div style={{ padding: 20, maxHeight: 520, overflow: 'auto', background: 'var(--card)' }}>
          {extractedText ? (
            <pre
              className="text-sm mono"
              style={{ whiteSpace: 'pre-wrap', margin: 0, lineHeight: 1.6, color: 'var(--text)' }}
            >
              {extractedText}
            </pre>
          ) : (
            <p className="text-sm text-secondary">
              No embedded text layer detected in this PDF. Connect server-side OCR to extract text from scanned pages.
            </p>
          )}
        </div>
      ) : (
        <div className="pdf-canvas-wrap">
          {renderError ? (
            <div className="notice notice-error">{renderError}</div>
          ) : (
            <canvas ref={canvasRef} aria-label={`PDF page ${pageNumber} preview`} />
          )}
        </div>
      )}
    </div>
  );
}
