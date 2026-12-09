import test from 'node:test';
import assert from 'node:assert/strict';
import {
  filterGraphEdgesByType,
  formatLanguageBadge,
  formatScorePercent,
  formatUncertaintyNotice,
  hasDisallowedSensitiveInterest
} from '../utils/discoveryIntelligenceUtils.ts';

test('formatScorePercent and formatLanguageBadge preserve dialect separation', () => {
  assert.equal(formatScorePercent(0.842), '84%');
  assert.equal(
    formatLanguageBadge({ originalLanguage: 'hne', dialect: 'Chhattisgarhi', originalScript: 'Devanagari' }),
    'hne · Chhattisgarhi'
  );
  assert.equal(
    formatLanguageBadge({ originalLanguage: 'hi', originalScript: 'Devanagari' }),
    'hi (Devanagari)'
  );
});

test('hasDisallowedSensitiveInterest rejects sensitive demographic attribute tags', () => {
  assert.equal(hasDisallowedSensitiveInterest(['FOLK_MUSIC', 'Bastar']), false);
  assert.equal(hasDisallowedSensitiveInterest(['religion:example']), true);
});

test('filterGraphEdgesByType and formatUncertaintyNotice validate evidence messaging', () => {
  const edges = [
    { relationshipId: '1', sourceNodeId: 'a', targetNodeId: 'b', relationshipType: 'USES_INSTRUMENT', status: 'APPROVED' as const, evidence: [] },
    { relationshipId: '2', sourceNodeId: 'a', targetNodeId: 'c', relationshipType: 'ASSOCIATED_WITH', status: 'ACTIVE' as const, evidence: [] }
  ];
  assert.equal(filterGraphEdgesByType(edges, 'USES_INSTRUMENT').length, 1);
  assert.equal(filterGraphEdgesByType(edges, 'ALL').length, 2);
  assert.match(formatUncertaintyNotice({ evidence: [] }), /catalog metadata/);
});
