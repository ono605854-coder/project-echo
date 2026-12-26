import { useState } from 'react';
import { BookOpen, CheckCircle2, RotateCw } from 'lucide-react';
import type { LearningEpisode } from '../types';

interface LearningCenterPageProps {
  episodes: LearningEpisode[];
  activeEpisode: LearningEpisode | null;
  onSelectEpisode: (id: string) => void;
  onGoToUpload: () => void;
}

export function LearningCenterPage({
  episodes,
  activeEpisode,
  onSelectEpisode,
  onGoToUpload,
}: LearningCenterPageProps) {
  const [tab, setTab] = useState<'summary' | 'flashcards' | 'quiz'>('summary');
  const [cardIdx, setCardIdx] = useState(0);
  const [flipped, setFlipped] = useState(false);
  const [answers, setAnswers] = useState<Record<number, number>>({});

  if (!activeEpisode) {
    return (
      <div className="page-container" style={{ alignItems: 'center', textAlign: 'center', paddingTop: 96 }}>
        <div className="upload-icon-box" style={{ width: 56, height: 56 }}>
          <BookOpen size={24} strokeWidth={1.65} />
        </div>
        <h1 className="page-title" style={{ fontSize: 26 }}>Learning Center</h1>
        <p className="text-sm text-secondary" style={{ maxWidth: 420 }}>
          Generated summaries, definitions, preserved formulas, flashcards, and quizzes appear here.
        </p>
        <button type="button" className="btn btn-primary" onClick={onGoToUpload}>
          Upload Study Material
        </button>
      </div>
    );
  }

  const flashcards = activeEpisode.flashcards;
  const currentCard = flashcards[cardIdx % Math.max(1, flashcards.length)];
  const quiz = activeEpisode.quiz;
  const score = quiz.reduce((sum, q, i) => (answers[i] === q.correctIndex ? sum + 1 : sum), 0);

  return (
    <div className="page-container">
      <header className="stack-sm">
        <span className="eyebrow">Learning Center</span>
        <h1 className="page-title">{activeEpisode.title}</h1>
      </header>

      {episodes.length > 1 && (
        <div className="chip-row">
          {episodes.map((ep) => (
            <button
              key={ep.id}
              type="button"
              className={`chip ${ep.id === activeEpisode.id ? 'active' : ''}`}
              onClick={() => {
                onSelectEpisode(ep.id);
                setAnswers({});
                setCardIdx(0);
                setFlipped(false);
              }}
            >
              {ep.title}
            </button>
          ))}
        </div>
      )}

      <div className="chip-row">
        <button type="button" className={`chip ${tab === 'summary' ? 'active' : ''}`} onClick={() => setTab('summary')}>
          Summary
        </button>
        <button type="button" className={`chip ${tab === 'flashcards' ? 'active' : ''}`} onClick={() => setTab('flashcards')}>
          Flashcards ({flashcards.length})
        </button>
        <button type="button" className={`chip ${tab === 'quiz' ? 'active' : ''}`} onClick={() => setTab('quiz')}>
          Quiz ({quiz.length})
        </button>
      </div>

      {tab === 'summary' && (
        <div className="stack-md">
          <div className="card stack-sm">
            <h2 className="section-title">Chapter summary</h2>
            <p className="text-sm">{activeEpisode.summary || 'No summary generated yet.'}</p>
          </div>

          {activeEpisode.keyTakeaways.length > 0 && (
            <div className="card stack-sm">
              <h2 className="section-title">Key takeaways</h2>
              {activeEpisode.keyTakeaways.map((item, i) => (
                <p key={i} className="text-sm">
                  <span className="mono text-secondary" style={{ marginRight: 8 }}>{i + 1}.</span>
                  {item}
                </p>
              ))}
            </div>
          )}

          {activeEpisode.definitions.length > 0 && (
            <div className="card stack-sm">
              <h2 className="section-title">Definitions</h2>
              {activeEpisode.definitions.map((def, i) => (
                <div key={i} className="stack-sm" style={{ gap: 2, padding: '8px 0', borderTop: i ? '1px solid var(--border)' : 'none' }}>
                  <strong className="text-sm">{def.term}</strong>
                  <span className="text-sm text-secondary">{def.definition}</span>
                </div>
              ))}
            </div>
          )}

          {activeEpisode.formulas.length > 0 && (
            <div className="card stack-sm">
              <h2 className="section-title">Formulas</h2>
              {activeEpisode.formulas.map((f, i) => (
                <div key={i} className="card-alt stack-sm" style={{ gap: 4 }}>
                  <span className="eyebrow">{f.label}</span>
                  <code className="mono" style={{ fontSize: 16 }}>{f.expression}</code>
                  <span className="text-xs text-secondary">{f.explanation}</span>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {tab === 'flashcards' && (
        <div className="stack-md">
          {flashcards.length === 0 ? (
            <div className="card text-sm text-secondary">No flashcards available for this episode.</div>
          ) : (
            <>
              <div
                role="button"
                tabIndex={0}
                className="card card-clickable stack-md"
                style={{
                  minHeight: 240,
                  justifyContent: 'center',
                  alignItems: 'center',
                  textAlign: 'center',
                  background: flipped ? 'var(--card-alt)' : 'var(--card)',
                }}
                onClick={() => setFlipped((f) => !f)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') setFlipped((f) => !f);
                }}
              >
                <span className="eyebrow">
                  {flipped ? 'Answer' : `Card ${cardIdx + 1} / ${flashcards.length} • Tap to flip`}
                </span>
                <p style={{ fontSize: 19, fontWeight: 500, maxWidth: 520 }}>
                  {flipped ? currentCard.back : currentCard.front}
                </p>
                <RotateCw size={16} className="text-muted" />
              </div>

              <div className="flex-row" style={{ justifyContent: 'center' }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => {
                    setCardIdx((i) => (i - 1 + flashcards.length) % flashcards.length);
                    setFlipped(false);
                  }}
                >
                  Previous
                </button>
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={() => {
                    setCardIdx((i) => (i + 1) % flashcards.length);
                    setFlipped(false);
                  }}
                >
                  Next Card
                </button>
              </div>
            </>
          )}
        </div>
      )}

      {tab === 'quiz' && (
        <div className="stack-md">
          {quiz.length === 0 ? (
            <div className="card text-sm text-secondary">No quiz questions available for this episode.</div>
          ) : (
            <>
              <div className="card flex-between">
                <strong className="card-title">Score: {score} / {quiz.length}</strong>
                <span className="badge">{Object.keys(answers).length} / {quiz.length} answered</span>
              </div>

              {quiz.map((q, qIdx) => {
                const picked = answers[qIdx];
                return (
                  <div key={qIdx} className="card stack-md">
                    <div className="flex-between">
                      <span className="eyebrow">Question {qIdx + 1}</span>
                      <span className={`badge ${q.sourceGrounded ? 'badge-success' : 'badge-warning'}`}>
                        {q.sourceGrounded ? 'Source-based' : 'Supplemental'}
                      </span>
                    </div>
                    <h3 className="card-title">{q.question}</h3>
                    <div className="stack-sm">
                      {q.options.map((opt, oIdx) => {
                        const isChosen = picked === oIdx;
                        const isCorrect = oIdx === q.correctIndex;
                        let borderColor = 'var(--border)';
                        let bg = 'var(--bg-secondary)';
                        if (picked !== undefined && isCorrect) {
                          borderColor = 'var(--status-success)';
                          bg = 'var(--status-success-bg)';
                        } else if (picked !== undefined && isChosen && !isCorrect) {
                          borderColor = 'var(--status-error)';
                          bg = 'var(--status-error-bg)';
                        }
                        return (
                          <button
                            key={oIdx}
                            type="button"
                            disabled={picked !== undefined}
                            onClick={() => setAnswers((prev) => ({ ...prev, [qIdx]: oIdx }))}
                            style={{
                              width: '100%',
                              textAlign: 'left',
                              padding: '12px 14px',
                              borderRadius: 10,
                              border: `1px solid ${borderColor}`,
                              background: bg,
                              cursor: picked === undefined ? 'pointer' : 'default',
                              display: 'flex',
                              alignItems: 'center',
                              justifyContent: 'space-between',
                              fontSize: 14,
                            }}
                          >
                            <span>{opt}</span>
                            {picked !== undefined && isCorrect && (
                              <CheckCircle2 size={16} color="var(--status-success)" />
                            )}
                          </button>
                        );
                      })}
                    </div>
                    {picked !== undefined && q.explanation && (
                      <p className="text-xs text-secondary">{q.explanation}</p>
                    )}
                  </div>
                );
              })}
            </>
          )}
        </div>
      )}
    </div>
  );
}
