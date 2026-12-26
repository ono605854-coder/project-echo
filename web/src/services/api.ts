import type {
  DocumentAnalysisResponse,
  LearningEpisode,
  ProviderHealth,
  SourceFileType,
  UserAccount,
  VideoScene,
} from '../types';

export class ApiRequestError extends Error {
  status: number;
  code: string;
  provider?: string;
  missingEnv?: string[];

  constructor(
    message: string,
    status: number,
    code: string,
    provider?: string,
    missingEnv?: string[]
  ) {
    super(message);
    this.name = 'ApiRequestError';
    this.status = status;
    this.code = code;
    this.provider = provider;
    this.missingEnv = missingEnv;
  }
}

// Auth token lives strictly in memory — never persisted to localStorage or sessionStorage.
let authToken: string | null = null;

export function setAuthToken(token: string | null): void {
  authToken = token;
}

export function getAuthToken(): string | null {
  return authToken;
}

async function requestJson<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers);
  if (!headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (authToken) {
    headers.set('Authorization', `Bearer ${authToken}`);
  }

  let response: Response;
  try {
    response = await fetch(path, { ...options, headers });
  } catch {
    throw new ApiRequestError(
      'Backend API server is unreachable. Start the server in /web/server to enable authentication and AI generation.',
      0,
      'NETWORK_UNAVAILABLE'
    );
  }

  const contentType = response.headers.get('content-type') || '';
  const body = contentType.includes('application/json') ? await response.json() : null;

  if (!response.ok) {
    throw new ApiRequestError(
      body?.message || `Request failed (${response.status})`,
      response.status,
      body?.code || 'HTTP_ERROR',
      body?.provider,
      Array.isArray(body?.missingEnv) ? body.missingEnv : undefined
    );
  }

  return body as T;
}

export const api = {
  health: () => requestJson<ProviderHealth>('/api/health'),

  register: (payload: { email: string; password: string; displayName: string }) =>
    requestJson<{ token: string; user: UserAccount }>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  login: (payload: { email: string; password: string }) =>
    requestJson<{ token: string; user: UserAccount }>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  me: () => requestJson<{ user: UserAccount }>('/api/auth/me'),

  logout: () =>
    requestJson<{ ok: boolean }>('/api/auth/logout', {
      method: 'POST',
    }),

  analyzeDocument: (payload: {
    title: string;
    sourceType: SourceFileType;
    extractedText: string;
    language: string;
    difficulty: 'Beginner' | 'Intermediate' | 'Advanced';
  }) =>
    requestJson<{ analysis: DocumentAnalysisResponse; model: string }>('/api/documents/analyze', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  generatePodcast: (payload: {
    title: string;
    extractedText: string;
    language: string;
    difficulty: 'Beginner' | 'Intermediate' | 'Advanced';
    tone: string;
    durationMinutes: number;
    hostAName: string;
    hostBName: string;
  }) =>
    requestJson<{ episode: Partial<LearningEpisode>; model: string }>('/api/podcasts/generate', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  synthesizePodcastAudio: (payload: {
    episodeId: string;
    hostAVoice: string;
    hostBVoice: string;
    turns: Array<{ id: string; speaker: 'A' | 'B'; text: string }>;
  }) =>
    requestJson<{ audioUrl?: string }>('/api/podcasts/synthesize', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  requestVideoRender: (payload: {
    episodeId: string;
    title: string;
    scenes: VideoScene[];
  }) =>
    requestJson<{ jobUrl?: string }>('/api/videos/generate', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  listEpisodes: () => requestJson<{ episodes: LearningEpisode[] }>('/api/episodes'),

  saveEpisode: (episode: LearningEpisode) =>
    requestJson<{ ok: boolean; id: string }>(`/api/episodes/${encodeURIComponent(episode.id)}`, {
      method: 'PUT',
      body: JSON.stringify(episode),
    }),

  deleteEpisode: (id: string) =>
    requestJson<{ ok: boolean }>(`/api/episodes/${encodeURIComponent(id)}`, {
      method: 'DELETE',
    }),
};
