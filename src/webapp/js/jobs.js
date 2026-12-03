/*  job search page. Results come from GET /api/jobs?keyword=&location=&industry=&jobType=
   (open postings whose deadline hasn't passed). The search is kept in the URL so it
   survives a refresh and can be shared. */
(function () {
  if (!window.CC) return;                       // redirecting to login
  const { esc, icon, api, jobView, fmtDate, colorFor } = CC;
  const $ = s => document.querySelector(s);
  const form = $('#search'), results = $('#results'), empty = $('#empty'), count = $('#count');
  const FIELDS = ['keyword', 'location', 'industry', 'jobType'];   // names of the form fields and API parameters

  $('#search-btn').innerHTML = `${icon('search')}Search`;

  function card(raw) {
    const j = jobView(raw), [c1, c2] = colorFor(j.company);
    const chips = [
      `<span class="chip">${icon('pin')}${esc(j.location)}</span>`,
      j.category && `<span class="chip">${icon('briefcase')}${esc(j.category)}</span>`,
      j.jobType && `<span class="chip">${icon('clock')}${esc(j.jobType)}</span>`,
      j.salary && `<span class="chip pay">${icon('cash')}${esc(j.salary)}</span>`
    ].filter(Boolean).join('');
    const summary = j.description.length > 220 ? j.description.slice(0, 220).trimEnd() + '…' : j.description;
    return `<article class="card post job" style="--c1:${c1};--c2:${c2}">
      <div class="p-top"><div class="logo" aria-hidden="true">${esc(j.company[0])}</div>
        <div class="who"><h3>${esc(j.title)}</h3><small>${esc(j.company)}${j.deadline ? ' · Apply by ' + esc(fmtDate(j.deadline)) : ''}</small></div></div>
      <div class="chips">${chips}</div>
      ${summary ? `<p class="p-body">${esc(summary)}</p>` : ''}
      ${j.skills.length ? `<div class="tags">${j.skills.slice(0, 6).map(t => `<span class="tag">${esc(t)}</span>`).join('')}</div>` : ''}
      <div class="actions"><a class="btn primary" href="job.html?id=${encodeURIComponent(j.id)}">View details</a>
        ${window.CCSavedJobs.button(j.id)}</div>
    </article>`;
  }

  async function search() {
    const params = new URLSearchParams();
    FIELDS.forEach(f => { const v = form.elements[f].value.trim(); if (v) params.set(f, v); });
    history.replaceState(null, '', params.toString() ? '?' + params : location.pathname);
    $('#clear').classList.toggle('hidden', !params.toString());
    count.textContent = 'Searching…';

    try {
      const jobs = await api('/api/jobs' + (params.toString() ? '?' + params : ''));
      results.innerHTML = jobs.map(card).join('');
      count.textContent = jobs.length === 1 ? '1 open job' : `${jobs.length} open jobs`;
      empty.textContent = params.toString()
        ? 'No open jobs match your search. Try fewer words or clear the filters.'
        : 'There are no open jobs right now. Check back soon.';
      empty.classList.toggle('hidden', jobs.length > 0);
    } catch (err) {
      results.innerHTML = '';
      count.textContent = 'Jobs unavailable';
      empty.textContent = err.status === 404
        ? 'Job search isn’t available on this server yet.'
        : 'Couldn’t load jobs. ' + err.message;
      empty.classList.remove('hidden');
    }
  }

  // ---- Recommended for you (AI job matching, GET /api/jobs/recommendations) ----
  // What to show for each state is decided in js/jobRecommendations.js (unit tested)
  const R = window.CCJobRecommendations;
  const recs = $('#recs'), recsList = $('#recs-list');

  function recCard(it) {
    const [c1, c2] = colorFor(it.company);
    const chips = [
      `<span class="chip">${icon('pin')}${esc(it.location)}</span>`,
      it.jobType && `<span class="chip">${icon('clock')}${esc(it.jobType)}</span>`
    ].filter(Boolean).join('');
    return `<article class="card post job rec" style="--c1:${c1};--c2:${c2}">
      <div class="p-top"><div class="logo" aria-hidden="true">${esc(it.company[0])}</div>
        <div class="who"><h3>${esc(it.title)}</h3><small>${esc(it.company)}${it.deadline ? ' · Apply by ' + esc(fmtDate(it.deadline)) : ''}</small></div></div>
      <div class="chips">${chips}</div>
      <p class="rec-reason"><b>Why it fits:</b> ${esc(it.reason)}</p>
      ${it.skills.length ? `<div class="tags" aria-label="Keywords you share with this posting">${it.skills.map(t => `<span class="tag">${esc(t)}</span>`).join('')}</div>` : ''}
      <div class="actions"><a class="btn primary" href="${esc(it.href)}">View details</a>
        ${window.CCSavedJobs.button(it.id)}</div>
    </article>`;
  }

  function paintRecs(s) {
    recsList.setAttribute('aria-busy', s.kind === 'loading');
    $('#recs-count').textContent = s.kind === 'list' ? s.message : '';
    $('#recs-badge').textContent = s.badge || '';
    $('#recs-badge').classList.toggle('hidden', !s.badge);
    $('#recs-notice').textContent = s.notice || '';
    $('#recs-notice').classList.toggle('hidden', s.kind !== 'list');
    if (s.kind === 'list') {
      recsList.innerHTML = s.items.map(recCard).join('');
      return;
    }
    const action = s.action ? ` <a href="${esc(s.action.href)}">${esc(s.action.label)}</a>` : '';
    const retry = s.retry ? ' <button type="button" class="btn" id="recs-retry">Try again</button>' : '';
    recsList.innerHTML = `<p class="card empty recs-${s.kind}">${s.kind === 'loading' ? '<span class="recs-spin" aria-hidden="true"></span>' : ''}${esc(s.message)}${action}${retry}</p>`;
    const again = $('#recs-retry');
    if (again) again.onclick = loadRecs;
  }

  async function loadRecs() {
    paintRecs(R.loadingState());
    try {
      paintRecs(R.recommendationState(await api('/api/jobs/recommendations')));
    } catch (err) {
      paintRecs(R.errorState(err));
    }
  }

  if (R && CC.role !== 'Recruiter') {
    recs.classList.remove('hidden');
    loadRecs();
  }

  // Start from the URL so a refreshed or shared search shows the same results
  const start = new URLSearchParams(location.search);
  FIELDS.forEach(f => { form.elements[f].value = start.get(f) || ''; });

  form.addEventListener('submit', e => { e.preventDefault(); search(); });
  $('#clear').onclick = () => { form.reset(); search(); };
  search();
})();
