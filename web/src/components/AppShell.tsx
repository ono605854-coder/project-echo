import type { ReactNode } from 'react';
import {
  BookOpen,
  Film,
  FolderOpen,
  Home,
  LogOut,
  Mic,
  Moon,
  Settings,
  Sun,
  Upload,
} from 'lucide-react';
import type { NavRoute, UserAccount } from '../types';
import { EchoLogo } from './EchoLogo';

interface AppShellProps {
  route: NavRoute;
  onNavigate: (route: NavRoute) => void;
  user: UserAccount | null;
  isDark: boolean;
  onToggleTheme: () => void;
  onSignOut: () => void;
  children: ReactNode;
}

const NAV_ITEMS: Array<{ route: NavRoute; label: string; shortLabel: string; icon: typeof Home }> = [
  { route: 'dashboard', label: 'Dashboard', shortLabel: 'Home', icon: Home },
  { route: 'upload', label: 'Upload Material', shortLabel: 'Upload', icon: Upload },
  { route: 'podcast', label: 'Podcast Studio', shortLabel: 'Podcast', icon: Mic },
  { route: 'video', label: 'Video Studio', shortLabel: 'Video', icon: Film },
  { route: 'learn', label: 'Learning Center', shortLabel: 'Learn', icon: BookOpen },
  { route: 'library', label: 'Library', shortLabel: 'Library', icon: FolderOpen },
];

const MOBILE_TABS = NAV_ITEMS.slice(0, 4).concat([
  { route: 'library', label: 'Library', shortLabel: 'Library', icon: FolderOpen },
]);

export function AppShell({
  route,
  onNavigate,
  user,
  isDark,
  onToggleTheme,
  onSignOut,
  children,
}: AppShellProps) {
  return (
    <div className="app-shell">
      <aside className="sidebar" aria-label="Primary navigation">
        <div className="sidebar-brand">
          <EchoLogo />
        </div>

        <nav className="sidebar-nav">
          {NAV_ITEMS.map(({ route: itemRoute, label, icon: Icon }) => (
            <button
              key={itemRoute}
              type="button"
              className={`nav-item ${route === itemRoute ? 'active' : ''}`}
              onClick={() => onNavigate(itemRoute)}
            >
              <Icon size={18} strokeWidth={1.75} aria-hidden="true" />
              <span>{label}</span>
            </button>
          ))}
        </nav>

        <div className="sidebar-footer">
          <button
            type="button"
            className={`nav-item ${route === 'settings' ? 'active' : ''}`}
            onClick={() => onNavigate('settings')}
          >
            <Settings size={18} strokeWidth={1.75} aria-hidden="true" />
            <span>Settings</span>
          </button>

          <button type="button" className="nav-item" onClick={onToggleTheme}>
            {isDark ? <Sun size={18} strokeWidth={1.75} /> : <Moon size={18} strokeWidth={1.75} />}
            <span>{isDark ? 'Light Mode' : 'Dark Mode'}</span>
          </button>

          {user ? (
            <button type="button" className="nav-item" onClick={onSignOut}>
              <LogOut size={18} strokeWidth={1.75} aria-hidden="true" />
              <span>Sign Out</span>
            </button>
          ) : (
            <button type="button" className="nav-item" onClick={() => onNavigate('auth')}>
              <span className="text-sm">Sign In</span>
            </button>
          )}
        </div>
      </aside>

      <div className="main-area">
        <header className="mobile-topbar">
          <EchoLogo compact />
          <div className="flex-row" style={{ gap: 4 }}>
            <button
              type="button"
              className="btn-icon"
              onClick={onToggleTheme}
              aria-label={isDark ? 'Switch to light mode' : 'Switch to dark mode'}
            >
              {isDark ? <Sun size={18} /> : <Moon size={18} />}
            </button>
            <button
              type="button"
              className={`btn-icon ${route === 'settings' ? 'active' : ''}`}
              onClick={() => onNavigate('settings')}
              aria-label="Open settings"
            >
              <Settings size={18} />
            </button>
          </div>
        </header>

        <main>{children}</main>

        <nav className="mobile-bottomnav" aria-label="Mobile navigation">
          <div className="mobile-bottomnav-grid">
            {MOBILE_TABS.map(({ route: tabRoute, shortLabel, icon: Icon }) => (
              <button
                key={tabRoute}
                type="button"
                className={`mobile-tab ${route === tabRoute ? 'active' : ''}`}
                onClick={() => onNavigate(tabRoute)}
              >
                <Icon size={19} strokeWidth={route === tabRoute ? 2.1 : 1.65} aria-hidden="true" />
                <span>{shortLabel}</span>
              </button>
            ))}
          </div>
        </nav>
      </div>
    </div>
  );
}
