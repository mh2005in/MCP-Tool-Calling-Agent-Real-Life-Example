import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isFullWidthPage } from './layout.util.ts';

test('external portals never show the staff sidebar', () => {
  assert.equal(isFullWidthPage('/party/some-token'), true);
  assert.equal(isFullWidthPage('/client/checklist/some-id'), true);
});

test('landing and access pages have no sidebar', () => {
  assert.equal(isFullWidthPage('/'), true);
  assert.equal(isFullWidthPage('/unauthorized'), true);
});

test('staff pages keep the sidebar', () => {
  assert.equal(isFullWidthPage('/admin'), false);
  assert.equal(isFullWidthPage('/consultant/some-id/clients/new'), false);
});
