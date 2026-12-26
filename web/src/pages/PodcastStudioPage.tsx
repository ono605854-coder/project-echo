import { useEffect, useState } from 'react';
import {
  AlertCircle,
  Download,
  Loader2,
  Mic,
  Pause,
  Play,
  SkipBack,
  SkipForward,
  Volume2,
} from 'lucide-react';
import { Waveform } from '../components/Waveform';
import { ApiRequestError, api } from '../services/api';
import { downloadEpisodeJson, downloadTranscriptTxt } from '../services/downloads';
import type { LearningEpisode, UserAccount, UserPreferences } from '../types';

interface PodcastStudioPageProps {
  episodes: LearningEpisode[];
  activeEpisode: LearningEpisode | null;
  user: UserAccount | null;
  prefs: UserPreferences;
  onSelectEpisode: (id: string) => void;
  onGoToUpload: () => void;
  onRequireAuth: () => void;
}

export function PodcastStudioPage({
  episodes,
  activeEpisode,
  user,
  prefs,
  onSelectEpisode,
  onGoToUpload,
  onRequireAuth,
}: PodcastStudioPageProps) {
  const [isPlaying, setIsPlaying] = useState(false);
  const [turnIndex, setTurnIndex] = useState(0);
  const [speed, setSpeed] = useState(1);
  const [isSynthesizing, setIsSynthesizing] = useState(false);
  const [ttsError, setTtsError] = useState<string | null>(null);

  useEffect(() => {
    setIsPlaying(false);
    setTurnIndex(0);
    setTtsError(null);
  }, [activeEpisode?.id]);

  // Synchronized script playback simulation when audio stream URL is absent.
  useEffect(() => {
    if (!isPlaying || !activeEpisode || activeEpisode.scriptTurns.length === 0) return undefined;
    const ms = Math.max(1200, Math.round(3500 / speed));
    const timer = window.setInterval(() => {
      setTurnIndex((idx) => {
        if (idx >= activeEpisode.scriptTurns.length - 1) {
          setIsPlaying(false);
          return idx;
        }
        return idx + 1;
      });
    }, ms);
    return () => window.clearInterval(timer);
  }, [isPlaying, activeEpisode, speed]);

  if (!activeEpisode) {
    return (
      <div className="page-container" style={{ alignItems: 'center', textAlign: 'center', paddingTop: 96 }}>
        <div className="upload-icon-box" style={{ width: 56, height: 56 }}>
          <Mic size={24} strokeWidth={1.65} />
        </div>
        <h1 className="page-title" style={{ fontSize: 26 }}>Podcast Studio</h1>
        <p className="text-sm text-secondary" style={{ maxWidth: 420 }}>
          Generate an episode from uploaded study material to play two-host conversations, review
          synchronized transcripts, and synthesize multi-voice audio.
        </p>
        <button type="button" className="btn btn-primary" onClick={onGoToUpload}>
          Upload Study Material
        </button>
      </div>
    );
  }

  const turns = activeEpisode.scriptTurns;
  const activeTurn = turns[turnIndex] || null;
  const progress = turns.length > 1 ? turnIndex / (turns.length - 1) : 0;

  const handleSynthesize = async () => {
    setTtsError(null);
    if (!user) {
      onRequireAuth();
      return;
    }
    if (turns.length === 0) {
      setTtsError('This episode does not contain any script turns yet.');
      return;
    }
    setIsSynthesizing(true);
    try {
      await api.synthesizePodcastAudio({
        episodeId: activeEpisode.id,
        hostAVoice: prefs.hostAVoice,
        hostBVoice: prefs.hostBVoice,
        turns: turns.map((t) => ({ id: t.id, speaker: t.speaker, text: t.text })),
      });
    } catch (err) {
      if (err instanceof ApiRequestError) {
        setTtsError(err.message);
      } else {
        setTtsError('Audio synthesis request failed.');
      }
    } finally {
      setIsSynthesizing(false);
    }
  };

  return (
    <div className="page-container">
      <header className="stack-sm">
        <span className="eyebrow">Podcast Studio</span>
        <h1 className="page-title">{activeEpisode.title}</h1>
        <p className="text-sm text-secondary">
          {activeEpisode.language} • {activeEpisode.difficulty} • {activeEpisode.tone} •{' '}
          {activeEpisode.durationMinutes} min target
        </p>
      </header>

      {episodes.length > 1 && (
        <div className="chip-row">
          {episodes.map((ep) => (
            <button
              key={ep.id}
              type="button"
              className={`chip ${ep.id === activeEpisode.id ? 'active' : ''}`}
              onClick={() => onSelectEpisode(ep.id)}
            >
              {ep.title}
            </button>
          ))}
        </div>
      )}

      {/* Monochrome Audio Player */}
      <section className="card stack-lg">
        <div className="flex-between flex-wrap">
          <div className="flex-row">
            <span className="badge">
              Host A: {prefs.hostAName}
            </span>
            <span className="badge">
              Host B: {prefs.hostBName}
            </span>
          </div>
          <span className="text-xs mono text-secondary">
            {turns.length > 0 ? `Turn ${turnIndex + 1} / ${turns.length}` : 'No turns'}
          </span>
        </div>

        <Waveform isPlaying={isPlaying} progress={progress} />

        <div className="flex-row" style={{ justifyContent: 'center', gap: 18 }}>
          <button
            type="button"
            className="btn-icon"
            onClick={() => setTurnIndex((i) => Math.max(0, i - 1))}
            disabled={turnIndex <= 0}
            aria-label="Previous speaker turn"
          >
            <SkipBack size={20} />
          </button>

          <button
            type="button"
            className="play-circle-btn"
            onClick={() => setIsPlaying((p) => !p)}
            disabled={turns.length === 0}
            aria-label={isPlaying ? 'Pause transcript playback' : 'Play transcript playback'}
          >
            {isPlaying ? <Pause size={24} /> : <Play size={24} style={{ marginLeft: 3 }} />}
          </button>

          <button
            type="button"
            className="btn-icon"
            onClick={() => setTurnIndex((i) => Math.min(Math.max(0, turns.length - 1), i + 1))}
            disabled={turnIndex >= turns.length - 1}
            aria-label="Next speaker turn"
          >
            <SkipForward size={20} />
          </button>
        </div>

        <div className="flex-between flex-wrap">
          <div className="chip-row">
            {[0.75, 1, 1.25, 1.5, 2].map((rate) => (
              <button
                key={rate}
                type="button"
                className={`chip ${speed === rate ? 'active' : ''}`}
                style={{ minHeight: 32, padding: '0 10px', fontSize: 12 }}
                onClick={() => setSpeed(rate)}
              >
                {rate}x
              </button>
            ))}
          </div>

          <div className="flex-row flex-wrap" style={{ gap: 8 }}>
            <button
              type="button"
              className="btn btn-secondary"
              disabled={isSynthesizing}
              onClick={handleSynthesize}
            >
              {isSynthesizing ? <Loader2 size={15} /> : <Volume2 size={15} />}
              Synthesize Voices
            </button>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => downloadTranscriptTxt(activeEpisode)}
            >
              <Download size={15} />
              Transcript
            </button>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => downloadEpisodeJson(activeEpisode)}
            >
              <Download size={15} />
              JSON
            </button>
          </div>
        </div>

        {ttsError && (
          <div className="notice notice-warning" role="alert">
            <AlertCircle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
            <span>{ttsError}</span>
          </div>
        )}

        {activeTurn && !activeEpisode.audioUrl && (
          <p className="text-xs text-muted">
            Previewing synchronized transcript pacing. Connect TTS_PROVIDER and TTS_API_KEY in{' '}
            <code className="mono">server/.env</code> for downloadable two-voice audio files.
          </p>
        )}
      </section>

      {/* Synchronized Transcript */}
      <section className="stack-sm">
        <h2 className="section-title">Synchronized transcript</h2>
        {turns.length === 0 ? (
          <div className="card text-sm text-secondary">No transcript turns recorded for this episode.</div>
        ) : (
          turns.map((turn, idx) => {
            const isActive = idx === turnIndex;
            return (
              <div
                key={turn.id || idx}
                role="button"
                tabIndex={0}
                className="card card-clickable stack-sm"
                style={{
                  gap: 6,
                  background: isActive ? 'var(--card-alt)' : 'var(--card)',
                  borderColor: isActive ? 'var(--text)' : 'var(--border)',
                  padding: 16,
                }}
                onClick={() => setTurnIndex(idx)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') setTurnIndex(idx);
                }}
              >
                <div className="flex-between">
                  <span className="badge">{turn.speakerName || `Host ${turn.speaker}`}</span>
                  <span className="text-xs mono text-secondary">
                    {Math.floor(turn.timestampSec / 60)}:
                    {String(Math.floor(turn.timestampSec % 60)).padStart(2, '0')}
                  </span>
                </div>
                <p className="text-sm">{turn.text}</p>
              </div>
            );
          })
        )}
      </section>
    </div>
  );
}
