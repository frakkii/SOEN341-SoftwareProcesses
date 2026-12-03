/* Favourited postings page. Saved IDs belong to the signed-in user (the server uses
   the session); job details come from the public active-postings endpoint. */
(function () {
  if (!window.CC) return;

  const { api, esc, icon, jobView, fmtDate, colorFor, toast } = CC;
  const Logic = window.CCFavouritesLogic;
  const $ = id => document.getElementById(id);
  const results = $('favourites-results');
  const loading = $('favourites-loading');
  const empty = $('favourites-empty');
  const error = $('favourites-error');
  const count = $('favourites-count');

  // Keep the shared My Tools item usable on this page even if an older branch version
  // accidentally put its active class into the href attribute.
  const navLink = document.querySelector('.dd-panel a[href^="favourites.html"]');
  if (navLink) {
    navLink.setAttribute('href', 'favourites.html');
    navLink.classList.add('active');
    navLink.closest('.dd')?.classList.add('active');
    [...navLink.parentNode.childNodes].forEach(node => {
      if (node.nodeType === Node.TEXT_NODE && node.textContent.includes('modified tab for fav posts')) node.remove();
    });
  }

  function jobCard(raw) {
    const job = jobView(raw);
    const [c1, c2] = colorFor(job.company);
    const chips = [
      `<span class="chip">${icon('pin')}${esc(job.location)}</span>`,
      job.category && `<span class="chip">${icon('briefcase')}${esc(job.category)}</span>`,
      job.jobType && `<span class="chip">${icon('clock')}${esc(job.jobType)}</span>`,
      job.salary && `<span class="chip pay">${icon('cash')}${esc(job.salary)}</span>`
    ].filter(Boolean).join('');
    const summary = job.description.length > 220
      ? job.description.slice(0, 220).trimEnd() + '…'
      : job.description;

    return `<article class="card post job" data-favourite-id="${esc(job.id)}" style="--c1:${c1};--c2:${c2}">
      <div class="p-top"><div class="logo" aria-hidden="true">${esc(job.company[0])}</div>
        <div class="who"><h3>${esc(job.title)}</h3><small>${esc(job.company)}${job.deadline ? ' · Apply by ' + esc(fmtDate(job.deadline)) : ''}</small></div></div>
      <div class="chips">${chips}</div>
      ${summary ? `<p class="p-body">${esc(summary)}</p>` : ''}
      ${job.skills.length ? `<div class="tags">${job.skills.slice(0, 6).map(skill => `<span class="tag">${esc(skill)}</span>`).join('')}</div>` : ''}
      <div class="actions">
        <a class="btn primary" href="job.html?id=${encodeURIComponent(job.id)}">View details</a>
        ${window.CCSavedJobs.button(job.id)}
      </div>
    </article>`;
  }

  function unavailableCard(id) {
    return `<article class="card post" data-favourite-id="${esc(id)}">
      <div class="p-top"><div class="who"><h3>Posting no longer available</h3>
        <small>This saved posting may have closed or expired.</small></div></div>
      <div class="actions">${window.CCSavedJobs.button(id)}</div>
    </article>`;
  }

  function setState(state) {
    loading.classList.toggle('hidden', state !== 'loading');
    empty.classList.toggle('hidden', state !== 'empty');
    error.classList.toggle('hidden', state !== 'error');
    results.classList.toggle('hidden', state !== 'ready');
  }

  async function load() {
    setState('loading');
    results.innerHTML = '';
    count.textContent = 'Your saved jobs';
    try {
      const [, savedIds, jobs] = await Promise.all([
        window.CCSavedJobs.load(),
        api('/api/jobs/saved'),
        api('/api/jobs')
      ]);
      const entries = Logic.entries(savedIds, jobs);
      results.innerHTML = entries.map(entry => entry.kind === 'job'
        ? jobCard(entry.job)
        : unavailableCard(entry.id)).join('');
      count.textContent = entries.length === 1
        ? '1 favourited posting'
        : `${entries.length} favourited postings`;
      setState(entries.length ? 'ready' : 'empty');
    } catch (err) {
      count.textContent = 'Favourited postings unavailable';
      error.innerHTML = `${esc(err.status === 403
        ? 'Favourited postings are only available to job seekers.'
        : 'Could not load your favourited postings. ' + err.message)} <button type="button" class="btn" id="retry-favourites">Try again</button>`;
      setState('error');
      $('retry-favourites')?.addEventListener('click', load);
    }
  }

  // savedJobs.js owns the API mutation and shared button state. It emits this event only
  // after a successful save/unsave, so the matching card can be removed safely here.
  document.addEventListener('cc:saved-job-changed', event => {
    const detail = event.detail || {};
    if (detail.saved !== false) return;
    results.querySelector(`[data-favourite-id="${CSS.escape(String(detail.postId))}"]`)?.remove();
    const remaining = results.querySelectorAll('[data-favourite-id]').length;
    count.textContent = remaining === 1 ? '1 favourited posting' : `${remaining} favourited postings`;
    if (!remaining) setState('empty');
  });

  $('refresh-favourites').addEventListener('click', load);
  load();
})();
