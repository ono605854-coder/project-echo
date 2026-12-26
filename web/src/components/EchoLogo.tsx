import { AudioLines } from 'lucide-react';

interface EchoLogoProps {
  compact?: boolean;
}

export function EchoLogo({ compact = false }: EchoLogoProps) {
  return (
    <div className="echo-logo">
      <span className="echo-logo-mark" aria-hidden="true">
        <AudioLines size={compact ? 17 : 18} strokeWidth={2} />
      </span>
      <span className="echo-logo-text">
        <span className="echo-logo-title">Project Echo</span>
        {!compact && <span className="echo-logo-sub">AI Learning Studio</span>}
      </span>
    </div>
  );
}
