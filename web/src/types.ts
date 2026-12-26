export type ThemeMode = 'light' | 'dark' | 'system';

export type NavRoute =
  | 'landing'
  | 'auth'
  | 'dashboard'
  | 'upload'
  | 'podcast'
  | 'video'
  | 'learn'
  | 'library'
  | 'settings';

export type SourceFileType = 'PDF' | 'DOCX' | 'PPT' | 'TXT' | 'IMAGE' | 'TEXT';

export interface UserAccount {
  id: string;
  email: string;
  displayName: string;
  createdAt: string;
}

export interface ProviderHealth {
  ok: boolean;
  providers: {
    geminiConfigured: boolean;
    geminiModel: string | null;
    ttsConfigured: boolean;
    ttsProvider: string | null;
    videoConfigured: boolean;
    videoProvider: string | null;
  };
  storage: string;
}

export interface PodcastTurn {
  id: string;
  speaker: 'A' | 'B';
  speakerName: string;
  text: string;
  timestampSec: number;
}

export type SceneVisualType = 'concept' | 'comparison' | 'formula' | 'timeline' | 'takeaway';

export interface VideoScene {
  id: string;
  title: string;
  caption: string;
  visualType: SceneVisualType;
  durationSec: number;
}

export interface StudyDefinition {
  term: string;
  definition: string;
}

export interface StudyFormula {
  label: string;
  expression: string;
  explanation: string;
}

export interface Flashcard {
  front: string;
  back: string;
  sourceNote: string;
}

export interface QuizQuestion {
  question: string;
  options: string[];
  correctIndex: number;
  explanation: string;
  sourceGrounded: boolean;
}

export interface LearningEpisode {
  id: string;
  title: string;
  sourceType: SourceFileType;
  fileName?: string;
  summary: string;
  language: string;
  difficulty: 'Beginner' | 'Intermediate' | 'Advanced';
  tone: string;
  durationMinutes: number;
  favorite: boolean;
  folderName?: string;
  createdAt: string;
  audioUrl?: string;
  scriptTurns: PodcastTurn[];
  scenes: VideoScene[];
  keyTakeaways: string[];
  definitions: StudyDefinition[];
  formulas: StudyFormula[];
  flashcards: Flashcard[];
  quiz: QuizQuestion[];
  uncertainFlags: string[];
}

export interface ParsedDocument {
  id: string;
  name: string;
  type: SourceFileType;
  mimeType: string;
  sizeBytes: number;
  pageCount: number;
  extractedText: string;
  extractionStatus: 'extracted' | 'requires_server_ocr' | 'requires_server_parser' | 'error';
  extractionMessage: string;
  pdfData?: ArrayBuffer;
  imagePreviewUrl?: string;
}

export interface UserPreferences {
  themeMode: ThemeMode;
  defaultLanguage: string;
  defaultDifficulty: 'Beginner' | 'Intermediate' | 'Advanced';
  defaultTone: string;
  defaultDurationMinutes: number;
  hostAName: string;
  hostBName: string;
  hostAVoice: string;
  hostBVoice: string;
}

export interface DocumentAnalysisResponse {
  summary: string;
  topics: string[];
  keyTakeaways: string[];
  definitions: StudyDefinition[];
  formulas: StudyFormula[];
  uncertainFlags: string[];
  flashcards: Flashcard[];
  quiz: QuizQuestion[];
}
