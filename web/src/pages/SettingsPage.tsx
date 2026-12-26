import { AlertTriangle, CheckCircle2, LogOut, RefreshCw } from 'lucide-react';
import type { ProviderHealth, ThemeMode, UserAccount, UserPreferences } from '../types';

interface SettingsPageProps {
  user: UserAccount | null;
  prefs: UserPreferences;
  health: ProviderHealth | null;
  healthError: string | null;
  onRefreshHealth: () => void;
  onUpdatePrefs: (patch: Partial<UserPreferences>) => void;
  onSignOut: () => void;
  onOpenAuth: () => void;
}

export function SettingsPage({
  user,
  prefs,
  health,
  healthError,
  onRefreshHealth,
  onUpdatePrefs,
  onSignOut,
  onOpenAuth,
}: SettingsPageProps) {
  return (
    <div className="page-container">
      <header className="stack-sm">
        <span className="eyebrow">Settings</span>
        <h1 className="page-title">Account & studio configuration</h1>
      </header>

      {/* Account */}
      <section className="card stack-md">
        <h2 className="section-title">Account</h2>
        {user ? (
          <div className="flex-between flex-wrap">
            <div className="stack-sm" style={{ gap: 2 }}>
              <strong className="card-title">{user.displayName}</strong>
              <span className="text-sm text-secondary">{user.email}</span>
            </div>
            <button type="button" className="btn btn-danger-outline" onClick={onSignOut}>
              <LogOut size={15} />
              Sign Out
            </button>
          </div>
        ) : (
          <div className="flex-between flex-wrap">
            <p className="text-sm text-secondary">
              Not signed in. Authenticate with the backend API to access Gemini generation endpoints.
            </p>
            <button type="button" className="btn btn-primary" onClick={onOpenAuth}>
              Sign In
            </button>
          </div>
        )}
      </section>

      {/* Appearance */}
      <section className="card stack-md">
        <h2 className="section-title">Appearance</h2>
        <div className="chip-row">
          {(['light', 'dark', 'system'] as ThemeMode[]).map((mode) => (
            <button
              key={mode}
              type="button"
              className={`chip ${prefs.themeMode === mode ? 'active' : ''}`}
              onClick={() => onUpdatePrefs({ themeMode: mode })}
            >
              {mode[0].toUpperCase() + mode.slice(1)}
            </button>
          ))}
        </div>
      </section>

      {/* Two-Host Voices & Defaults */}
      <section className="card stack-md">
        <h2 className="section-title">Podcast hosts & TTS provider IDs</h2>
        <div className="grid-2">
          <label className="field">
            <span className="label">Host A name (Teacher)</span>
            <input
              className="input"
              value={prefs.hostAName}
              onChange={(e) => onUpdatePrefs({ hostAName: e.target.value })}
            />
          </label>
          <label className="field">
            <span className="label">Host A voice ID</span>
            <input
              className="input mono"
              value={prefs.hostAVoice}
              onChange={(e) => onUpdatePrefs({ hostAVoice: e.target.value })}
            />
          </label>
          <label className="field">
            <span className="label">Host B name (Curious)</span>
            <input
              className="input"
              value={prefs.hostBName}
              onChange={(e) => onUpdatePrefs({ hostBName: e.target.value })}
            />
          </label>
          <label className="field">
            <span className="label">Host B voice ID</span>
            <input
              className="input mono"
              value={prefs.hostBVoice}
              onChange={(e) => onUpdatePrefs({ hostBVoice: e.target.value })}
            />
          </label>
        </div>
      </section>

      {/* Backend Provider Status */}
      <section className="card stack-md">
        <div className="flex-between">
          <h2 className="section-title">Backend integration status</h2>
          <button type="button" className="btn btn-secondary" onClick={onRefreshHealth}>
            <RefreshCw size={15} />
            Check
          </button>
        </div>

        {healthError ? (
          <div className="notice notice-warning">
            <AlertTriangle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
            <span>{healthError}</span>
          </div>
        ) : health ? (
          <div className="stack-sm">
            {[
              {
                label: 'Gemini AI (Analysis & Script)',
                ok: health.providers.geminiConfigured,
                detail: health.providers.geminiConfigured
                  ? health.providers.geminiModel || 'Configured'
                  : 'Missing GEMINI_API_KEY in server/.env',
              },
              {
                label: 'TTS Voice Synthesis',
                ok: health.providers.ttsConfigured,
                detail: health.providers.ttsConfigured
                  ? health.providers.ttsProvider || 'Configured'
                  : 'Missing TTS_PROVIDER / TTS_API_KEY in server/.env',
              },
              {
                label: 'Server Video Rendering',
                ok: health.providers.videoConfigured,
                detail: health.providers.videoConfigured
                  ? health.providers.videoProvider || 'Configured'
                  : 'Missing VIDEO_PROVIDER / VIDEO_API_KEY in server/.env',
              },
            ].map((row) => (
              <div key={row.label} className="card-alt flex-between flex-wrap" style={{ padding: 14 }}>
                <div className="stack-sm" style={{ gap: 2 }}>
                  <strong className="text-sm">{row.label}</strong>
                  <span className="text-xs text-secondary">{row.detail}</span>
                </div>
                <span className={`badge ${row.ok ? 'badge-success' : 'badge-warning'}`}>
                  {row.ok ? <CheckCircle2 size={12} /> : <AlertTriangle size={12} />}
                  {row.ok ? 'Configured' : 'Pending'}
                </span>
              </div>
            ))}
          </div>
        ) : (
          <p className="text-sm text-secondary">Checking backend health...</p>
        )}
      </section>
    </div>
  );
}
