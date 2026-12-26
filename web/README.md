# Project Echo — Web Application (React + TypeScript + Vite)

A minimalist grey-and-white PWA-ready web application with a separate Node.js/Express backend. API keys stay strictly on the server and are never bundled into frontend code.

## Structure

- `src/` — React + TypeScript + Vite frontend (landing, auth, dashboard, PDF upload & preview, podcast studio, video studio, learning center, library, settings).
- `server/` — Separate Express + TypeScript backend API (`/api/auth/*`, `/api/health`, `/api/documents/analyze`, `/api/podcasts/generate`, `/api/podcasts/synthesize`, `/api/videos/generate`, `/api/episodes/*`).
- `public/` — PWA manifest, monochrome icon, and app-shell service worker.

## Running Locally

### 1. Start the Backend Server

```bash
cd server
npm install
cp .env.example .env
# Add GEMINI_API_KEY (and optional TTS/VIDEO provider keys) inside server/.env
npm run dev
```

### 2. Start the Frontend

```bash
npm install
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api/*` requests to `http://localhost:8787`.

## Production Build

```bash
npm run build
```

Backend production build:

```bash
cd server && npm run build
```

## Notes on API Keys

- Never expose `GEMINI_API_KEY`, `TTS_API_KEY`, or `VIDEO_API_KEY` in `VITE_*` variables.
- When a provider key is missing on the server, the backend explicitly responds with `503 PROVIDER_NOT_CONFIGURED` so the UI never fakes generated output.
- Real client-side PDF upload, page-by-page canvas preview, text extraction, scene-based canvas animation playback, subtitle syncing, and SRT/transcript/JSON exports work locally in the browser.
