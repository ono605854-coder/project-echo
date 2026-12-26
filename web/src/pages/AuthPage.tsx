import { useState, type FormEvent } from 'react';
import { AlertCircle, ArrowLeft, Loader2 } from 'lucide-react';
import { EchoLogo } from '../components/EchoLogo';
import { ApiRequestError, api, setAuthToken } from '../services/api';
import type { UserAccount } from '../types';

interface AuthPageProps {
  initialMode: 'login' | 'register';
  onSuccess: (user: UserAccount) => void;
  onBack: () => void;
  onContinueOffline: () => void;
}

export function AuthPage({ initialMode, onSuccess, onBack, onContinueOffline }: AuthPageProps) {
  const [mode, setMode] = useState<'login' | 'register'>(initialMode);
  const [displayName, setDisplayName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const response =
        mode === 'register'
          ? await api.register({ email: email.trim(), password, displayName: displayName.trim() })
          : await api.login({ email: email.trim(), password });
      setAuthToken(response.token);
      onSuccess(response.user);
    } catch (err) {
      if (err instanceof ApiRequestError) {
        setError(err.message);
      } else {
        setError('Authentication failed. Please try again.');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-root">
      <div className="auth-card">
        <div className="flex-between">
          <EchoLogo compact />
          <button type="button" className="btn-icon" onClick={onBack} aria-label="Back to landing page">
            <ArrowLeft size={18} />
          </button>
        </div>

        <div className="stack-sm">
          <h1 className="page-title" style={{ fontSize: 24 }}>
            {mode === 'register' ? 'Create your account' : 'Sign in to Project Echo'}
          </h1>
          <p className="text-sm text-secondary">
            {mode === 'register'
              ? 'Register with the separate Node.js backend API to sync episodes and run AI generation.'
              : 'Use your account credentials to access protected AI generation endpoints.'}
          </p>
        </div>

        <div className="chip-row">
          <button
            type="button"
            className={`chip ${mode === 'login' ? 'active' : ''}`}
            onClick={() => {
              setMode('login');
              setError(null);
            }}
          >
            Sign In
          </button>
          <button
            type="button"
            className={`chip ${mode === 'register' ? 'active' : ''}`}
            onClick={() => {
              setMode('register');
              setError(null);
            }}
          >
            Create Account
          </button>
        </div>

        {error && (
          <div className="notice notice-error" role="alert">
            <AlertCircle size={17} style={{ flexShrink: 0, marginTop: 2 }} />
            <span>{error}</span>
          </div>
        )}

        <form className="stack-md" onSubmit={handleSubmit}>
          {mode === 'register' && (
            <label className="field">
              <span className="label">Full name</span>
              <input
                className="input"
                type="text"
                required
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
                placeholder="Alex Morgan"
                autoComplete="name"
              />
            </label>
          )}

          <label className="field">
            <span className="label">Email address</span>
            <input
              className="input"
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@university.edu"
              autoComplete="email"
            />
          </label>

          <label className="field">
            <span className="label">Password</span>
            <input
              className="input"
              type="password"
              required
              minLength={mode === 'register' ? 8 : 1}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder={mode === 'register' ? 'Minimum 8 characters' : 'Enter password'}
              autoComplete={mode === 'register' ? 'new-password' : 'current-password'}
            />
          </label>

          <button type="submit" className="btn btn-primary" disabled={loading} style={{ width: '100%' }}>
            {loading && <Loader2 size={16} className="spin" />}
            {mode === 'register' ? 'Create Account' : 'Sign In'}
          </button>
        </form>

        <hr className="divider" />

        <div className="stack-sm">
          <button type="button" className="btn btn-secondary" onClick={onContinueOffline} style={{ width: '100%' }}>
            Preview PDF Upload Without Signing In
          </button>
          <p className="text-xs text-muted" style={{ textAlign: 'center' }}>
            Sessions use short-lived in-memory Bearer tokens. API keys remain server-side only.
          </p>
        </div>
      </div>
    </div>
  );
}
