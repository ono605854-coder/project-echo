import crypto from 'node:crypto';
import cors from 'cors';
import express, { type NextFunction, type Request, type Response } from 'express';
import { z } from 'zod';

const PORT = Number(process.env.PORT || 8787);
const FRONTEND_ORIGIN = process.env.FRONTEND_ORIGIN || 'http://localhost:5173';
const SESSION_SECRET = process.env.SESSION_SECRET || crypto.randomBytes(32).toString('hex');
const GEMINI_API_KEY = (process.env.GEMINI_API_KEY || '').trim();
const GEMINI_MODEL = (process.env.GEMINI_MODEL || 'gemini-2.5-flash').trim();
const TTS_PROVIDER = (process.env.TTS_PROVIDER || '').trim();
const TTS_API_KEY = (process.env.TTS_API_KEY || '').trim();
const VIDEO_PROVIDER = (process.env.VIDEO_PROVIDER || '').trim();
const VIDEO_API_KEY = (process.env.VIDEO_API_KEY || '').trim();

const TOKEN_TTL_MS = 1000 * 60 * 60 * 24 * 7;

interface UserRecord {
  id: string;
  email: string;
  displayName: string;
  passwordSalt: string;
  passwordHash: string;
  createdAt: string;
}

interface EpisodeRecord {
  id: string;
  ownerId: string;
  payload: Record<string, unknown>;
  updatedAt: string;
}

// Starter in-memory store. Swap for PostgreSQL/Firestore in production deployment.
const usersByEmail = new Map<string, UserRecord>();
const usersById = new Map<string, UserRecord>();
const episodesById = new Map<string, EpisodeRecord>();

interface AuthedRequest extends Request {
  user?: UserRecord;
}

function hashPassword(password: string, saltHex: string): string {
  return crypto.scryptSync(password, Buffer.from(saltHex, 'hex'), 64).toString('hex');
}

function verifyPassword(password: string, saltHex: string, storedHashHex: string): boolean {
  const computed = Buffer.from(hashPassword(password, saltHex), 'hex');
  const stored = Buffer.from(storedHashHex, 'hex');
  if (computed.length !== stored.length) return false;
  return crypto.timingSafeEqual(computed, stored);
}

function signToken(userId: string): string {
  const payload = Buffer.from(
    JSON.stringify({ sub: userId, exp: Date.now() + TOKEN_TTL_MS }),
    'utf8'
  ).toString('base64url');
  const sig = crypto.createHmac('sha256', SESSION_SECRET).update(payload).digest('base64url');
  return `${payload}.${sig}`;
}

function verifyToken(token: string): string | null {
  const parts = token.split('.');
  if (parts.length !== 2) return null;
  const [payload, sig] = parts;
  const expectedSig = crypto.createHmac('sha256', SESSION_SECRET).update(payload).digest('base64url');
  const sigBuf = Buffer.from(sig);
  const expectedBuf = Buffer.from(expectedSig);
  if (sigBuf.length !== expectedBuf.length || !crypto.timingSafeEqual(sigBuf, expectedBuf)) {
    return null;
  }
  try {
    const decoded = JSON.parse(Buffer.from(payload, 'base64url').toString('utf8')) as {
      sub?: unknown;
      exp?: unknown;
    };
    if (typeof decoded.sub !== 'string' || typeof decoded.exp !== 'number') return null;
    if (Date.now() > decoded.exp) return null;
    return decoded.sub;
  } catch {
    return null;
  }
}

function toPublicUser(user: UserRecord) {
  return {
    id: user.id,
    email: user.email,
    displayName: user.displayName,
    createdAt: user.createdAt,
  };
}

function requireAuth(req: AuthedRequest, res: Response, next: NextFunction) {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) {
    res.status(401).json({ code: 'UNAUTHORIZED', message: 'Sign in required.' });
    return;
  }
  const token = header.slice('Bearer '.length).trim();
  const userId = verifyToken(token);
  if (!userId) {
    res.status(401).json({ code: 'UNAUTHORIZED', message: 'Session expired or invalid.' });
    return;
  }
  const user = usersById.get(userId);
  if (!user) {
    res.status(401).json({ code: 'UNAUTHORIZED', message: 'Account not found.' });
    return;
  }
  req.user = user;
  next();
}

function providerNotConfigured(
  res: Response,
  provider: string,
  missingEnv: string[],
  message: string
) {
  res.status(503).json({
    code: 'PROVIDER_NOT_CONFIGURED',
    provider,
    missingEnv,
    message,
  });
}

async function callGeminiJson(prompt: string): Promise<Record<string, unknown>> {
  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(GEMINI_MODEL)}:generateContent`;
  const response = await fetch(endpoint, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'x-goog-api-key': GEMINI_API_KEY,
    },
    body: JSON.stringify({
      contents: [{ role: 'user', parts: [{ text: prompt }] }],
      generationConfig: {
        responseMimeType: 'application/json',
        temperature: 0.4,
      },
    }),
  });

  if (!response.ok) {
    const errText = await response.text().catch(() => '');
    throw new Error(`Gemini request failed (${response.status}): ${errText.slice(0, 240)}`);
  }

  const data = (await response.json()) as {
    candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
  };
  const rawText = data.candidates?.[0]?.content?.parts?.[0]?.text;
  if (!rawText) {
    throw new Error('Gemini returned an empty response.');
  }
  return JSON.parse(rawText) as Record<string, unknown>;
}

const app = express();

app.use((_req, res, next) => {
  res.setHeader('X-Content-Type-Options', 'nosniff');
  res.setHeader('Referrer-Policy', 'no-referrer');
  next();
});

app.use(
  cors({
    origin: FRONTEND_ORIGIN.split(',').map((origin) => origin.trim()),
    methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
    allowedHeaders: ['Content-Type', 'Authorization'],
  })
);

app.use(express.json({ limit: '4mb' }));

// ---- Health & Provider Configuration Status ----
app.get('/api/health', (_req, res) => {
  res.json({
    ok: true,
    providers: {
      geminiConfigured: Boolean(GEMINI_API_KEY),
      geminiModel: GEMINI_API_KEY ? GEMINI_MODEL : null,
      ttsConfigured: Boolean(TTS_PROVIDER && TTS_API_KEY),
      ttsProvider: TTS_PROVIDER || null,
      videoConfigured: Boolean(VIDEO_PROVIDER && VIDEO_API_KEY),
      videoProvider: VIDEO_PROVIDER || null,
    },
    storage: 'in-memory-starter',
  });
});

// ---- Authentication Routes ----
const registerSchema = z.object({
  email: z.string().trim().email().max(180),
  password: z.string().min(8, 'Password must be at least 8 characters.').max(128),
  displayName: z.string().trim().min(1).max(80),
});

app.post('/api/auth/register', (req, res) => {
  const parsed = registerSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({
      code: 'VALIDATION_ERROR',
      message: parsed.error.issues[0]?.message || 'Invalid registration details.',
    });
    return;
  }

  const normalizedEmail = parsed.data.email.toLowerCase();
  if (usersByEmail.has(normalizedEmail)) {
    res.status(409).json({ code: 'EMAIL_EXISTS', message: 'An account with this email already exists.' });
    return;
  }

  const salt = crypto.randomBytes(16).toString('hex');
  const user: UserRecord = {
    id: crypto.randomUUID(),
    email: normalizedEmail,
    displayName: parsed.data.displayName,
    passwordSalt: salt,
    passwordHash: hashPassword(parsed.data.password, salt),
    createdAt: new Date().toISOString(),
  };

  usersByEmail.set(user.email, user);
  usersById.set(user.id, user);

  res.status(201).json({
    token: signToken(user.id),
    user: toPublicUser(user),
  });
});

const loginSchema = z.object({
  email: z.string().trim().email().max(180),
  password: z.string().min(1).max(128),
});

app.post('/api/auth/login', (req, res) => {
  const parsed = loginSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({ code: 'VALIDATION_ERROR', message: 'Enter a valid email and password.' });
    return;
  }

  const user = usersByEmail.get(parsed.data.email.toLowerCase());
  if (!user || !verifyPassword(parsed.data.password, user.passwordSalt, user.passwordHash)) {
    res.status(401).json({ code: 'INVALID_CREDENTIALS', message: 'Invalid email or password.' });
    return;
  }

  res.json({
    token: signToken(user.id),
    user: toPublicUser(user),
  });
});

app.get('/api/auth/me', requireAuth, (req: AuthedRequest, res) => {
  res.json({ user: toPublicUser(req.user!) });
});

app.post('/api/auth/logout', (_req, res) => {
  res.json({ ok: true });
});

// ---- AI Document Understanding (Gemini) ----
const analyzeSchema = z.object({
  title: z.string().trim().min(1).max(200),
  sourceType: z.enum(['PDF', 'DOCX', 'PPT', 'TXT', 'IMAGE', 'TEXT']),
  extractedText: z.string().trim().min(20, 'Provide at least 20 characters of source text.').max(120000),
  language: z.string().trim().min(2).max(40).default('English'),
  difficulty: z.enum(['Beginner', 'Intermediate', 'Advanced']).default('Intermediate'),
});

app.post('/api/documents/analyze', requireAuth, async (req: AuthedRequest, res) => {
  const parsed = analyzeSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({
      code: 'VALIDATION_ERROR',
      message: parsed.error.issues[0]?.message || 'Invalid document payload.',
    });
    return;
  }

  if (!GEMINI_API_KEY) {
    providerNotConfigured(
      res,
      'Gemini AI',
      ['GEMINI_API_KEY'],
      'Set GEMINI_API_KEY on the backend server (.env) to analyze documents with Gemini.'
    );
    return;
  }

  try {
    const { title, extractedText, language, difficulty } = parsed.data;
    const prompt = [
      `You are an accurate educational analyst. Analyze ONLY the supplied study material and return strict JSON.`,
      `Preserve exact mathematical notation, scientific terms, and facts. Flag anything unclear or missing.`,
      `Output language: ${language}. Difficulty: ${difficulty}. Title: ${title}.`,
      `JSON schema: { "summary": string, "topics": string[], "keyTakeaways": string[], "definitions": [{"term": string, "definition": string}], "formulas": [{"label": string, "expression": string, "explanation": string}], "uncertainFlags": string[], "flashcards": [{"front": string, "back": string, "sourceNote": string}], "quiz": [{"question": string, "options": string[4], "correctIndex": number, "explanation": string, "sourceGrounded": boolean}] }`,
      `SOURCE MATERIAL:\n${extractedText.slice(0, 60000)}`,
    ].join('\n\n');

    const analysis = await callGeminiJson(prompt);
    res.json({ analysis, model: GEMINI_MODEL });
  } catch (err) {
    res.status(502).json({
      code: 'UPSTREAM_ERROR',
      message: err instanceof Error ? err.message : 'Document analysis failed.',
    });
  }
});

// ---- Two-Host Podcast Script Generation (Gemini) ----
const podcastSchema = z.object({
  title: z.string().trim().min(1).max(200),
  extractedText: z.string().trim().min(20).max(120000),
  language: z.string().trim().min(2).max(40).default('English'),
  difficulty: z.enum(['Beginner', 'Intermediate', 'Advanced']).default('Intermediate'),
  tone: z.string().trim().min(2).max(40).default('Conversational'),
  durationMinutes: z.number().int().min(1).max(30).default(5),
  hostAName: z.string().trim().min(1).max(40).default('Nova'),
  hostBName: z.string().trim().min(1).max(40).default('Kai'),
});

app.post('/api/podcasts/generate', requireAuth, async (req: AuthedRequest, res) => {
  const parsed = podcastSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({
      code: 'VALIDATION_ERROR',
      message: parsed.error.issues[0]?.message || 'Invalid podcast generation request.',
    });
    return;
  }

  if (!GEMINI_API_KEY) {
    providerNotConfigured(
      res,
      'Gemini AI',
      ['GEMINI_API_KEY'],
      'Set GEMINI_API_KEY on the backend server (.env) to generate two-host podcast scripts.'
    );
    return;
  }

  try {
    const p = parsed.data;
    const prompt = [
      `Write a natural, accurate ${p.durationMinutes}-minute two-host educational podcast grounded strictly in the provided material.`,
      `Host A (${p.hostAName}): warm teacher, clear explanations, examples.`,
      `Host B (${p.hostBName}): curious listener, asks clarifying questions, simplifies ideas.`,
      `Language: ${p.language}. Difficulty: ${p.difficulty}. Tone: ${p.tone}.`,
      `Return strict JSON with schema:`,
      `{ "title": string, "summary": string, "scriptTurns": [{"id": string, "speaker": "A"|"B", "speakerName": string, "text": string, "timestampSec": number}], "scenes": [{"id": string, "title": string, "caption": string, "visualType": "concept"|"comparison"|"formula"|"timeline"|"takeaway", "durationSec": number}], "keyTakeaways": string[], "definitions": [{"term": string, "definition": string}], "formulas": [{"label": string, "expression": string, "explanation": string}], "flashcards": [{"front": string, "back": string, "sourceNote": string}], "quiz": [{"question": string, "options": string[4], "correctIndex": number, "explanation": string, "sourceGrounded": boolean}], "uncertainFlags": string[] }`,
      `SOURCE MATERIAL:\n${p.extractedText.slice(0, 60000)}`,
    ].join('\n\n');

    const episode = await callGeminiJson(prompt);
    res.json({ episode, model: GEMINI_MODEL });
  } catch (err) {
    res.status(502).json({
      code: 'UPSTREAM_ERROR',
      message: err instanceof Error ? err.message : 'Podcast generation failed.',
    });
  }
});

// ---- Multi-Voice TTS Synthesis Integration Point ----
const synthesizeSchema = z.object({
  episodeId: z.string().trim().min(1).max(120),
  hostAVoice: z.string().trim().min(1).max(80),
  hostBVoice: z.string().trim().min(1).max(80),
  turns: z
    .array(
      z.object({
        id: z.string(),
        speaker: z.enum(['A', 'B']),
        text: z.string().min(1).max(2000),
      })
    )
    .min(1)
    .max(200),
});

app.post('/api/podcasts/synthesize', requireAuth, async (req: AuthedRequest, res) => {
  const parsed = synthesizeSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({ code: 'VALIDATION_ERROR', message: 'Invalid synthesis payload.' });
    return;
  }

  if (!TTS_PROVIDER || !TTS_API_KEY) {
    providerNotConfigured(
      res,
      'Text-to-Speech',
      ['TTS_PROVIDER', 'TTS_API_KEY'],
      'Configure TTS_PROVIDER and TTS_API_KEY on the backend server to synthesize multi-voice podcast audio.'
    );
    return;
  }

  // Provider adapter hook goes here once the chosen TTS provider credentials are configured.
  res.status(501).json({
    code: 'ADAPTER_PENDING',
    provider: TTS_PROVIDER,
    message: `TTS_PROVIDER (${TTS_PROVIDER}) is detected; attach your provider SDK adapter in server/src/index.ts to return audio/mpeg bytes.`,
  });
});

// ---- Animated Video Render Integration Point ----
const videoRenderSchema = z.object({
  episodeId: z.string().trim().min(1).max(120),
  title: z.string().trim().min(1).max(200),
  scenes: z
    .array(
      z.object({
        id: z.string(),
        title: z.string().min(1).max(120),
        caption: z.string().max(400),
        visualType: z.enum(['concept', 'comparison', 'formula', 'timeline', 'takeaway']),
        durationSec: z.number().min(2).max(180),
      })
    )
    .min(1)
    .max(40),
});

app.post('/api/videos/generate', requireAuth, async (req: AuthedRequest, res) => {
  const parsed = videoRenderSchema.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({ code: 'VALIDATION_ERROR', message: 'Invalid video scene payload.' });
    return;
  }

  if (!VIDEO_PROVIDER || !VIDEO_API_KEY) {
    providerNotConfigured(
      res,
      'Video Rendering',
      ['VIDEO_PROVIDER', 'VIDEO_API_KEY'],
      'Server-side MP4 video rendering requires VIDEO_PROVIDER and VIDEO_API_KEY. Scene-based preview playback and SRT/JSON export work directly in the browser.'
    );
    return;
  }

  res.status(501).json({
    code: 'ADAPTER_PENDING',
    provider: VIDEO_PROVIDER,
    message: `VIDEO_PROVIDER (${VIDEO_PROVIDER}) is detected; attach your render worker adapter in server/src/index.ts to return an MP4 job URL.`,
  });
});

// ---- Saved Episodes CRUD (Owner-Scoped) ----
app.get('/api/episodes', requireAuth, (req: AuthedRequest, res) => {
  const ownerId = req.user!.id;
  const items = Array.from(episodesById.values())
    .filter((entry) => entry.ownerId === ownerId)
    .sort((a, b) => b.updatedAt.localeCompare(a.updatedAt))
    .map((entry) => entry.payload);
  res.json({ episodes: items });
});

app.put('/api/episodes/:id', requireAuth, (req: AuthedRequest, res) => {
  const id = String(req.params.id || '').trim();
  if (!id || id.length > 120) {
    res.status(400).json({ code: 'VALIDATION_ERROR', message: 'Invalid episode ID.' });
    return;
  }
  const existing = episodesById.get(id);
  if (existing && existing.ownerId !== req.user!.id) {
    res.status(403).json({ code: 'FORBIDDEN', message: 'Not authorized to modify this episode.' });
    return;
  }
  const payload = req.body as Record<string, unknown>;
  if (!payload || typeof payload !== 'object' || Array.isArray(payload)) {
    res.status(400).json({ code: 'VALIDATION_ERROR', message: 'Invalid episode payload.' });
    return;
  }
  episodesById.set(id, {
    id,
    ownerId: req.user!.id,
    payload: { ...payload, id },
    updatedAt: new Date().toISOString(),
  });
  res.json({ ok: true, id });
});

app.delete('/api/episodes/:id', requireAuth, (req: AuthedRequest, res) => {
  const id = String(req.params.id || '').trim();
  const existing = episodesById.get(id);
  if (!existing) {
    res.status(404).json({ code: 'NOT_FOUND', message: 'Episode not found.' });
    return;
  }
  if (existing.ownerId !== req.user!.id) {
    res.status(403).json({ code: 'FORBIDDEN', message: 'Not authorized to delete this episode.' });
    return;
  }
  episodesById.delete(id);
  res.json({ ok: true });
});

app.listen(PORT, () => {
  console.log(`Project Echo API server listening on http://localhost:${PORT}`);
});
