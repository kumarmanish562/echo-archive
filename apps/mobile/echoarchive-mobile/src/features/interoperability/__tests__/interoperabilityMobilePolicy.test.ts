import test from 'node:test';
import assert from 'node:assert/strict';
import {
  formatMobileConnectionSummary,
  isIiifManifestSafeForDisplay,
  isMobileConnectionSensitiveConfigStripped
} from '../utils/interoperabilityMobilePolicy.ts';

test('mobile interoperability policy masks credentials and checks IIIF manifest canvases', () => {
  assert.equal(isMobileConnectionSensitiveConfigStripped({ id: 'c1', protocol: 'OAI_PMH' }), true);
  assert.equal(isMobileConnectionSensitiveConfigStripped({ id: 'c1', credentialSecret: 'raw' }), false);
  assert.equal(
    isIiifManifestSafeForDisplay({ label: 'Scroll', canvases: [{ id: '1', label: 'Folio 1r' }] }),
    true
  );
  assert.equal(formatMobileConnectionSummary({ protocol: 'IIIF', healthStatus: 'HEALTHY' }), 'IIIF · HEALTHY');
});
