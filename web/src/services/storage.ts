import type { LearningEpisode, UserPreferences } from '../types';

const PREFS_KEY = 'project_echo_prefs_v1';
const EPISODES_KEY = 'project_echo_episodes_v1';

export const DEFAULT_PREFS: UserPreferences = {
  themeMode: 'light',
  defaultLanguage: 'English',
  defaultDifficulty: 'Intermediate',
  defaultTone: 'Conversational',
  defaultDurationMinutes: 5,
  hostAName: 'Nova',
  hostBName: 'Kai',
  hostAVoice: 'configurable-voice-a',
  hostBVoice: 'configurable-voice-b',
};

export function loadPreferences(): UserPreferences {
  try {
    const raw = localStorage.getItem(PREFS_KEY);
    if (!raw) return DEFAULT_PREFS;
    return { ...DEFAULT_PREFS, ...(JSON.parse(raw) as Partial<UserPreferences>) };
  } catch {
    return DEFAULT_PREFS;
  }
}

export function savePreferences(prefs: UserPreferences): void {
  try {
    localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
  } catch {
    // Ignore storage quota errors
  }
}

export function loadLocalEpisodes(): LearningEpisode[] {
  try {
    const raw = localStorage.getItem(EPISODES_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as LearningEpisode[]) : [];
  } catch {
    return [];
  }
}

export function saveLocalEpisodes(episodes: LearningEpisode[]): void {
  try {
    localStorage.setItem(EPISODES_KEY, JSON.stringify(episodes));
  } catch {
    // Ignore storage quota errors
  }
}
