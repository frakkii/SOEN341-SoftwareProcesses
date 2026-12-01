/* What the "Recommended for you" section on the jobs page (jobs.html) shows, from the
   GET /api/jobs/recommendations result or error. No DOM code here so
   src/webapp/tests/jobRecommendations.test.js can run it with Node; js/jobs.js draws it. */
(function (root, factory) {
  const lib = factory();
  if (typeof module === 'object' && module.exports) module.exports = lib;
  else root.CCJobRecommendations = lib;
})(typeof self !== 'undefined' ? self : this, function () {

  const MAX_SKILLS = 6;
  const AI_NOTICE = 'These recommendations are AI-generated from your resume and profile. '
    + 'Check each posting yourself before you apply; the AI can be wrong or miss context.';
  const DEMO_BADGE = 'Demo mode: keyword matches, not a real AI review';
  const UPLOAD = { label: 'Upload a resume', href: 'resume.html' };
  const PROFILE = { label: 'Add skills to your profile', href: 'profile.html' };

  const text = v => (typeof v === 'string' ? v.trim() : '');

  // One recommended posting in the shape the page draws, or null if it can't be shown
  function recommendationItem(raw) {
    if (!raw || typeof raw !== 'object') return null;
    const id = raw.postId;
    const reason = text(raw.reason);
    if (!Number.isInteger(id) || !reason) return null;
    const seen = new Set();
    const skills = (Array.isArray(raw.matchedSkills) ? raw.matchedSkills : [])
      .map(text)
      .filter(s => s && !seen.has(s.toLowerCase()) && seen.add(s.toLowerCase()))
      .slice(0, MAX_SKILLS);
    return {
      id,
      title: text(raw.title) || 'Untitled role',
      company: text(raw.companyName) || 'Company',
      location: text(raw.location) || 'Location not specified',
      category: text(raw.category),
      jobType: text(raw.jobType),
      salary: text(raw.salary),
      deadline: raw.applicationDeadline || null,
      reason,
      skills,
      href: 'job.html?id=' + encodeURIComponent(id)
    };
  }

  // The section while the request is running
  function loadingState() {
    return { kind: 'loading', message: 'Finding postings that match your resume…', items: [], demo: false, notice: '', action: null };
  }

  // The section for a successful response. kind is 'list', 'no-resume' or 'empty'.
  function recommendationState(result) {
    const r = result && typeof result === 'object' ? result : {};
    const demo = r.demo === true;
    const notice = text(r.notice) || AI_NOTICE;
    const items = (Array.isArray(r.recommendations) ? r.recommendations : []).map(recommendationItem).filter(Boolean);
    // The demo badge labels results, so it's only shown next to them
    const base = { demo, notice, badge: '' };

    if (r.state === 'NO_RESUME') {
      return { ...base, kind: 'no-resume', items: [], action: UPLOAD,
        message: text(r.message) || 'Upload a resume to get job recommendations based on it.' };
    }
    if (!items.length) {
      const noPostings = r.state === 'NO_OPEN_POSTINGS';
      return { ...base, kind: 'empty', items: [], action: noPostings ? null : PROFILE,
        message: text(r.message) || (noPostings
          ? 'There are no open postings you haven’t applied to yet. Check back soon.'
          : 'None of the open postings closely match your resume right now.') };
    }
    return { ...base, kind: 'list', items, action: null, badge: demo ? DEMO_BADGE : '',
      message: items.length === 1 ? '1 posting matches your resume' : `${items.length} postings match your resume` };
  }

  // The section when the request failed (err from CC.api: a message and the HTTP status)
  function errorState(err) {
    const status = err && err.status;
    const serverMessage = text(err && err.message);
    let message, action = null;
    if (status === 403) {
      message = 'Job recommendations are for job seeker accounts.';
    } else if (status === 404) {
      message = 'Job recommendations aren’t available on this server yet.';
    } else if (status === 415 || status === 422) {
      // The resume itself is the problem (wrong format, unreadable, too long)
      message = serverMessage || 'We couldn’t read your resume.';
      action = UPLOAD;
    } else if (status === 503) {
      message = serverMessage || 'The AI couldn’t be reached right now. Please try again later.';
    } else {
      message = 'Couldn’t load recommendations. ' + (serverMessage || 'Please try again.');
    }
    return { kind: 'error', message, items: [], demo: false, notice: '', badge: '', action,
      retry: status !== 403 && status !== 404 };
  }

  return { MAX_SKILLS, AI_NOTICE, DEMO_BADGE, recommendationItem, loadingState, recommendationState, errorState };
});
