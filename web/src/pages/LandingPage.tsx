import { ArrowRight, BookOpen, Film, FileText, Mic, Moon, Sun } from 'lucide-react';
import { EchoLogo } from '../components/EchoLogo';

interface LandingPageProps {
  isDark: boolean;
  onToggleTheme: () => void;
  onOpenAuth: (mode: 'login' | 'register') => void;
  onEnterWorkspace: () => void;
}

const CAPABILITIES = [
  {
    icon: FileText,
    title: 'Document Intelligence',
    description:
      'Upload PDFs, slides, notes, or images. Preview pages instantly in the browser and send extracted text to Gemini on the backend.',
  },
  {
    icon: Mic,
    title: 'Two-Host Podcasts',
    description:
      'Turn dense chapters into natural dialogue between a teacher and a curious host with configurable TTS voices and synced transcripts.',
  },
  {
    icon: Film,
    title: 'Animated Videos',
    description:
      'Build scene-based visual explanations with diagrams, equations, timelines, synchronized subtitles, and exportable captions.',
  },
  {
    icon: BookOpen,
    title: 'Study & Retention',
    description:
      'Review concise summaries, key definitions, preserved formulas, interactive flashcards, and source-grounded quizzes.',
  },
];

export function LandingPage({
  isDark,
  onToggleTheme,
  onOpenAuth,
  onEnterWorkspace,
}: LandingPageProps) {
  return (
    <div className="landing-root">
      <header className="landing-header">
        <EchoLogo />
        <div className="flex-row" style={{ gap: 8 }}>
          <button
            type="button"
            className="btn-icon"
            onClick={onToggleTheme}
            aria-label={isDark ? 'Switch to light mode' : 'Switch to dark mode'}
          >
            {isDark ? <Sun size={18} /> : <Moon size={18} />}
          </button>
          <button type="button" className="btn btn-secondary" onClick={() => onOpenAuth('login')}>
            Sign In
          </button>
          <button type="button" className="btn btn-primary" onClick={() => onOpenAuth('register')}>
            Get Started
          </button>
        </div>
      </header>

      <section className="landing-hero">
        <span className="badge">AI Learning Studio</span>
        <h1 className="landing-title">
          Transform study material into two-host podcasts and animated lessons.
        </h1>
        <p className="text-secondary" style={{ fontSize: 17, maxWidth: 600 }}>
          Upload PDFs or lecture notes, preview every page, and structure conversations, visual
          scenes, subtitles, and quizzes in a calm, distraction-free workspace.
        </p>
        <div className="flex-row flex-wrap" style={{ justifyContent: 'center', marginTop: 8 }}>
          <button type="button" className="btn btn-primary" onClick={onEnterWorkspace}>
            Open PDF Upload Studio
            <ArrowRight size={16} />
          </button>
          <button type="button" className="btn btn-secondary" onClick={() => onOpenAuth('register')}>
            Create Account
          </button>
        </div>
      </section>

      <section className="landing-grid">
        <div className="grid-2">
          {CAPABILITIES.map(({ icon: Icon, title, description }) => (
            <div key={title} className="card stack-sm">
              <div className="upload-icon-box" style={{ width: 40, height: 40, borderRadius: 10 }}>
                <Icon size={18} strokeWidth={1.75} />
              </div>
              <h2 className="card-title">{title}</h2>
              <p className="text-sm text-secondary">{description}</p>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
