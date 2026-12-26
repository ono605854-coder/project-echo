import { AlertTriangle, CheckCircle2, Film, Mic, Upload } from 'lucide-react';
import type { LearningEpisode, NavRoute, ProviderHealth, UserAccount } from '../types';

interface DashboardPageProps {
  user: UserAccount | null;
  episodes: LearningEpisode[];
  health: ProviderHealth | null;
  healthError: string | null;
  onNavigate: (route: NavRoute) => void;
  onSelectEpisode: (episodeId: string, destination: NavRoute) => void;
}

export function DashboardPage({
  user,
  episodes,
  health,
  healthError,
  onNavigate,
  onSelectEpisode,
}: DashboardPageProps) {
  const greetingName = user?.displayName?.split(' ')[0] || 'there';
  const recentEpisodes = episodes.slice(0, 5);

  return (
    <div className="page-container">
      <header className="stack-sm">
        <span className="eyebrow">Dashboard</span>
        <h1 className="page-title">Welcome back, {greetingName}</h1>
        <p className="text-sm text-secondary">
          Upload study material to preview documents and prepare two-host podcasts or animated lessons.
        </p>
      </header>

      {/* Honest Backend Integration Status */}
      {healthError ? (
        <div className="notice notice-warning">
          <AlertTriangle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
          <div className="stack-sm" style={{ gap: 2 }}>
            <strong>Backend API disconnected</strong>
            <span>
              PDF upload, page preview, text extraction, and downloads work in the browser. Start{' '}
              <code className="mono">web/server</code> to enable authentication and Gemini generation.
            </span>
          </div>
        </div>
      ) : health ? (
        <div
          className={`notice ${health.providers.geminiConfigured ? 'notice-success' : 'notice-warning'}`}
        >
          {health.providers.geminiConfigured ? (
            <CheckCircle2 size={17} style={{ flexShrink: 0, marginTop: 2 }} />
          ) : (
            <AlertTriangle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
          )}
          <span>
            {health.providers.geminiConfigured
              ? `Gemini backend ready (${health.providers.geminiModel}). TTS: ${health.providers.ttsConfigured ? health.providers.ttsProvider : 'not configured'}. Video render: ${health.providers.videoConfigured ? health.providers.videoProvider : 'not configured'}.`
              : 'Backend reachable. Add GEMINI_API_KEY in server/.env to activate AI analysis and podcast generation.'}
          </span>
        </div>
      ) : null}

      {/* Large Minimal Dashed Upload Area */}
      <div
        className="dashed-upload"
        role="button"
        tabIndex={0}
        onClick={() => onNavigate('upload')}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') onNavigate('upload');
        }}
      >
        <div className="upload-icon-box">
          <Upload size={22} strokeWidth={1.75} />
        </div>
        <h2 className="section-title">Upload study material</h2>
        <p className="text-sm text-secondary" style={{ maxWidth: 420 }}>
          Drop a PDF for instant page preview and text extraction, or bring DOCX, PPT, TXT, and images.
        </p>
        <span className="text-xs text-muted">PDF • DOCX • PPT/PPTX • TXT • PNG/JPG • Pasted text</span>
      </div>

      {/* Simple Creation Cards */}
      <section className="grid-2">
        <div
          className="card card-clickable stack-sm"
          role="button"
          tabIndex={0}
          onClick={() => onNavigate('podcast')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') onNavigate('podcast');
          }}
        >
          <div className="upload-icon-box" style={{ width: 40, height: 40, borderRadius: 10 }}>
            <Mic size={18} strokeWidth={1.75} />
          </div>
          <h3 className="card-title">AI Podcast Studio</h3>
          <p className="text-sm text-secondary">
            Review two-host scripts, speaker turns, synchronized transcripts, and TTS voice settings.
          </p>
        </div>

        <div
          className="card card-clickable stack-sm"
          role="button"
          tabIndex={0}
          onClick={() => onNavigate('video')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') onNavigate('video');
          }}
        >
          <div className="upload-icon-box" style={{ width: 40, height: 40, borderRadius: 10 }}>
            <Film size={18} strokeWidth={1.75} />
          </div>
          <h3 className="card-title">Animated Video Studio</h3>
          <p className="text-sm text-secondary">
            Preview scene-based animations, edit storyboard captions, and export SRT subtitles.
          </p>
        </div>
      </section>

      {/* Clean Recent Episodes List */}
      <section className="stack-md">
        <div className="flex-between">
          <h2 className="section-title">Recent episodes</h2>
          {episodes.length > 0 && (
            <button type="button" className="btn btn-ghost text-sm" onClick={() => onNavigate('library')}>
              View library
            </button>
          )}
        </div>

        {recentEpisodes.length === 0 ? (
          <div className="card stack-sm" style={{ alignItems: 'center', textAlign: 'center', padding: 36 }}>
            <p className="card-title">No episodes yet</p>
            <p className="text-sm text-secondary">
              Upload a PDF or paste study notes to create your first lesson workspace.
            </p>
          </div>
        ) : (
          <div className="stack-sm">
            {recentEpisodes.map((episode) => (
              <div key={episode.id} className="card flex-between flex-wrap" style={{ padding: 18 }}>
                <div className="stack-sm" style={{ gap: 4, minWidth: 200, flex: 1 }}>
                  <div className="flex-row" style={{ gap: 6 }}>
                    <span className="badge">{episode.sourceType}</span>
                    <span className="text-xs text-secondary">
                      {episode.durationMinutes} min • {episode.language} • {episode.difficulty}
                    </span>
                  </div>
                  <h3 className="card-title">{episode.title}</h3>
                </div>
                <div className="flex-row" style={{ gap: 8 }}>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    style={{ minHeight: 38, padding: '0 12px', fontSize: 13 }}
                    onClick={() => onSelectEpisode(episode.id, 'podcast')}
                  >
                    Podcast
                  </button>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    style={{ minHeight: 38, padding: '0 12px', fontSize: 13 }}
                    onClick={() => onSelectEpisode(episode.id, 'video')}
                  >
                    Video
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
