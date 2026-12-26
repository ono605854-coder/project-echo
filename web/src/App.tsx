import { useCallback, useEffect, useState } from 'react';
import { AppShell } from './components/AppShell';
import { AuthPage } from './pages/AuthPage';
import { DashboardPage } from './pages/DashboardPage';
import { LandingPage } from './pages/LandingPage';
import { LearningCenterPage } from './pages/LearningCenterPage';
import { LibraryPage } from './pages/LibraryPage';
import { PodcastStudioPage } from './pages/PodcastStudioPage';
import { SettingsPage } from './pages/SettingsPage';
import { UploadStudioPage } from './pages/UploadStudioPage';
import { VideoStudioPage } from './pages/VideoStudioPage';
import { api, setAuthToken } from './services/api';
import {
  loadLocalEpisodes,
  loadPreferences,
  saveLocalEpisodes,
  savePreferences,
} from './services/storage';
import type {
  LearningEpisode,
  NavRoute,
  ProviderHealth,
  UserAccount,
  UserPreferences,
} from './types';

function useResolvedDark(themeMode: UserPreferences['themeMode']): boolean {
  const [systemDark, setSystemDark] = useState(
    () => window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches
  );

  useEffect(() => {
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const onChange = (event: MediaQueryListEvent) => setSystemDark(event.matches);
    mq.addEventListener('change', onChange);
    return () => mq.removeEventListener('change', onChange);
  }, []);

  if (themeMode === 'dark') return true;
  if (themeMode === 'light') return false;
  return systemDark;
}

export function App() {
  const [route, setRoute] = useState<NavRoute>('landing');
  const [authMode, setAuthMode] = useState<'login' | 'register'>('login');
  const [user, setUser] = useState<UserAccount | null>(null);
  const [prefs, setPrefs] = useState<UserPreferences>(() => loadPreferences());
  const [episodes, setEpisodes] = useState<LearningEpisode[]>(() => loadLocalEpisodes());
  const [activeEpisodeId, setActiveEpisodeId] = useState<string | null>(
    () => loadLocalEpisodes()[0]?.id ?? null
  );
  const [health, setHealth] = useState<ProviderHealth | null>(null);
  const [healthError, setHealthError] = useState<string | null>(null);

  const isDark = useResolvedDark(prefs.themeMode);

  useEffect(() => {
    document.documentElement.dataset.theme = isDark ? 'dark' : 'light';
  }, [isDark]);

  useEffect(() => {
    savePreferences(prefs);
  }, [prefs]);

  useEffect(() => {
    saveLocalEpisodes(episodes);
  }, [episodes]);

  const refreshHealth = useCallback(async () => {
    setHealthError(null);
    try {
      const data = await api.health();
      setHealth(data);
    } catch (err) {
      setHealth(null);
      setHealthError(
        err instanceof Error
          ? err.message
          : 'Backend API server is unreachable.'
      );
    }
  }, []);

  useEffect(() => {
    void refreshHealth();
  }, [refreshHealth]);

  const handleToggleTheme = () => {
    setPrefs((prev) => ({
      ...prev,
      themeMode: isDark ? 'light' : 'dark',
    }));
  };

  const handleUpdatePrefs = (patch: Partial<UserPreferences>) => {
    setPrefs((prev) => ({ ...prev, ...patch }));
  };

  const handleAuthSuccess = async (account: UserAccount) => {
    setUser(account);
    setRoute('dashboard');
    try {
      const remote = await api.listEpisodes();
      if (remote.episodes.length > 0) {
        setEpisodes(remote.episodes);
        setActiveEpisodeId(remote.episodes[0].id);
      }
    } catch {
      // Keep local workspace cache if sync is unavailable
    }
  };

  const handleSignOut = async () => {
    try {
      await api.logout();
    } catch {
      // Ignore network errors during sign out
    }
    setAuthToken(null);
    setUser(null);
    setRoute('landing');
  };

  const handleEpisodeCreated = (episode: LearningEpisode) => {
    setEpisodes((prev) => [episode, ...prev]);
    setActiveEpisodeId(episode.id);
    setRoute('podcast');
    if (user) {
      void api.saveEpisode(episode).catch(() => {});
    }
  };

  const handleUpdateEpisode = (updated: LearningEpisode) => {
    setEpisodes((prev) => prev.map((ep) => (ep.id === updated.id ? updated : ep)));
    if (user) {
      void api.saveEpisode(updated).catch(() => {});
    }
  };

  const handleToggleFavorite = (episodeId: string) => {
    setEpisodes((prev) =>
      prev.map((ep) => (ep.id === episodeId ? { ...ep, favorite: !ep.favorite } : ep))
    );
  };

  const handleDeleteEpisode = (episodeId: string) => {
    setEpisodes((prev) => prev.filter((ep) => ep.id !== episodeId));
    if (activeEpisodeId === episodeId) {
      setActiveEpisodeId(null);
    }
    if (user) {
      void api.deleteEpisode(episodeId).catch(() => {});
    }
  };

  const activeEpisode = episodes.find((ep) => ep.id === activeEpisodeId) || episodes[0] || null;

  if (route === 'landing') {
    return (
      <LandingPage
        isDark={isDark}
        onToggleTheme={handleToggleTheme}
        onOpenAuth={(mode) => {
          setAuthMode(mode);
          setRoute('auth');
        }}
        onEnterWorkspace={() => setRoute('upload')}
      />
    );
  }

  if (route === 'auth') {
    return (
      <AuthPage
        initialMode={authMode}
        onSuccess={handleAuthSuccess}
        onBack={() => setRoute('landing')}
        onContinueOffline={() => setRoute('upload')}
      />
    );
  }

  return (
    <AppShell
      route={route}
      onNavigate={setRoute}
      user={user}
      isDark={isDark}
      onToggleTheme={handleToggleTheme}
      onSignOut={handleSignOut}
    >
      {route === 'dashboard' && (
        <DashboardPage
          user={user}
          episodes={episodes}
          health={health}
          healthError={healthError}
          onNavigate={setRoute}
          onSelectEpisode={(id, dest) => {
            setActiveEpisodeId(id);
            setRoute(dest);
          }}
        />
      )}

      {route === 'upload' && (
        <UploadStudioPage
          user={user}
          prefs={prefs}
          onEpisodeCreated={handleEpisodeCreated}
          onRequireAuth={() => {
            setAuthMode('login');
            setRoute('auth');
          }}
        />
      )}

      {route === 'podcast' && (
        <PodcastStudioPage
          episodes={episodes}
          activeEpisode={activeEpisode}
          user={user}
          prefs={prefs}
          onSelectEpisode={setActiveEpisodeId}
          onGoToUpload={() => setRoute('upload')}
          onRequireAuth={() => {
            setAuthMode('login');
            setRoute('auth');
          }}
        />
      )}

      {route === 'video' && (
        <VideoStudioPage
          episodes={episodes}
          activeEpisode={activeEpisode}
          user={user}
          onSelectEpisode={setActiveEpisodeId}
          onUpdateEpisode={handleUpdateEpisode}
          onGoToUpload={() => setRoute('upload')}
          onRequireAuth={() => {
            setAuthMode('login');
            setRoute('auth');
          }}
        />
      )}

      {route === 'learn' && (
        <LearningCenterPage
          episodes={episodes}
          activeEpisode={activeEpisode}
          onSelectEpisode={setActiveEpisodeId}
          onGoToUpload={() => setRoute('upload')}
        />
      )}

      {route === 'library' && (
        <LibraryPage
          episodes={episodes}
          onSelectEpisode={(id, dest) => {
            setActiveEpisodeId(id);
            setRoute(dest);
          }}
          onToggleFavorite={handleToggleFavorite}
          onDeleteEpisode={handleDeleteEpisode}
          onGoToUpload={() => setRoute('upload')}
        />
      )}

      {route === 'settings' && (
        <SettingsPage
          user={user}
          prefs={prefs}
          health={health}
          healthError={healthError}
          onRefreshHealth={() => {
            void refreshHealth();
          }}
          onUpdatePrefs={handleUpdatePrefs}
          onSignOut={handleSignOut}
          onOpenAuth={() => {
            setAuthMode('login');
            setRoute('auth');
          }}
        />
      )}
    </AppShell>
  );
}
export default App;
