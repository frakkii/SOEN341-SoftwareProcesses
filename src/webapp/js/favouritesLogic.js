/* Pure saved-posting list logic; kept DOM-free so Node can test it. */
(function (root, factory) {
  const lib = factory();
  if (typeof module === 'object' && module.exports) module.exports = lib;
  else root.CCFavouritesLogic = lib;
})(typeof self !== 'undefined' ? self : this, function () {
  function entries(savedIds, jobs) {
    const ids = [...new Set((Array.isArray(savedIds) ? savedIds : [])
      .filter(id => id !== null && id !== undefined && String(id).trim() !== '')
      .map(String))];
    const byId = new Map();
    (Array.isArray(jobs) ? jobs : []).forEach(job => {
      if (!job || typeof job !== 'object') return;
      const id = job.postId ?? job.id;
      if (id !== null && id !== undefined) byId.set(String(id), job);
    });
    return ids.map(id => byId.has(id)
      ? { kind: 'job', id, job: byId.get(id) }
      : { kind: 'unavailable', id });
  }

  return { entries };
});
