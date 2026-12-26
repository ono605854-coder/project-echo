import * as pdfjsLib from 'pdfjs-dist';
import pdfWorkerUrl from 'pdfjs-dist/build/pdf.worker.min.mjs?url';
import type { ParsedDocument, SourceFileType } from '../types';

pdfjsLib.GlobalWorkerOptions.workerSrc = pdfWorkerUrl;

const MAX_FILE_BYTES = 25 * 1024 * 1024; // 25 MB

export const SUPPORTED_EXTENSIONS = ['pdf', 'docx', 'ppt', 'pptx', 'txt', 'md', 'png', 'jpg', 'jpeg', 'webp'];

function detectSourceType(file: File): SourceFileType | null {
  const ext = file.name.split('.').pop()?.toLowerCase() || '';
  if (ext === 'pdf' || file.type === 'application/pdf') return 'PDF';
  if (ext === 'docx' || file.type.includes('wordprocessingml')) return 'DOCX';
  if (ext === 'ppt' || ext === 'pptx' || file.type.includes('presentation')) return 'PPT';
  if (ext === 'txt' || ext === 'md' || file.type.startsWith('text/')) return 'TXT';
  if (['png', 'jpg', 'jpeg', 'webp'].includes(ext) || file.type.startsWith('image/')) return 'IMAGE';
  return null;
}

export function formatBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export async function parseStudyFile(
  file: File,
  onProgress?: (percent: number, stage: string) => void
): Promise<ParsedDocument> {
  if (file.size > MAX_FILE_BYTES) {
    throw new Error(`File exceeds the 25 MB limit (${formatBytes(file.size)}).`);
  }

  const type = detectSourceType(file);
  if (!type) {
    throw new Error(
      `Unsupported file format "${file.name}". Supported: PDF, DOCX, PPT/PPTX, TXT, PNG, JPG.`
    );
  }

  const baseId = `doc_${crypto.randomUUID()}`;

  if (type === 'PDF') {
    onProgress?.(15, 'Reading PDF file...');
    const buffer = await file.arrayBuffer();
    const pdfCopy = buffer.slice(0);
    const loadingTask = pdfjsLib.getDocument({ data: buffer });
    const pdf = await loadingTask.promise;
    const totalPages = pdf.numPages;
    const chunks: string[] = [];

    for (let pageNum = 1; pageNum <= totalPages; pageNum += 1) {
      const page = await pdf.getPage(pageNum);
      const textContent = await page.getTextContent();
      const pageText = textContent.items
        .map((item) => ('str' in item ? item.str : ''))
        .join(' ')
        .replace(/\s+/g, ' ')
        .trim();
      if (pageText) {
        chunks.push(`[Page ${pageNum}]\n${pageText}`);
      }
      const pct = Math.min(95, 20 + Math.round((pageNum / totalPages) * 75));
      onProgress?.(pct, `Extracting text from page ${pageNum} of ${totalPages}...`);
    }

    const extractedText = chunks.join('\n\n').trim();
    onProgress?.(100, 'PDF ready for preview.');

    if (!extractedText) {
      return {
        id: baseId,
        name: file.name,
        type,
        mimeType: file.type || 'application/pdf',
        sizeBytes: file.size,
        pageCount: totalPages,
        extractedText: '',
        extractionStatus: 'requires_server_ocr',
        extractionMessage:
          'This PDF appears to be scanned or image-based. No embedded text was found — connect server-side OCR/Gemini vision processing to extract text.',
        pdfData: pdfCopy,
      };
    }

    return {
      id: baseId,
      name: file.name,
      type,
      mimeType: file.type || 'application/pdf',
      sizeBytes: file.size,
      pageCount: totalPages,
      extractedText,
      extractionStatus: 'extracted',
      extractionMessage: `Extracted text from ${totalPages} page${totalPages === 1 ? '' : 's'} in your browser.`,
      pdfData: pdfCopy,
    };
  }

  if (type === 'TXT') {
    onProgress?.(40, 'Reading text file...');
    const text = (await file.text()).trim();
    onProgress?.(100, 'Text file ready.');
    return {
      id: baseId,
      name: file.name,
      type,
      mimeType: file.type || 'text/plain',
      sizeBytes: file.size,
      pageCount: 1,
      extractedText: text,
      extractionStatus: text ? 'extracted' : 'error',
      extractionMessage: text
        ? `Loaded ${text.length.toLocaleString()} characters.`
        : 'This text file is empty.',
    };
  }

  if (type === 'IMAGE') {
    onProgress?.(60, 'Preparing image preview...');
    const previewUrl = URL.createObjectURL(file);
    onProgress?.(100, 'Image ready.');
    return {
      id: baseId,
      name: file.name,
      type,
      mimeType: file.type || 'image/png',
      sizeBytes: file.size,
      pageCount: 1,
      extractedText: '',
      extractionStatus: 'requires_server_ocr',
      extractionMessage:
        'Image uploaded and previewable. Optical character recognition (OCR) requires a configured backend AI/vision service — text extraction was not simulated.',
      imagePreviewUrl: previewUrl,
    };
  }

  // DOCX / PPT / PPTX — never fabricate extracted content client-side without a real parser.
  onProgress?.(100, 'File validated.');
  return {
    id: baseId,
    name: file.name,
    type,
    mimeType: file.type || 'application/octet-stream',
    sizeBytes: file.size,
    pageCount: 0,
    extractedText: '',
    extractionStatus: 'requires_server_parser',
    extractionMessage: `${type} file validated (${formatBytes(file.size)}). Full server-side extraction requires a configured backend document parser (or paste/export as PDF for instant browser extraction).`,
  };
}

export async function renderPdfPageToCanvas(
  pdfData: ArrayBuffer,
  pageNumber: number,
  canvas: HTMLCanvasElement,
  scale: number
): Promise<number> {
  const safeCopy = pdfData.slice(0);
  const pdf = await pdfjsLib.getDocument({ data: safeCopy }).promise;
  const clampedPage = Math.max(1, Math.min(pageNumber, pdf.numPages));
  const page = await pdf.getPage(clampedPage);
  const viewport = page.getViewport({ scale });
  const ctx = canvas.getContext('2d');
  if (!ctx) return pdf.numPages;

  canvas.width = Math.floor(viewport.width);
  canvas.height = Math.floor(viewport.height);
  await page.render({ canvasContext: ctx, viewport }).promise;
  return pdf.numPages;
}
