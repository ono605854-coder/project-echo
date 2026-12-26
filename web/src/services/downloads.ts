import type { LearningEpisode } from '../types';

function triggerDownload(filename: string, content: string, mimeType: string) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

function sanitizeFilename(name: string): string {
  return name.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '') || 'project-echo';
}

function formatSrtTime(totalSeconds: number): string {
  const clamped = Math.max(0, totalSeconds);
  const hrs = Math.floor(clamped / 3600);
  const mins = Math.floor((clamped % 3600) / 60);
  const secs = Math.floor(clamped % 60);
  const ms = Math.floor((clamped - Math.floor(clamped)) * 1000);
  const pad = (n: number, len = 2) => String(n).padStart(len, '0');
  return `${pad(hrs)}:${pad(mins)}:${pad(secs)},${pad(ms, 3)}`;
}

export function downloadTranscriptTxt(episode: LearningEpisode) {
  const lines = [
    episode.title,
    `Language: ${episode.language} | Difficulty: ${episode.difficulty} | Duration: ${episode.durationMinutes}m`,
    '',
    'SUMMARY',
    episode.summary,
    '',
    'TRANSCRIPT',
    ...episode.scriptTurns.map((t) => `[${formatSrtTime(t.timestampSec)}] ${t.speakerName}: ${t.text}`),
  ];
  triggerDownload(`${sanitizeFilename(episode.title)}-transcript.txt`, lines.join('\n'), 'text/plain;charset=utf-8');
}

export function downloadSubtitlesSrt(episode: LearningEpisode) {
  let cursor = 0;
  const blocks = episode.scenes.map((scene, index) => {
    const start = formatSrtTime(cursor);
    cursor += scene.durationSec;
    const end = formatSrtTime(cursor);
    return `${index + 1}\n${start} --> ${end}\n${scene.title}: ${scene.caption}\n`;
  });
  triggerDownload(`${sanitizeFilename(episode.title)}-subtitles.srt`, blocks.join('\n'), 'application/x-subrip;charset=utf-8');
}

export function downloadEpisodeJson(episode: LearningEpisode) {
  triggerDownload(
    `${sanitizeFilename(episode.title)}-episode.json`,
    JSON.stringify(episode, null, 2),
    'application/json;charset=utf-8'
  );
}
