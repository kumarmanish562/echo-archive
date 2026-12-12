import test from 'node:test';
import assert from 'node:assert/strict';
import {
  formatDataClassificationLabel,
  formatDeletionLifecycleLabel,
  sanitizeSafeHref
} from '../utils/privacySecurityUtils.ts';

test('sanitizeSafeHref blocks javascript and data XSS payloads', () => {
  assert.equal(sanitizeSafeHref('https://museum.example/item/1'), 'https://museum.example/item/1');
  assert.equal(sanitizeSafeHref('javascript:alert(1)'), null);
  assert.equal(sanitizeSafeHref('data:text/html,<script>'), null);
});

test('formatters convey sensitive classification and preservation-safe anonymization cleanly', () => {
  assert.match(formatDataClassificationLabel('SENSITIVE'), /Strict Consent Required/);
  assert.match(formatDeletionLifecycleLabel('ANONYMIZED', 8), /8 institutional records preserved/);
});
