import test from 'node:test';
import assert from 'node:assert/strict';
import {
  formatConnectionHealthBadge,
  formatIiifDimensions,
  formatImportStatusLabel,
  validateExternalEndpointUrl
} from '../utils/interoperabilityUtils.ts';

test('validateExternalEndpointUrl enforces HTTPS unless local mock is explicitly permitted', () => {
  assert.equal(validateExternalEndpointUrl('https://repo.univ.edu/oai', false), null);
  assert.match(validateExternalEndpointUrl('http://repo.univ.edu/oai', false) || '', /HTTPS is required/);
  assert.equal(validateExternalEndpointUrl('http://127.0.0.1:9001/oai', true), null);
});

test('interoperability formatters preserve health, duplicate warnings, and canvas size', () => {
  assert.equal(formatConnectionHealthBadge('HEALTHY'), 'Connected · Healthy');
  assert.equal(formatImportStatusLabel('PENDING_REVIEW', true), 'Pending Review (Duplicate Flagged)');
  assert.equal(formatIiifDimensions({ width: 1200, height: 800 }), '1200 × 800px');
});
