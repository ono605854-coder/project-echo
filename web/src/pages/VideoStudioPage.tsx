import { useEffect, useState } from 'react';
import {
  AlertCircle,
  Download,
  Film,
  Loader2,
  Pause,
  Play,
  Plus,
  Subtitles,
  Trash2,
} from 'lucide-react';
import { VideoStage } from '../components/VideoStage';
import { ApiRequestError, api } from '../services/api';
import { downloadEpisodeJson, downloadSubtitlesSrt } from '../services/downloads';
import type { LearningEpisode, SceneVisualType, UserAccount, VideoScene } from '../types';

interface VideoStudioPageProps {
  episodes: LearningEpisode[];
  activeEpisode: LearningEpisode | null;
  user: UserAccount | null;
  onSelectEpisode: (id: string) => void;
  onUpdateEpisode: (episode: LearningEpisode) => void;
  onGoToUpload: () => void;
  onRequireAuth: () => void;
}

export function VideoStudioPage({
  episodes,
  activeEpisode,
  user,
  onSelectEpisode,
  onUpdateEpisode,
  onGoToUpload,
  onRequireAuth,
}: VideoStudioPageProps) {
  const [sceneIndex, setSceneIndex] = useState(0);
  const [isPlaying, setIsPlaying] = useState(false);
  const [showSubtitles, setShowSubtitles] = useState(true);
  const [elapsedSec, setElapsedSec] = useState(0);
  const [renderError, setRenderError] = useState<string | null>(null);
  const [isRendering, setIsRendering] = useState(false);

  useEffect(() => {
    setSceneIndex(0);
    setElapsedSec(0);
    setIsPlaying(false);
    setRenderError(null);
  }, [activeEpisode?.id]);

  useEffect(() => {
    if (!isPlaying || !activeEpisode || activeEpisode.scenes.length === 0) return undefined;
    const current = activeEpisode.scenes[sceneIndex];
    const duration = Math.max(2, current?.durationSec || 6);
    const timer = window.setInterval(() => {
      setElapsedSec((prev) => {
        if (prev + 0.2 >= duration) {
          if (sceneIndex < activeEpisode.scenes.length - 1) {
            setSceneIndex((idx) => idx + 1);
            return 0;
          }
          setIsPlaying(false);
          return duration;
        }
        return Number((prev + 0.2).toFixed(2));
      });
    }, 200);
    return () => window.clearInterval(timer);
  }, [isPlaying, activeEpisode, sceneIndex]);

  if (!activeEpisode) {
    return (
      <div className="page-container" style={{ alignItems: 'center', textAlign: 'center', paddingTop: 96 }}>
        <div className="upload-icon-box" style={{ width: 56, height: 56 }}>
          <Film size={24} strokeWidth={1.65} />
        </div>
        <h1 className="page-title" style={{ fontSize: 26 }}>Video Studio</h1>
        <p className="text-sm text-secondary" style={{ maxWidth: 420 }}>
          Create or select an episode to preview scene-based animations, edit synchronized captions,
          and export SRT subtitles.
        </p>
        <button type="button" className="btn btn-primary" onClick={onGoToUpload}>
          Upload Study Material
        </button>
      </div>
    );
  }

  const scenes = activeEpisode.scenes;
  const currentScene = scenes[sceneIndex] || null;
  const sceneDuration = currentScene?.durationSec || 6;

  const updateScene = (index: number, patch: Partial<VideoScene>) => {
    const nextScenes = scenes.map((s, i) => (i === index ? { ...s, ...patch } : s));
    onUpdateEpisode({ ...activeEpisode, scenes: nextScenes });
  };

  const addScene = () => {
    const next: VideoScene = {
      id: `sc_${crypto.randomUUID()}`,
      title: `Scene ${scenes.length + 1}`,
      caption: 'Enter synchronized explanation caption.',
      visualType: 'concept',
      durationSec: 8,
    };
    onUpdateEpisode({ ...activeEpisode, scenes: [...scenes, next] });
    setSceneIndex(scenes.length);
  };

  const removeScene = (index: number) => {
    const nextScenes = scenes.filter((_, i) => i !== index);
    onUpdateEpisode({ ...activeEpisode, scenes: nextScenes });
    setSceneIndex((idx) => Math.max(0, Math.min(idx, nextScenes.length - 1)));
  };

  const handleRenderVideo = async () => {
    setRenderError(null);
    if (!user) {
      onRequireAuth();
      return;
    }
    if (scenes.length === 0) {
      setRenderError('Add at least one scene before requesting video rendering.');
      return;
    }
    setIsRendering(true);
    try {
      await api.requestVideoRender({
        episodeId: activeEpisode.id,
        title: activeEpisode.title,
        scenes,
      });
    } catch (err) {
      if (err instanceof ApiRequestError) {
        setRenderError(err.message);
      } else {
        setRenderError('Video render request failed.');
      }
    } finally {
      setIsRendering(false);
    }
  };

  return (
    <div className="page-container">
      <header className="stack-sm">
        <span className="eyebrow">Video Studio</span>
        <h1 className="page-title">{activeEpisode.title}</h1>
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

      {/* Large Video Preview */}
      <VideoStage
        scene={currentScene}
        sceneIndex={sceneIndex}
        totalScenes={scenes.length}
        isPlaying={isPlaying}
        showSubtitles={showSubtitles}
        elapsedSec={elapsedSec}
      />

      {/* Minimal Playback & Subtitle Controls */}
      <div className="card stack-md">
        <div className="flex-between flex-wrap">
          <div className="flex-row">
            <button
              type="button"
              className="btn btn-primary"
              disabled={scenes.length === 0}
              onClick={() => setIsPlaying((p) => !p)}
            >
              {isPlaying ? <Pause size={16} /> : <Play size={16} />}
              {isPlaying ? 'Pause' : 'Preview Scene'}
            </button>
            <button
              type="button"
              className={`btn ${showSubtitles ? 'btn-secondary' : 'btn-ghost'}`}
              onClick={() => setShowSubtitles((s) => !s)}
            >
              <Subtitles size={16} />
              Subtitles: {showSubtitles ? 'On' : 'Off'}
            </button>
          </div>

          <div className="flex-row flex-wrap" style={{ gap: 8 }}>
            <button
              type="button"
              className="btn btn-secondary"
              disabled={isRendering}
              onClick={handleRenderVideo}
            >
              {isRendering ? <Loader2 size={15} /> : <Film size={15} />}
              Render MP4
            </button>
            <button
              type="button"
              className="btn btn-secondary"
              disabled={scenes.length === 0}
              onClick={() => downloadSubtitlesSrt(activeEpisode)}
            >
              <Download size={15} />
              SRT
            </button>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => downloadEpisodeJson(activeEpisode)}
            >
              <Download size={15} />
              Storyboard
            </button>
          </div>
        </div>

        {/* Minimal Timeline */}
        <div className="progress-track">
          <div
            className="progress-fill"
            style={{ width: `${Math.min(100, Math.round((elapsedSec / sceneDuration) * 100))}%` }}
          />
        </div>

        {renderError && (
          <div className="notice notice-warning" role="alert">
            <AlertCircle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
            <span>{renderError}</span>
          </div>
        )}
      </div>

      {/* Scene Editor */}
      <section className="stack-md">
        <div className="flex-between">
          <h2 className="section-title">Scene storyboard ({scenes.length})</h2>
          <button type="button" className="btn btn-secondary" onClick={addScene}>
            <Plus size={16} />
            Add Scene
          </button>
        </div>

        <div className="stack-sm">
          {scenes.map((scene, idx) => (
            <div
              key={scene.id}
              className="card stack-md"
              style={{
                borderColor: idx === sceneIndex ? 'var(--text)' : 'var(--border)',
              }}
            >
              <div className="flex-between">
                <button
                  type="button"
                  className={`chip ${idx === sceneIndex ? 'active' : ''}`}
                  style={{ minHeight: 32, padding: '0 10px', fontSize: 12 }}
                  onClick={() => {
                    setSceneIndex(idx);
                    setElapsedSec(0);
                  }}
                >
                  Scene {idx + 1}
                </button>
                <button
                  type="button"
                  className="btn-icon"
                  onClick={() => removeScene(idx)}
                  aria-label={`Remove scene ${idx + 1}`}
                >
                  <Trash2 size={16} />
                </button>
              </div>

              <div className="grid-2">
                <label className="field">
                  <span className="label">Title</span>
                  <input
                    className="input"
                    type="text"
                    value={scene.title}
                    onChange={(e) => updateScene(idx, { title: e.target.value })}
                  />
                </label>

                <div className="grid-2" style={{ gap: 10 }}>
                  <label className="field">
                    <span className="label">Visual type</span>
                    <select
                      className="select"
                      value={scene.visualType}
                      onChange={(e) => updateScene(idx, { visualType: e.target.value as SceneVisualType })}
                    >
                      <option value="concept">Concept</option>
                      <option value="comparison">Comparison</option>
                      <option value="formula">Formula</option>
                      <option value="timeline">Timeline</option>
                      <option value="takeaway">Takeaway</option>
                    </select>
                  </label>
                  <label className="field">
                    <span className="label">Duration (s)</span>
                    <input
                      className="input"
                      type="number"
                      min={2}
                      max={180}
                      value={scene.durationSec}
                      onChange={(e) => updateScene(idx, { durationSec: Number(e.target.value) || 6 })}
                    />
                  </label>
                </div>
              </div>

              <label className="field">
                <span className="label">Synchronized subtitle / caption</span>
                <input
                  className="input"
                  type="text"
                  value={scene.caption}
                  onChange={(e) => updateScene(idx, { caption: e.target.value })}
                />
              </label>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
