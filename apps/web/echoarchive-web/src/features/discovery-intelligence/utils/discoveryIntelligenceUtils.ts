import type { GraphEdge, Recommendation } from '../types/discoveryIntelligence';

const FORBIDDEN_INTEREST_PREFIXES = ['religion:', 'caste:', 'ethnicity:', 'race:', 'political:', 'sect:'];

export function formatScorePercent(score: number): string {
  if (!Number.isFinite(score) || score <= 0) return '0%';
  return `${Math.round(Math.min(1, score) * 100)}%`;
}

export function formatLanguageBadge(rec: Pick<Recommendation, 'originalLanguage' | 'dialect' | 'originalScript'>): string {
  const lang = rec.originalLanguage || 'unknown';
  if (rec.dialect && rec.dialect.trim().length > 0) {
    return `${lang} · ${rec.dialect}`;
  }
  return rec.originalScript ? `${lang} (${rec.originalScript})` : lang;
}

export function filterGraphEdgesByType(edges: GraphEdge[], relationshipType?: string): GraphEdge[] {
  if (!relationshipType || relationshipType === 'ALL') return edges;
  return edges.filter((e) => e.relationshipType === relationshipType);
}

export function hasDisallowedSensitiveInterest(interests: string[]): boolean {
  return interests.some((item) => {
    const lower = item.trim().toLowerCase();
    return FORBIDDEN_INTEREST_PREFIXES.some((prefix) => lower.startsWith(prefix));
  });
}

export function formatUncertaintyNotice(rec: Pick<Recommendation, 'uncertaintyNote' | 'evidence'>): string {
  if (rec.uncertaintyNote && rec.uncertaintyNote.trim().length > 0) {
    return rec.uncertaintyNote;
  }
  return rec.evidence.length > 0
    ? 'Supported by linked archival evidence.'
    : 'Suggested from catalog metadata; verify primary archival record directly.';
}
