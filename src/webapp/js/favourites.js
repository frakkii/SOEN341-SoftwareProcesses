(function () {
  if (!window.CC) return;

  const { api, esc, icon, jobView, fmtDate, colorFor, toast } = CC;
  const loading = document.queryElementById('loading');
  const empty = document.getElementById('empty');
  const error = document.getElementById('error');
  const results = document.getElementById('results');

  function card(raw) {
    const job = jobView(raw);
    const [c1, c2] = colorFor(job.company);

    const chips = [
      `<span class="chip">${icon('pin')}${esc(job.location)}</span>`,
      job.category &&
        `<span class="chip">${icon('briefcase')}${esc(job.category)}</span>`,
      job.jobType &&
        `<span class="chip">${icon('clock')}${esc(job.jobType)}</span>`,
      job.salary &&
        `<span class="chip pay">${icon('cash')}${esc(job.salary)}</span>`
    ].filter(Boolean).join('');

    return `
      <article class="card post job" style="--c1:${c1};--c2:${c2}">
        <div class="p-top">
          <div class="logo" aria-hidden="true">${esc(job.company[0])}</div>
          <div class="who">
            <h3>${esc(job.title)}</h3>
            <small>${esc(job.company)}${job.deadline
              ? ' · Apply by ' + esc(fmtDate(job.deadline))
              : ''}</small>
          </div>
        </div>

        <div class="chips">${chips}</div>

        <div class="actions">
          <a class="btn primary"
             href="job.html?id=${encodeURIComponent(job.id)}">
             View details
          </a>
          ${CCSavedJobs.button(job.id)}
        </div>
      </article>`;
  }

  async function load() {
    loading.classList.remove('hidden');
    empty.classList.add('hidden');
    error.classList.add('hidden');
    results.innerHTML = '';

    try {
      await CCSavedJobs.load();

      const [savedIds, jobs] = await Promise.all([
        api('/api/jobs/saved'),
        api('/api/jobs')
      ]);

      const saved = new Set(savedIds.map(String));
      const favourites = jobs
        .map(jobView)
        .filter(job => saved.has(String(job.id)));

      loading.classList.add('hidden');

      if (!favourites.length) {
        empty.classList.remove('hidden');
        return;
      }

      results.innerHTML = favourites.map(card).join('');
    } catch (err) {
      loading.classList.add('hidden');
      error.textContent = err.status === 403
        ? 'Favourited postings are only available to job seeker accounts.'
        : 'Could not load your favourited postings. ' + err.message;
      error.classList.remove('hidden');
    }
  }

  results.addEventListener('click', async event => {
    const button = event.target.closest('[data-save-job]');
    if (!button) return;

    const postId = button.dataset.saveJob;
    if (button.getAttribute('aria-pressed') !== 'true') return;

    button.disabled = true;

    try {
      await api('/api/jobs/' + encodeURIComponent(postId) + '/saved', {
        method: 'DELETE'
      });

      const card = button.closest('.post');
      card.remove();
      toast('Removed from your favourites.');

      if (!results.querySelector('.post')) {
        empty.classList.remove('hidden');
      }
    } catch (err) {
      toast('Could not remove saved job. ' + err.message);
      button.disabled = false;
    }
  });

  load();
})();
