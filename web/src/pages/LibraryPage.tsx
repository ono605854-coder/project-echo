import { useMemo, useState } from 'react';
import {
  Download,
  Film,
  Heart,
  LayoutGrid,
  List,
  Mic,
  Search,
  Trash2,
} from 'lucide-react';
import { downloadEpisodeJson } from '../services/downloads';
import type { LearningEpisode, NavRoute } from '../types';

interface LibraryPageProps {
  episodes: LearningEpisode[];
  onSelectEpisode: (episodeId: string, destination: NavRoute) => void;
  onToggleFavorite: (episodeId: string) => void;
  onDeleteEpisode: (episodeId: string) => void;
  onGoToUpload: () => void;
}

export function LibraryPage({
  episodes,
  onSelectEpisode,
  onToggleFavorite,
  onDeleteEpisode,
  onGoToUpload,
}: LibraryPageProps) {
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState<'ALL' | 'FAVORITES' | 'PODCAST' | 'VIDEO'>('ALL');
  const [viewMode, setViewMode] = useState<'list' | 'grid'>('list');

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return episodes.filter((ep) => {
      const matchesQuery =
        !q ||
        ep.title.toLowerCase().includes(q) ||
        ep.summary.toLowerCase().includes(q) ||
        ep.language.toLowerCase().includes(q);
      const matchesFilter =
        filter === 'ALL' ||
        (filter === 'FAVORITES' && ep.favorite) ||
        (filter === 'PODCAST' && ep.scriptTurns.length > 0) ||
        (filter === 'VIDEO' && ep.scenes.length > 0);
      return matchesQuery && matchesFilter;
    });
  }, [episodes, query, filter]);

  return (
    <div className="page-container">
      <header className="flex-between flex-wrap">
        <div className="stack-sm" style={{ gap: 2 }}>
          <span className="eyebrow">Library</span>
          <h1 className="page-title">Saved lessons ({episodes.length})</h1>
        </div>

        <div
          className="flex-row"
          style={{
            gap: 2,
            background: 'var(--card)',
            border: '1px solid var(--border)',
            borderRadius: 10,
            padding: 2,
          }}
        >
          <button
            type="button"
            className={`btn-icon ${viewMode === 'list' ? 'active' : ''}`}
            style={{ minWidth: 38, minHeight: 38 }}
            onClick={() => setViewMode('list')}
            aria-label="List view"
          >
            <List size={17} />
          </button>
          <button
            type="button"
            className={`btn-icon ${viewMode === 'grid' ? 'active' : ''}`}
            style={{ minWidth: 38, minHeight: 38 }}
            onClick={() => setViewMode('grid')}
            aria-label="Grid view"
          >
            <LayoutGrid size={17} />
          </button>
        </div>
      </header>

      <div style={{ position: 'relative' }}>
        <Search
          size={17}
          className="text-secondary"
          style={{ position: 'absolute', left: 13, top: '50%', transform: 'translateY(-50%)' }}
        />
        <input
          className="input"
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search episodes, topics, or languages..."
          style={{ paddingLeft: 40 }}
        />
      </div>

      <div className="chip-row">
        {(['ALL', 'FAVORITES', 'PODCAST', 'VIDEO'] as const).map((key) => (
          <button
            key={key}
            type="button"
            className={`chip ${filter === key ? 'active' : ''}`}
            onClick={() => setFilter(key)}
          >
            {key === 'ALL' ? 'All' : key === 'FAVORITES' ? 'Favorites' : key === 'PODCAST' ? 'Podcasts' : 'Videos'}
          </button>
        ))}
      </div>

      {filtered.length === 0 ? (
        <div className="card stack-md" style={{ alignItems: 'center', textAlign: 'center', padding: 40 }}>
          <p className="card-title">
            {episodes.length === 0 ? 'No saved episodes yet' : 'No matching episodes'}
          </p>
          <p className="text-sm text-secondary">
            {episodes.length === 0
              ? 'Upload study material to build your personal learning library.'
              : 'Try adjusting your search query or filters.'}
          </p>
          {episodes.length === 0 && (
            <button type="button" className="btn btn-primary" onClick={onGoToUpload}>
              Upload Material
            </button>
          )}
        </div>
      ) : (
        <div className={viewMode === 'grid' ? 'grid-2' : 'stack-sm'}>
          {filtered.map((ep) => (
            <div key={ep.id} className="card stack-md">
              <div className="flex-between" style={{ alignItems: 'flex-start' }}>
                <div className="stack-sm" style={{ gap: 4, flex: 1, minWidth: 0 }}>
                  <span className="badge">{ep.sourceType}</span>
                  <h2 className="card-title">{ep.title}</h2>
                  <span className="text-xs text-secondary">
                    {ep.durationMinutes} min • {ep.language} • {ep.difficulty}
                  </span>
                </div>
                <button
                  type="button"
                  className="btn-icon"
                  onClick={() => onToggleFavorite(ep.id)}
                  aria-label={ep.favorite ? 'Remove favorite' : 'Add favorite'}
                >
                  <Heart size={17} fill={ep.favorite ? 'currentColor' : 'none'} />
                </button>
              </div>

              <hr className="divider" />

              <div className="flex-between flex-wrap">
                <div className="flex-row" style={{ gap: 6 }}>
                  <button
                    type="button"
                    className="btn btn-ghost text-sm"
                    onClick={() => onSelectEpisode(ep.id, 'podcast')}
                  >
                    <Mic size={15} />
                    Podcast
                  </button>
                  <button
                    type="button"
                    className="btn btn-ghost text-sm"
                    onClick={() => onSelectEpisode(ep.id, 'video')}
                  >
                    <Film size={15} />
                    Video
                  </button>
                </div>
                <div className="flex-row" style={{ gap: 2 }}>
                  <button
                    type="button"
                    className="btn-icon"
                    onClick={() => downloadEpisodeJson(ep)}
                    aria-label="Download episode JSON"
                  >
                    <Download size={16} />
                  </button>
                  <button
                    type="button"
                    className="btn-icon"
                    onClick={() => onDeleteEpisode(ep.id)}
                    aria-label="Delete episode"
                  >
                    <Trash2 size={16} />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
