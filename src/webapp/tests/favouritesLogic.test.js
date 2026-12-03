// Tests for the saved-posting list mapping used by favourites.html.
// Run from the repository root with: node --test src/webapp/tests/
const test = require('node:test');
const assert = require('node:assert/strict');
const path = require('node:path');
const F = require(path.join(__dirname, '..', 'js', 'favouritesLogic.js'));

test('entries match saved posting IDs to job details and preserve saved order', () => {
  const first = { postId: 42, title: 'Developer' };
  const second = { id: 8, title: 'Designer' };
  assert.deepEqual(F.entries([8, 42], [first, second]), [
    { kind: 'job', id: '8', job: second },
    { kind: 'job', id: '42', job: first }
  ]);
});

test('entries retain unavailable saved IDs so the user can remove stale favourites', () => {
  assert.deepEqual(F.entries([42, 99], [{ postId: 42, title: 'Developer' }]), [
    { kind: 'job', id: '42', job: { postId: 42, title: 'Developer' } },
    { kind: 'unavailable', id: '99' }
  ]);
});

test('entries ignore invalid IDs and duplicate saved IDs', () => {
  assert.deepEqual(F.entries([null, '', '  ', 4, '4'], [{ id: 4 }]), [
    { kind: 'job', id: '4', job: { id: 4 } }
  ]);
});

test('bad API shapes produce an empty list rather than throwing', () => {
  assert.deepEqual(F.entries(null, null), []);
  assert.deepEqual(F.entries([1], null), [{ kind: 'unavailable', id: '1' }]);
});
