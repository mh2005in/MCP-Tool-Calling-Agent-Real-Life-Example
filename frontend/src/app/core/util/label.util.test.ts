import assert from 'node:assert/strict';
import { test } from 'node:test';
import { formatDaysUntilExpiry, formatEnum, formatServiceType } from './label.util.ts';

test('formatEnum replaces every underscore, not only the first', () => {
  assert.equal(formatEnum('CONSULTANT_ACTION_NEEDED'), 'Consultant action needed');
  assert.equal(formatEnum('JOB_BANK_POSTING'), 'Job bank posting');
});

test('formatEnum keeps acronyms and brand names readable', () => {
  assert.equal(formatEnum('SMS'), 'SMS');
  assert.equal(formatEnum('WHATSAPP'), 'WhatsApp');
  assert.equal(formatEnum('PR_CARD'), 'PR card');
  assert.equal(formatEnum('POLICE_CERT'), 'Police certificate');
});

test('formatEnum tolerates a missing value', () => {
  assert.equal(formatEnum(undefined), '');
  assert.equal(formatEnum(null), '');
});

test('formatServiceType never shows a raw code', () => {
  assert.equal(formatServiceType('SUPER_VISA'), 'Super Visa');
  assert.equal(formatServiceType('PR_CARD_PRTD'), 'PR Card / PRTD');
  assert.equal(formatServiceType('BRAND_NEW_TYPE'), 'Brand new type');
});

test('formatDaysUntilExpiry handles past, present and singular counts', () => {
  assert.equal(formatDaysUntilExpiry(-3), 'Expired 3 days ago');
  assert.equal(formatDaysUntilExpiry(0), 'Expires today');
  assert.equal(formatDaysUntilExpiry(1), '1 day left');
  assert.equal(formatDaysUntilExpiry(30), '30 days left');
});
