import { useEffect, useRef } from 'react';
import type { VideoScene } from '../types';

interface VideoStageProps {
  scene: VideoScene | null;
  sceneIndex: number;
  totalScenes: number;
  isPlaying: boolean;
  showSubtitles: boolean;
  elapsedSec: number;
}

export function VideoStage({
  scene,
  sceneIndex,
  totalScenes,
  isPlaying,
  showSubtitles,
  elapsedSec,
}: VideoStageProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return undefined;
    const ctx = canvas.getContext('2d');
    if (!ctx) return undefined;

    let rafId = 0;

    const draw = (timeMs: number) => {
      const w = canvas.width;
      const h = canvas.height;
      const t = isPlaying ? timeMs * 0.001 : elapsedSec * 0.5;

      // Dark charcoal stage backdrop
      ctx.fillStyle = '#141414';
      ctx.fillRect(0, 0, w, h);

      // Subtle architectural grid
      ctx.strokeStyle = 'rgba(255,255,255,0.06)';
      ctx.lineWidth = 1;
      for (let x = 64; x < w; x += 64) {
        ctx.beginPath();
        ctx.moveTo(x, 0);
        ctx.lineTo(x, h);
        ctx.stroke();
      }
      for (let y = 64; y < h; y += 64) {
        ctx.beginPath();
        ctx.moveTo(0, y);
        ctx.lineTo(w, y);
        ctx.stroke();
      }

      if (!scene) {
        ctx.fillStyle = '#aaaaaa';
        ctx.font = '500 26px Inter, sans-serif';
        ctx.textAlign = 'center';
        ctx.fillText('No scenes added yet. Add or generate scenes below.', w / 2, h / 2);
        return;
      }

      // Header metadata
      ctx.fillStyle = '#9a9a9a';
      ctx.font = '600 18px "JetBrains Mono", monospace';
      ctx.textAlign = 'left';
      ctx.fillText(
        `SCENE ${String(sceneIndex + 1).padStart(2, '0')} / ${String(totalScenes).padStart(2, '0')}  •  ${scene.visualType.toUpperCase()}`,
        56,
        62
      );

      // Visual diagram based on scene type
      const cx = w / 2;
      const cy = h * 0.44;
      ctx.strokeStyle = '#ffffff';
      ctx.fillStyle = '#ffffff';

      if (scene.visualType === 'concept') {
        const pulse = Math.sin(t * 2) * 8;
        ctx.lineWidth = 2;
        ctx.strokeStyle = 'rgba(255,255,255,0.28)';
        ctx.beginPath();
        ctx.arc(cx, cy, 108 + pulse, 0, Math.PI * 2);
        ctx.stroke();

        ctx.strokeStyle = 'rgba(255,255,255,0.65)';
        ctx.beginPath();
        ctx.arc(cx, cy, 72, 0, Math.PI * 2);
        ctx.stroke();

        for (let i = 0; i < 4; i += 1) {
          const angle = t * 0.7 + (i * Math.PI) / 2;
          const nx = cx + Math.cos(angle) * 140;
          const ny = cy + Math.sin(angle) * 76;
          ctx.strokeStyle = 'rgba(255,255,255,0.25)';
          ctx.beginPath();
          ctx.moveTo(cx, cy);
          ctx.lineTo(nx, ny);
          ctx.stroke();
          ctx.fillStyle = '#ffffff';
          ctx.beginPath();
          ctx.arc(nx, ny, 7, 0, Math.PI * 2);
          ctx.fill();
        }
        ctx.fillStyle = '#ffffff';
        ctx.beginPath();
        ctx.arc(cx, cy, 12, 0, Math.PI * 2);
        ctx.fill();
      } else if (scene.visualType === 'comparison') {
        const boxW = 240;
        const boxH = 148;
        const offset = 34;
        ctx.lineWidth = 1.5;
        ctx.strokeStyle = 'rgba(255,255,255,0.75)';
        ctx.strokeRect(cx - boxW - offset, cy - boxH / 2, boxW, boxH);
        ctx.strokeRect(cx + offset, cy - boxH / 2, boxW, boxH);
        ctx.fillStyle = 'rgba(255,255,255,0.08)';
        ctx.fillRect(cx - boxW - offset, cy - boxH / 2, boxW, boxH);
        ctx.fillStyle = '#ffffff';
        ctx.font = '600 22px Inter, sans-serif';
        ctx.textAlign = 'center';
        ctx.fillText('A', cx - boxW / 2 - offset, cy + 8);
        ctx.fillText('B', cx + boxW / 2 + offset, cy + 8);
      } else if (scene.visualType === 'formula') {
        ctx.strokeStyle = 'rgba(255,255,255,0.35)';
        ctx.lineWidth = 1.5;
        ctx.strokeRect(cx - 290, cy - 68, 580, 136);
        ctx.fillStyle = '#ffffff';
        ctx.font = '500 32px "JetBrains Mono", monospace';
        ctx.textAlign = 'center';
        ctx.fillText(scene.title.slice(0, 26), cx, cy + 12);
      } else if (scene.visualType === 'timeline') {
        ctx.strokeStyle = 'rgba(255,255,255,0.5)';
        ctx.lineWidth = 2;
        ctx.beginPath();
        ctx.moveTo(140, cy);
        ctx.lineTo(w - 140, cy);
        ctx.stroke();
        const activeStep = Math.floor(t) % 4;
        for (let i = 0; i < 4; i += 1) {
          const x = 180 + i * ((w - 360) / 3);
          ctx.beginPath();
          ctx.arc(x, cy, i === activeStep ? 14 : 8, 0, Math.PI * 2);
          ctx.fillStyle = i === activeStep ? '#ffffff' : '#666666';
          ctx.fill();
        }
      } else {
        // takeaway bars
        for (let i = 0; i < 3; i += 1) {
          const y = cy - 52 + i * 44;
          const barW = 280 + ((i + 1) * 70);
          ctx.fillStyle = i === 0 ? '#ffffff' : 'rgba(255,255,255,0.35)';
          ctx.fillRect(cx - barW / 2, y, barW, 12);
        }
      }

      // Scene title
      ctx.fillStyle = '#ffffff';
      ctx.font = '600 34px Inter, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(scene.title, w / 2, h - 134);

      if (isPlaying) {
        rafId = requestAnimationFrame(draw);
      }
    };

    draw(performance.now());
    return () => {
      if (rafId) cancelAnimationFrame(rafId);
    };
  }, [scene, sceneIndex, totalScenes, isPlaying, elapsedSec]);

  return (
    <div className="video-stage-wrap">
      <canvas ref={canvasRef} width={1280} height={720} aria-label="Animated educational scene preview" />
      {showSubtitles && scene?.caption && (
        <div className="subtitle-overlay">
          <span className="subtitle-pill">{scene.caption}</span>
        </div>
      )}
    </div>
  );
}
