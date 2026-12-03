// Tests for js/jobRecommendations.js (the "Recommended for you" section of jobs.html).
// Run from the repo root with:
//   node --test src/webapp/tests/
const test = require('node:test');
const assert = require('node:assert/strict');
const path = require('node:path');

const R = require(path.join(__dirname, '..', 'js', 'jobRecommendations.js'));

const rec = (postId, extra = {}) => ({
  postId, title: 'Java Developer', companyName: 'Acme', location: 'Montreal', category: 'Technology',
  jobType: 'Full-time', salary: '60000', applicationDeadline: '2026-12-31',
  reason: 'Your resume mentions Java, which this posting asks for.', matchedSkills: ['Java'], ...extra
});
const ok = (recommendations, extra = {}) => ({
  state: recommendations.length ? 'OK' : 'NO_MATCHES', demo: false,
  notice: 'These recommendations are AI-generated.', message: '', recommendations, ...extra
});

test('a list of matches shows each job with its reason and the AI notice', () => {
  const s = R.recommendationState(ok([rec(1), rec(2, { title: 'SQL Analyst' })]));
  assert.equal(s.kind, 'list');
  assert.equal(s.message, '2 postings match your resume');
  assert.deepEqual(s.items.map(i => i.id), [1, 2]);
  assert.equal(s.items[1].title, 'SQL Analyst');
  assert.equal(s.items[0].reason, 'Your resume mentions Java, which this posting asks for.');
  assert.equal(s.items[0].href, 'job.html?id=1');
  assert.equal(s.notice, 'These recommendations are AI-generated.');
  assert.equal(s.badge, '');
  assert.equal(R.recommendationState(ok([rec(1)])).message, '1 posting matches your resume');
});

test('demo results are labelled as demo', () => {
  const s = R.recommendationState(ok([rec(1)], { demo: true }));
  assert.equal(s.demo, true);
  assert.equal(s.badge, R.DEMO_BADGE);
  assert.match(s.badge, /Demo mode/);
  // Without results there is nothing to label
  assert.equal(R.recommendationState({ state: 'NO_RESUME', demo: true, recommendations: [] }).badge, '');
});

test('the AI notice is always there, even if the server leaves it out', () => {
  const s = R.recommendationState(ok([rec(1)], { notice: '' }));
  assert.equal(s.notice, R.AI_NOTICE);
  assert.match(s.notice, /AI-generated/);
});

test('no resume asks for one with a link to the resume page', () => {
  const s = R.recommendationState({ state: 'NO_RESUME', demo: false, message: 'Upload a resume first.', recommendations: [] });
  assert.equal(s.kind, 'no-resume');
  assert.equal(s.message, 'Upload a resume first.');
  assert.deepEqual(s.action, { label: 'Upload a resume', href: 'resume.html' });
});

test('no matches and no open postings are empty states', () => {
  const none = R.recommendationState(ok([], { message: 'None of the open postings closely match your resume right now.' }));
  assert.equal(none.kind, 'empty');
  assert.match(none.message, /None of the open postings/);
  assert.equal(none.action.href, 'profile.html');

  const noPostings = R.recommendationState({ state: 'NO_OPEN_POSTINGS', recommendations: [] });
  assert.equal(noPostings.kind, 'empty');
  assert.match(noPostings.message, /no open postings/);
  assert.equal(noPostings.action, null);
});

test('jobs without an id or a reason are not shown', () => {
  const s = R.recommendationState(ok([rec(1), rec(null), rec('2'), rec(3, { reason: '   ' }), null, 'x']));
  assert.deepEqual(s.items.map(i => i.id), [1]);
  // nothing usable left means the empty state, not an empty list
  assert.equal(R.recommendationState(ok([rec(3, { reason: '' })], { state: 'OK' })).kind, 'empty');
});

test('a broken or missing response is an empty state, not a crash', () => {
  for (const bad of [null, undefined, 'oops', {}, { recommendations: 'nope' }]) {
    assert.equal(R.recommendationState(bad).kind, 'empty');
  }
});

test('missing job fields get readable fallbacks', () => {
  const item = R.recommendationItem({ postId: 9, reason: 'Fits.' });
  assert.equal(item.title, 'Untitled role');
  assert.equal(item.company, 'Company');
  assert.equal(item.location, 'Location not specified');
  assert.deepEqual(item.skills, []);
  assert.equal(item.deadline, null);
});

test('matched skills are trimmed, de-duplicated and capped', () => {
  const item = R.recommendationItem(rec(1, { matchedSkills: [' Java ', 'java', '', 'SQL', 3, 'A', 'B', 'C', 'D', 'E'] }));
  assert.deepEqual(item.skills, ['Java', 'SQL', 'A', 'B', 'C', 'D']);
  assert.equal(item.skills.length, R.MAX_SKILLS);
});

test('the job link encodes the id', () => {
  assert.equal(R.recommendationItem(rec(12)).href, 'job.html?id=12');
});

test('loading state has a message and no items', () => {
  const s = R.loadingState();
  assert.equal(s.kind, 'loading');
  assert.ok(s.message);
  assert.deepEqual(s.items, []);
});

test('errors show a clear message, and retry only when it could help', () => {
  const busy = R.errorState(Object.assign(new Error('AI job matching is busy right now. Please try again in a minute.'), { status: 503 }));
  assert.equal(busy.kind, 'error');
  assert.match(busy.message, /busy/);
  assert.equal(busy.retry, true);

  const badResume = R.errorState(Object.assign(new Error('The AI job matcher works with PDF and DOCX resumes.'), { status: 415 }));
  assert.match(badResume.message, /PDF and DOCX/);
  assert.equal(badResume.action.href, 'resume.html');

  const recruiter = R.errorState(Object.assign(new Error('Only job seekers can get job recommendations.'), { status: 403 }));
  assert.match(recruiter.message, /job seeker accounts/);
  assert.equal(recruiter.retry, false);

  assert.equal(R.errorState({ status: 404 }).retry, false);
  assert.match(R.errorState(new TypeError('Failed to fetch')).message, /^Couldn’t load recommendations\. Failed to fetch/);
  assert.match(R.errorState(undefined).message, /Please try again/);
});
