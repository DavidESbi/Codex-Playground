async function fetchJson(url, options = {}) {
  const response = await fetch(url, {
    headers: { 'Content-Type': 'application/json' },
    ...options,
  });

  if (!response.ok) {
    const message = await response.json().catch(() => ({ error: response.statusText }));
    throw new Error(message.error || 'Request failed');
  }

  return response.json();
}

async function loadPatches() {
  const patches = await fetchJson('/api/patches');
  const patchContainer = document.getElementById('patches');
  const patchSelect = document.querySelector('select[name="patch"]');

  patchContainer.innerHTML = '';
  patchSelect.innerHTML = '';

  if (!patches.length) {
    patchContainer.innerHTML = '<p>No patches yet. Create one above.</p>';
    return;
  }

  patches.forEach((patch) => {
    const card = document.createElement('div');
    card.className = 'patch-card';
    card.innerHTML = `
      <h3>${patch.name}</h3>
      <p>${patch.description || 'No description provided.'}</p>
      <small>Created ${patch.createdAt}</small>
    `;
    patchContainer.appendChild(card);

    const option = document.createElement('option');
    option.value = patch.id;
    option.textContent = patch.name;
    patchSelect.appendChild(option);
  });
}

async function loadCommits() {
  const commits = await fetchJson('/api/commits');
  const commitSelect = document.querySelector('select[name="commit"]');
  commitSelect.innerHTML = '';

  if (!commits.length) {
    const option = document.createElement('option');
    option.value = '';
    option.textContent = 'No commits available';
    commitSelect.appendChild(option);
    return;
  }

  commits.forEach((commit) => {
    const option = document.createElement('option');
    option.value = commit.id;
    option.textContent = `#${commit.commitNumber} ${commit.author} (${commit.description.slice(0, 32)})`;
    commitSelect.appendChild(option);
  });
}

async function init() {
  await loadPatches();
  await loadCommits();

  document.getElementById('patch-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const form = event.target;
    const payload = {
      name: form.name.value,
      description: form.description.value,
    };

    try {
      await fetchJson('/api/patches', {
        method: 'POST',
        body: JSON.stringify(payload),
      });
      form.reset();
      await loadPatches();
    } catch (error) {
      alert(error.message);
    }
  });

  document.getElementById('move-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const form = event.target;
    const commitId = form.commit.value;
    const patchId = form.patch.value;

    if (!commitId || !patchId) {
      alert('Choose a commit and a patch to move.');
      return;
    }

    try {
      await fetchJson(`/api/commits/${commitId}/move`, {
        method: 'PUT',
        body: JSON.stringify({ patchId: Number(patchId) }),
      });
      await loadCommits();
    } catch (error) {
      alert(error.message);
    }
  });
}

init().catch((error) => {
  console.error(error);
});
