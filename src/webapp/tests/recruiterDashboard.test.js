// Tests for js/recruiterDashboard.js (recruiter home page). Run from the repo root with:
//   node --test src/webapp/tests/
const test = require('node:test');
const assert = require('node:assert/strict');
const path = require('node:path');

const D = require(path.join(__dirname, '..', 'js', 'recruiterDashboard.js'));

const TODAY = new Date(2026, 10, 26, 15, 0);   // Nov 26 2026, 3 pm local time
const posting = (id, status, applicationDeadline) => ({ id, title: 'Job ' + id, status, applicationDeadline });

test('active postings put open ones before closed ones and keep the server order', () => {
  const { active, archived } = D.splitPostings([
    posting(5, 'Closed'), posting(4, 'Open'), posting(3, 'Archived'), posting(2, null), posting(1, 'Closed')
  ]);
  assert.deepEqual(active.map(p => p.id), [4, 2, 5, 1]);
  assert.deepEqual(archived.map(p => p.id), [3]);
});

test('splitPostings ignores bad input', () => {
  assert.deepEqual(D.splitPostings(null), { active: [], archived: [] });
  assert.deepEqual(D.splitPostings([null, 'x', posting(1, 'Open')]).active.map(p => p.id), [1]);
});

test('daysUntil counts whole local days and ignores the time of day', () => {
  assert.equal(D.daysUntil('2026-11-26', TODAY), 0);
  assert.equal(D.daysUntil('2026-11-27', TODAY), 1);
  assert.equal(D.daysUntil('2026-12-03', TODAY), 7);
  assert.equal(D.daysUntil('2026-11-25', TODAY), -1);
  assert.equal(D.daysUntil(null, TODAY), null);
  assert.equal(D.daysUntil('not a date', TODAY), null);
});

test('deadline labels for open postings', () => {
  const label = d => D.deadlineLabel(posting(1, 'Open', d), TODAY, x => 'on ' + x);
  assert.deepEqual(label('2026-11-26'), { text: 'Closes today', soon: true });
  assert.deepEqual(label('2026-11-27'), { text: 'Closes tomorrow', soon: true });
  assert.deepEqual(label('2026-12-03'), { text: 'Closes in 7 days', soon: true });
  assert.deepEqual(label('2026-12-04'), { text: 'Apply by on 2026-12-04', soon: false });
  assert.deepEqual(label('2026-11-20'), { text: 'Deadline passed', soon: false });
  assert.deepEqual(label(null), { text: 'No deadline', soon: false });
});

test('closed and archived postings are never "closing soon"', () => {
  for (const status of ['Closed', 'Archived']) {
    const l = D.deadlineLabel(posting(1, status, '2026-11-27'), TODAY, x => x);
    assert.equal(l.soon, false);
    assert.equal(l.text, 'Deadline 2026-11-27');
  }
});

test('pipeline bars follow the stage order and give each stage its share', () => {
  const { total, bars } = D.pipelineBars({ Rejected: 1, Applied: 2, Interview: 1, 'Under Review': 0, Offered: 0 });
  assert.equal(total, 4);
  assert.deepEqual(bars.map(b => b.label), D.STAGES);
  assert.deepEqual(bars.map(b => b.count), [2, 0, 1, 0, 1]);
  assert.deepEqual(bars.map(b => b.pct), [50, 0, 25, 0, 25]);
});

test('pipeline with no applicants, missing stages or bad values is all zero', () => {
  assert.deepEqual(D.pipelineBars(null).bars.map(b => b.count), [0, 0, 0, 0, 0]);
  const { total, bars } = D.pipelineBars({ Applied: 'x', Interview: -3, Hired: 9 });
  assert.equal(total, 0);
  assert.ok(bars.every(b => b.pct === 0));
});

test('activity text for new applications and status changes', () => {
  assert.equal(D.activityText({ applicantName: 'Ana Lee', postingTitle: 'Dev', kind: 'APPLIED', status: 'Applied' }),
    'Ana Lee applied to Dev');
  assert.equal(D.activityText({ applicantName: 'Ben', postingTitle: 'QA', kind: 'STATUS_CHANGED', status: 'Interview' }),
    'Ben moved to Interview for QA');
  assert.equal(D.activityText({ applicantName: 'Cy', postingTitle: 'QA', kind: 'STATUS_CHANGED', status: 'Rejected' }),
    'Cy was rejected for QA');
  assert.equal(D.activityText({}), 'A candidate applied to a job');
});

test('timeAgo gives short relative times', () => {
  const ago = ms => new Date(TODAY.getTime() - ms).toISOString();
  assert.equal(D.timeAgo(ago(20e3), TODAY), 'just now');
  assert.equal(D.timeAgo(ago(5 * 6e4), TODAY), '5 min ago');
  assert.equal(D.timeAgo(ago(3 * 36e5), TODAY), '3 h ago');
  assert.equal(D.timeAgo(ago(30 * 36e5), TODAY), 'yesterday');
  assert.equal(D.timeAgo(ago(4 * 864e5), TODAY), '4 days ago');
  assert.equal(D.timeAgo(ago(40 * 864e5), TODAY), '1 month ago');
  assert.equal(D.timeAgo(ago(95 * 864e5), TODAY), '3 months ago');
  assert.equal(D.timeAgo(null, TODAY), '');
  assert.equal(D.timeAgo('garbage', TODAY), '');
});

test('plural', () => {
  assert.equal(D.plural(1, 'applicant'), '1 applicant');
  assert.equal(D.plural(0, 'applicant'), '0 applicants');
  assert.equal(D.plural(3, 'job'), '3 jobs');
});
