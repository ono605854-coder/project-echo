interface WaveformProps {
  isPlaying: boolean;
  progress: number;
  barCount?: number;
}

export function Waveform({ isPlaying, progress, barCount = 44 }: WaveformProps) {
  const activeCount = Math.floor(Math.max(0, Math.min(1, progress)) * barCount);

  return (
    <div
      role="img"
      aria-label={isPlaying ? 'Audio waveform playing' : 'Audio waveform paused'}
      style={{
        display: 'flex',
        alignItems: 'center',
        gap: 3,
        height: 48,
        width: '100%',
      }}
    >
      {Array.from({ length: barCount }).map((_, idx) => {
        const seed = Math.abs(Math.sin(idx * 0.65) * 0.7 + Math.cos(idx * 0.28) * 0.3);
        const heightPct = isPlaying ? 24 + ((seed * 70 + (idx % 3) * 8) % 76) : 18 + seed * 48;
        const isActive = idx <= activeCount;
        return (
          <span
            key={idx}
            style={{
              flex: 1,
              height: `${Math.round(heightPct)}%`,
              borderRadius: 999,
              background: isActive ? 'var(--text)' : 'var(--border)',
              transition: 'height 0.22s ease, background 0.15s ease',
            }}
          />
        );
      })}
    </div>
  );
}
