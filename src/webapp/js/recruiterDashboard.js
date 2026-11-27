/* Display logic for the recruiter home page (recruiterhome.html). No DOM code here so
   src/webapp/tests/recruiterDashboard.test.js can run it with Node.
   The data comes from GET /api/recruiter/dashboard (RecruiterDashboardResponse.java). */
(function (root, factory) {
  const lib = factory();
  if (typeof module === 'object' && module.exports) module.exports = lib;
  else root.CCRecruiterDashboard = lib;
})(typeof self !== 'undefined' ? self : this, function () {

  // Same stages and order as ApplicationStatus.java
  const STAGES = ['Applied', 'Under Review', 'Interview', 'Offered', 'Rejected'];
  const DAY = 864e5;

  const list = items => Array.isArray(items) ? items.filter(p => p && typeof p === 'object') : [];
  const isArchived = p => p.status === 'Archived';
  const isOpen = p => !p.status || p.status === 'Open';

  // Active = open and closed postings (open first), archived ones on their own tab.
  // The server already sends them newest first, and that order is kept within each group.
  function splitPostings(postings) {
    const all = list(postings);
    const active = all.filter(p => !isArchived(p));
    return {
      active: active.filter(isOpen).concat(active.filter(p => !isOpen(p))),
      archived: all.filter(isArchived)
    };
  }

  // Whole days from today to a YYYY-MM-DD deadline, in local time; null if there is none
  function daysUntil(deadline, today = new Date()) {
    if (!deadline) return null;
    const due = new Date(String(deadline).slice(0, 10) + 'T00:00');
    if (Number.isNaN(due.getTime())) return null;
    const start = new Date(today); start.setHours(0, 0, 0, 0);
    return Math.round((due - start) / DAY);
  }

  // What to say about a posting's deadline. soon is true for open postings due within 7 days.
  // formatDate is used for deadlines further away (the page passes a locale formatter).
  function deadlineLabel(posting, today = new Date(), formatDate = d => d) {
    const days = daysUntil(posting && posting.applicationDeadline, today);
    if (days === null) return { text: 'No deadline', soon: false };
    if (!isOpen(posting)) return { text: 'Deadline ' + formatDate(posting.applicationDeadline), soon: false };
    if (days < 0) return { text: 'Deadline passed', soon: false };
    if (days === 0) return { text: 'Closes today', soon: true };
    if (days === 1) return { text: 'Closes tomorrow', soon: true };
    if (days <= 7) return { text: 'Closes in ' + days + ' days', soon: true };
    return { text: 'Apply by ' + formatDate(posting.applicationDeadline), soon: false };
  }

  // One bar per stage, always in stage order, with its share of all applicants (0-100)
  function pipelineBars(pipeline) {
    const source = pipeline && typeof pipeline === 'object' ? pipeline : {};
    const counts = STAGES.map(label => Math.max(0, Number(source[label]) || 0));
    const total = counts.reduce((a, b) => a + b, 0);
    return {
      total,
      bars: STAGES.map((label, i) => ({
        label,
        count: counts[i],
        pct: total ? Math.round(counts[i] * 100 / total) : 0
      }))
    };
  }

  // "Ana Lee applied to Developer" or "Ana Lee moved to Interview for Developer"
  function activityText(item) {
    const who = (item && item.applicantName) || 'A candidate';
    const job = (item && item.postingTitle) || 'a job';
    if (item && item.kind === 'STATUS_CHANGED') {
      return item.status === 'Rejected'
        ? who + ' was rejected for ' + job
        : who + ' moved to ' + (item.status || 'a new stage') + ' for ' + job;
    }
    return who + ' applied to ' + job;
  }

  // Short relative time for the activity feed: "just now", "5 min ago", "3 h ago", "yesterday"...
  function timeAgo(iso, now = new Date()) {
    const then = new Date(iso);
    if (!iso || Number.isNaN(then.getTime())) return '';
    const mins = Math.floor((now - then) / 6e4);
    if (mins < 1) return 'just now';
    if (mins < 60) return mins + ' min ago';
    const hours = Math.floor(mins / 60);
    if (hours < 24) return hours + ' h ago';
    const days = Math.floor(hours / 24);
    if (days === 1) return 'yesterday';
    if (days < 30) return days + ' days ago';
    const months = Math.floor(days / 30);
    return months === 1 ? '1 month ago' : months + ' months ago';
  }

  const plural = (n, word) => n + ' ' + word + (n === 1 ? '' : 's');

  return { STAGES, splitPostings, daysUntil, deadlineLabel, pipelineBars, activityText, timeAgo, plural };
});
