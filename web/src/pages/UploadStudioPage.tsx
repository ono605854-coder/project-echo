import { useEffect, useRef, useState, type DragEvent } from 'react';
import {
  AlertCircle,
  AlertTriangle,
  CheckCircle2,
  FileText,
  Loader2,
  Sparkles,
  Trash2,
  Upload,
} from 'lucide-react';
import { PdfPreview } from '../components/PdfPreview';
import { ApiRequestError, api } from '../services/api';
import { formatBytes, parseStudyFile } from '../services/documentParser';
import type {
  DocumentAnalysisResponse,
  LearningEpisode,
  ParsedDocument,
  UserAccount,
  UserPreferences,
} from '../types';

interface UploadStudioPageProps {
  user: UserAccount | null;
  prefs: UserPreferences;
  onEpisodeCreated: (episode: LearningEpisode) => void;
  onRequireAuth: () => void;
}

export function UploadStudioPage({
  user,
  prefs,
  onEpisodeCreated,
  onRequireAuth,
}: UploadStudioPageProps) {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [dragOver, setDragOver] = useState(false);
  const [document, setDocument] = useState<ParsedDocument | null>(null);
  const [pastedText, setPastedText] = useState('');
  const [title, setTitle] = useState('');
  const [language, setLanguage] = useState(prefs.defaultLanguage);
  const [difficulty, setDifficulty] = useState<'Beginner' | 'Intermediate' | 'Advanced'>(
    prefs.defaultDifficulty
  );
  const [tone, setTone] = useState(prefs.defaultTone);
  const [durationMinutes, setDurationMinutes] = useState(prefs.defaultDurationMinutes);

  const [parseProgress, setParseProgress] = useState(0);
  const [parseStage, setParseStage] = useState('');
  const [isParsing, setIsParsing] = useState(false);
  const [parseError, setParseError] = useState<string | null>(null);

  const [isAnalyzing, setIsAnalyzing] = useState(false);
  const [isGenerating, setIsGenerating] = useState(false);
  const [apiError, setApiError] = useState<string | null>(null);
  const [apiNotice, setApiNotice] = useState<string | null>(null);
  const [analysis, setAnalysis] = useState<DocumentAnalysisResponse | null>(null);

  useEffect(() => {
    return () => {
      if (document?.imagePreviewUrl) {
        URL.revokeObjectURL(document.imagePreviewUrl);
      }
    };
  }, [document]);

  const effectiveText = (document?.extractedText || pastedText).trim();
  const effectiveTitle = (title || document?.name.replace(/\.[^.]+$/, '') || 'Untitled Lesson').trim();

  const handleFile = async (file: File) => {
    setParseError(null);
    setApiError(null);
    setApiNotice(null);
    setAnalysis(null);
    setIsParsing(true);
    setParseProgress(5);
    setParseStage('Validating file...');

    try {
      const parsed = await parseStudyFile(file, (pct, stage) => {
        setParseProgress(pct);
        setParseStage(stage);
      });
      setDocument((prev) => {
        if (prev?.imagePreviewUrl) URL.revokeObjectURL(prev.imagePreviewUrl);
        return parsed;
      });
      if (!title) {
        setTitle(file.name.replace(/\.[^.]+$/, ''));
      }
    } catch (err) {
      setParseError(err instanceof Error ? err.message : 'Unable to process file.');
    } finally {
      setIsParsing(false);
    }
  };

  const onDrop = (event: DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setDragOver(false);
    const file = event.dataTransfer.files?.[0];
    if (file) {
      void handleFile(file);
    }
  };

  const clearDocument = () => {
    if (document?.imagePreviewUrl) URL.revokeObjectURL(document.imagePreviewUrl);
    setDocument(null);
    setAnalysis(null);
    setParseError(null);
    setApiError(null);
    setApiNotice(null);
    setParseProgress(0);
    setParseStage('');
  };

  const handleAnalyze = async () => {
    setApiError(null);
    setApiNotice(null);
    if (!user) {
      onRequireAuth();
      return;
    }
    if (effectiveText.length < 20) {
      setApiError('Upload a text-based PDF/TXT or paste at least 20 characters of study material first.');
      return;
    }

    setIsAnalyzing(true);
    try {
      const result = await api.analyzeDocument({
        title: effectiveTitle,
        sourceType: document?.type || 'TEXT',
        extractedText: effectiveText,
        language,
        difficulty,
      });
      setAnalysis(result.analysis);
      setApiNotice(`Analyzed with ${result.model}. Review definitions, formulas, and flags below.`);
    } catch (err) {
      if (err instanceof ApiRequestError) {
        const envHint = err.missingEnv?.length ? ` Missing server env: ${err.missingEnv.join(', ')}.` : '';
        setApiError(`${err.message}${envHint}`);
      } else {
        setApiError('Document analysis failed.');
      }
    } finally {
      setIsAnalyzing(false);
    }
  };

  const handleGenerateEpisode = async () => {
    setApiError(null);
    setApiNotice(null);
    if (!user) {
      onRequireAuth();
      return;
    }
    if (effectiveText.length < 20) {
      setApiError('Provide at least 20 characters of extracted or pasted source material first.');
      return;
    }

    setIsGenerating(true);
    try {
      const response = await api.generatePodcast({
        title: effectiveTitle,
        extractedText: effectiveText,
        language,
        difficulty,
        tone,
        durationMinutes,
        hostAName: prefs.hostAName,
        hostBName: prefs.hostBName,
      });
      const ep = response.episode;
      const newEpisode: LearningEpisode = {
        id: `ep_${crypto.randomUUID()}`,
        title: ep.title || effectiveTitle,
        sourceType: document?.type || 'TEXT',
        fileName: document?.name,
        summary: ep.summary || '',
        language,
        difficulty,
        tone,
        durationMinutes,
        favorite: false,
        createdAt: new Date().toISOString(),
        scriptTurns: Array.isArray(ep.scriptTurns) ? ep.scriptTurns : [],
        scenes: Array.isArray(ep.scenes) ? ep.scenes : [],
        keyTakeaways: Array.isArray(ep.keyTakeaways) ? ep.keyTakeaways : [],
        definitions: Array.isArray(ep.definitions) ? ep.definitions : [],
        formulas: Array.isArray(ep.formulas) ? ep.formulas : [],
        flashcards: Array.isArray(ep.flashcards) ? ep.flashcards : [],
        quiz: Array.isArray(ep.quiz) ? ep.quiz : [],
        uncertainFlags: Array.isArray(ep.uncertainFlags) ? ep.uncertainFlags : [],
      };
      onEpisodeCreated(newEpisode);
    } catch (err) {
      if (err instanceof ApiRequestError) {
        const envHint = err.missingEnv?.length ? ` Missing server env: ${err.missingEnv.join(', ')}.` : '';
        setApiError(`${err.message}${envHint}`);
      } else {
        setApiError('Episode generation failed.');
      }
    } finally {
      setIsGenerating(false);
    }
  };

  return (
    <div className="page-container">
      <header className="stack-sm">
        <span className="eyebrow">Upload Studio</span>
        <h1 className="page-title">Upload & preview study material</h1>
        <p className="text-sm text-secondary">
          PDF files render directly in your browser with text extraction. AI analysis and podcast
          generation call your configured backend API — no fake output is generated when keys are unset.
        </p>
      </header>

      {/* Drag-and-drop Upload Area */}
      <input
        ref={fileInputRef}
        type="file"
        accept=".pdf,.docx,.ppt,.pptx,.txt,.md,.png,.jpg,.jpeg,.webp"
        style={{ display: 'none' }}
        onChange={(e) => {
          const file = e.target.files?.[0];
          if (file) void handleFile(file);
          e.target.value = '';
        }}
      />

      <div
        className={`dashed-upload ${dragOver ? 'dragover' : ''}`}
        role="button"
        tabIndex={0}
        onDragOver={(e) => {
          e.preventDefault();
          setDragOver(true);
        }}
        onDragLeave={() => setDragOver(false)}
        onDrop={onDrop}
        onClick={() => fileInputRef.current?.click()}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') fileInputRef.current?.click();
        }}
      >
        <div className="upload-icon-box">
          <Upload size={22} strokeWidth={1.75} />
        </div>
        <h2 className="section-title">Drop a document or click to browse</h2>
        <p className="text-sm text-secondary">Max 25 MB per file</p>
        <span className="text-xs text-muted">PDF • DOCX • PPT/PPTX • TXT • PNG • JPG</span>
      </div>

      {/* Progress Indicator */}
      {isParsing && (
        <div className="card stack-sm">
          <div className="flex-between">
            <span className="text-sm">{parseStage}</span>
            <span className="text-xs mono text-secondary">{parseProgress}%</span>
          </div>
          <div className="progress-track">
            <div className="progress-fill" style={{ width: `${parseProgress}%` }} />
          </div>
        </div>
      )}

      {parseError && (
        <div className="notice notice-error" role="alert">
          <AlertCircle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
          <span>{parseError}</span>
        </div>
      )}

      {/* Uploaded Document Preview */}
      {document && (
        <div className="card stack-md">
          <div className="flex-between flex-wrap">
            <div className="flex-row">
              <div className="upload-icon-box" style={{ width: 40, height: 40, borderRadius: 10 }}>
                <FileText size={18} />
              </div>
              <div className="stack-sm" style={{ gap: 2 }}>
                <span className="card-title">{document.name}</span>
                <span className="text-xs text-secondary">
                  {document.type} • {formatBytes(document.sizeBytes)}
                  {document.pageCount > 0 ? ` • ${document.pageCount} page${document.pageCount === 1 ? '' : 's'}` : ''}
                </span>
              </div>
            </div>
            <button type="button" className="btn btn-secondary" onClick={clearDocument}>
              <Trash2 size={15} />
              Remove
            </button>
          </div>

          <div
            className={`notice ${
              document.extractionStatus === 'extracted'
                ? 'notice-success'
                : document.extractionStatus === 'error'
                  ? 'notice-error'
                  : 'notice-warning'
            }`}
          >
            {document.extractionStatus === 'extracted' ? (
              <CheckCircle2 size={17} style={{ flexShrink: 0, marginTop: 2 }} />
            ) : (
              <AlertTriangle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
            )}
            <span>{document.extractionMessage}</span>
          </div>

          {document.pdfData && (
            <PdfPreview
              pdfData={document.pdfData}
              fileName={document.name}
              totalPages={document.pageCount}
              extractedText={document.extractedText}
            />
          )}

          {document.imagePreviewUrl && (
            <div
              style={{
                border: '1px solid var(--border)',
                borderRadius: 12,
                overflow: 'hidden',
                background: 'var(--bg-secondary)',
                textAlign: 'center',
                padding: 16,
              }}
            >
              <img
                src={document.imagePreviewUrl}
                alt={document.name}
                style={{ maxWidth: '100%', maxHeight: 420, borderRadius: 8 }}
              />
            </div>
          )}
        </div>
      )}

      {/* Pasted Text Fallback / Notes */}
      {!document?.extractedText && (
        <div className="card stack-sm">
          <label className="field">
            <span className="label">Or paste study material directly</span>
            <textarea
              className="textarea"
              value={pastedText}
              onChange={(e) => setPastedText(e.target.value)}
              placeholder="Paste lecture notes, textbook excerpts, definitions, or formulas..."
            />
          </label>
        </div>
      )}

      {/* Generation Settings */}
      <div className="card stack-md">
        <h2 className="section-title">Episode settings</h2>

        <label className="field">
          <span className="label">Episode title</span>
          <input
            className="input"
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder={document ? document.name.replace(/\.[^.]+$/, '') : 'e.g. Introduction to Thermodynamics'}
          />
        </label>

        <div className="grid-2">
          <label className="field">
            <span className="label">Language</span>
            <select className="select" value={language} onChange={(e) => setLanguage(e.target.value)}>
              {['English', 'Spanish', 'French', 'German', 'Hindi', 'Japanese', 'Portuguese'].map((lang) => (
                <option key={lang} value={lang}>
                  {lang}
                </option>
              ))}
            </select>
          </label>

          <label className="field">
            <span className="label">Difficulty</span>
            <select
              className="select"
              value={difficulty}
              onChange={(e) => setDifficulty(e.target.value as 'Beginner' | 'Intermediate' | 'Advanced')}
            >
              <option value="Beginner">Beginner</option>
              <option value="Intermediate">Intermediate</option>
              <option value="Advanced">Advanced</option>
            </select>
          </label>

          <label className="field">
            <span className="label">Tone</span>
            <select className="select" value={tone} onChange={(e) => setTone(e.target.value)}>
              {['Conversational', 'Academic', 'Exam Prep', 'Storytelling'].map((t) => (
                <option key={t} value={t}>
                  {t}
                </option>
              ))}
            </select>
          </label>

          <label className="field">
            <span className="label">Target podcast duration (minutes)</span>
            <select
              className="select"
              value={durationMinutes}
              onChange={(e) => setDurationMinutes(Number(e.target.value))}
            >
              {[3, 5, 8, 12, 15].map((m) => (
                <option key={m} value={m}>
                  {m} minutes
                </option>
              ))}
            </select>
          </label>
        </div>

        {apiError && (
          <div className="notice notice-error" role="alert">
            <AlertCircle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
            <span>{apiError}</span>
          </div>
        )}

        {apiNotice && (
          <div className="notice notice-success">
            <CheckCircle2 size={17} style={{ flexShrink: 0, marginTop: 2 }} />
            <span>{apiNotice}</span>
          </div>
        )}

        <div className="flex-row flex-wrap">
          <button
            type="button"
            className="btn btn-secondary"
            disabled={isAnalyzing || isGenerating}
            onClick={handleAnalyze}
          >
            {isAnalyzing ? <Loader2 size={16} /> : <FileText size={16} />}
            Analyze with Gemini
          </button>

          <button
            type="button"
            className="btn btn-primary"
            disabled={isGenerating || isAnalyzing}
            onClick={handleGenerateEpisode}
          >
            {isGenerating ? <Loader2 size={16} /> : <Sparkles size={16} />}
            Generate Two-Host Episode
          </button>
        </div>
        {!user && (
          <p className="text-xs text-secondary">
            Sign in to send extracted material to protected backend AI endpoints.
          </p>
        )}
      </div>

      {/* Analysis Result Card */}
      {analysis && (
        <div className="card stack-md">
          <h2 className="section-title">Document analysis</h2>
          <p className="text-sm">{analysis.summary}</p>
          {analysis.definitions.length > 0 && (
            <div className="stack-sm">
              <span className="eyebrow">Key definitions</span>
              {analysis.definitions.map((d) => (
                <div key={d.term} className="card-alt stack-sm" style={{ gap: 2, padding: 12 }}>
                  <strong className="text-sm">{d.term}</strong>
                  <span className="text-xs text-secondary">{d.definition}</span>
                </div>
              ))}
            </div>
          )}
          {analysis.formulas.length > 0 && (
            <div className="stack-sm">
              <span className="eyebrow">Formulas</span>
              {analysis.formulas.map((f) => (
                <div key={f.label} className="card-alt stack-sm" style={{ gap: 2, padding: 12 }}>
                  <span className="text-xs text-secondary">{f.label}</span>
                  <code className="mono text-sm">{f.expression}</code>
                  <span className="text-xs text-secondary">{f.explanation}</span>
                </div>
              ))}
            </div>
          )}
          {analysis.uncertainFlags.length > 0 && (
            <div className="notice notice-warning">
              <AlertTriangle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
              <div className="stack-sm" style={{ gap: 2 }}>
                <strong>Flagged uncertainties</strong>
                {analysis.uncertainFlags.map((flag, i) => (
                  <span key={i}>{flag}</span>
                ))}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
