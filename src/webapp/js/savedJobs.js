/* Saved-job controls shared by the feed, search results and job details. */
(function () {
  if (!window.CC) return;
  const { api, esc, icon, role, toast } = CC;
  const savedIds = new Set();
  let loaded = false;
  let loading;

  function syncButtons(postId) {
    document.querySelectorAll('[data-save-job]').forEach(button => {
      if (postId != null && button.dataset.saveJob !== String(postId)) return;
      const saved = savedIds.has(button.dataset.saveJob);
      button.classList.toggle('on', saved);
      button.setAttribute('aria-pressed', String(saved));
      button.lastElementChild.textContent = saved ? 'Saved' : 'Save';
      button.disabled = !loaded;
    });
  }

  function button(postId) {
    if (role === 'Recruiter') return '';
    const saved = savedIds.has(String(postId));
    return `<button type="button" class="act save${saved ? ' on' : ''}" data-save-job="${esc(postId)}"
        aria-pressed="${saved}"${loaded ? '' : ' disabled'}>${icon('bookmark')}<span>${saved ? 'Saved' : 'Save'}</span></button>`;
  }

  async function load() {
    if (role === 'Recruiter') return;
    if (!loading) {
      loading = api('/api/jobs/saved').then(ids => {
        savedIds.clear();
        ids.forEach(id => savedIds.add(String(id)));
        loaded = true;
        syncButtons();
      }).catch(error => {
        loaded = true;
        syncButtons();
        toast('Could not load saved jobs. ' + error.message);
      });
    }
    return loading;
  }

  document.addEventListener('click', async event => {
    const button = event.target.closest('[data-save-job]');
    if (!button || button.disabled) return;

    const postId = button.dataset.saveJob;
    const saved = button.getAttribute('aria-pressed') !== 'true';
    button.disabled = true;
    try {
      await api('/api/jobs/' + encodeURIComponent(postId) + '/saved', {
        method: saved ? 'PUT' : 'DELETE'
      });
      if (saved) savedIds.add(postId);
      else savedIds.delete(postId);
      syncButtons(postId);
      window.dispatchEvent(new CustomEvent('cc:saved-job-changed', {
        detail: { postId, saved }
      }));
      toast(saved ? 'Saved to your favourites.' : 'Removed from your favourites.');
    } catch (error) {
      toast('Could not update saved job. ' + error.message);
    } finally {
      button.disabled = false;
    }
  });

  window.CCSavedJobs = { button, load };
  load();
})();
