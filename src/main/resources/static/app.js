let authMode = 'login';
let token = localStorage.getItem('token') || '';
let username = localStorage.getItem('username') || '';
let selectedTaskId = null;
let timer = null;

const el = (id) => document.getElementById(id);

function setMessage(id, message) {
  el(id).textContent = message || '';
}

async function api(path, options = {}) {
  const headers = options.headers || {};
  if (token) headers.Authorization = `Bearer ${token}`;
  const response = await fetch(path, { ...options, headers });
  if (!response.ok) {
    let message = '请求失败';
    try {
      message = (await response.json()).message || message;
    } catch (_) {}
    throw new Error(message);
  }
  return response.json();
}

function statusClass(status) {
  if (!status) return '';
  if (status.endsWith('SUCCESS')) return 'ok';
  if (status.endsWith('FAILED')) return 'bad';
  return 'running';
}

function renderAuthMode() {
  el('loginTab').classList.toggle('active', authMode === 'login');
  el('registerTab').classList.toggle('active', authMode === 'register');
  el('authSubmit').textContent = authMode === 'login' ? '登录' : '注册并登录';
}

function renderSession() {
  const loggedIn = Boolean(token);
  el('authPanel').classList.toggle('hidden', loggedIn);
  el('workspace').classList.toggle('hidden', !loggedIn);
  el('currentUsername').textContent = username;
  if (loggedIn && !timer) {
    timer = setInterval(async () => {
      await loadTasks(false);
      if (selectedTaskId) await selectTask(selectedTaskId, false);
    }, 4000);
  }
  if (!loggedIn && timer) {
    clearInterval(timer);
    timer = null;
  }
}

async function submitAuth(event) {
  event.preventDefault();
  setMessage('authMessage', '');
  try {
    const data = await api(`/api/auth/${authMode}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        username: el('username').value.trim(),
        password: el('password').value
      })
    });
    token = data.token;
    username = data.username;
    localStorage.setItem('token', token);
    localStorage.setItem('username', username);
    renderSession();
    await loadTasks();
  } catch (error) {
    setMessage('authMessage', error.message);
  }
}

function logout() {
  token = '';
  username = '';
  selectedTaskId = null;
  localStorage.removeItem('token');
  localStorage.removeItem('username');
  el('taskList').innerHTML = '';
  renderDetail(null);
  renderSession();
}

async function upload(event) {
  event.preventDefault();
  const file = el('zipFile').files[0];
  if (!file) return;
  setMessage('taskMessage', '');
  el('uploadBtn').disabled = true;
  el('uploadBtn').textContent = '上传中...';
  const form = new FormData();
  form.append('file', file);
  try {
    const task = await api('/api/tasks/upload', { method: 'POST', body: form });
    setMessage('taskMessage', `任务 #${task.id} 已创建，后台正在构建部署。`);
    await loadTasks();
    await selectTask(task.id);
  } catch (error) {
    setMessage('taskMessage', error.message);
  } finally {
    el('uploadBtn').textContent = '创建部署任务';
    el('uploadBtn').disabled = !el('zipFile').files[0];
  }
}

async function loadTasks(showError = true) {
  try {
    const tasks = await api('/api/tasks');
    el('taskList').innerHTML = '';
    tasks.forEach((task) => {
      const button = document.createElement('button');
      button.className = `task-item ${selectedTaskId === task.id ? 'selected' : ''}`;
      button.type = 'button';
      button.innerHTML = `<span>#${task.id} ${escapeHtml(task.originalFilename)}</span><strong class="${statusClass(task.status)}">${task.status}</strong>`;
      button.addEventListener('click', () => selectTask(task.id));
      el('taskList').appendChild(button);
    });
  } catch (error) {
    if (showError) setMessage('taskMessage', error.message);
  }
}

async function selectTask(id, showError = true) {
  try {
    selectedTaskId = id;
    renderDetail(await api(`/api/tasks/${id}`));
    await loadTasks(false);
  } catch (error) {
    if (showError) setMessage('taskMessage', error.message);
  }
}

function renderDetail(task) {
  el('taskDetail').classList.toggle('hidden', !task);
  el('emptyDetail').classList.toggle('hidden', Boolean(task));
  if (!task) return;
  el('detailTitle').textContent = `任务 #${task.id}`;
  el('detailImage').textContent = task.imageName || '-';
  el('detailResource').textContent = task.k8sResourceName || '-';
  el('detailStatus').textContent = task.status;
  el('detailStatus').className = statusClass(task.status);
  el('buildLog').textContent = task.buildLog || '暂无日志';
  el('deployLog').textContent = task.deployLog || '暂无日志';
  el('serviceLink').classList.toggle('hidden', !task.serviceUrl);
  el('serviceLink').href = task.serviceUrl || '#';
}

function escapeHtml(value) {
  return String(value)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#039;');
}

el('loginTab').addEventListener('click', () => {
  authMode = 'login';
  renderAuthMode();
});
el('registerTab').addEventListener('click', () => {
  authMode = 'register';
  renderAuthMode();
});
el('authForm').addEventListener('submit', submitAuth);
el('logoutBtn').addEventListener('click', logout);
el('uploadForm').addEventListener('submit', upload);
el('refreshBtn').addEventListener('click', () => loadTasks());
el('zipFile').addEventListener('change', () => {
  el('uploadBtn').disabled = !el('zipFile').files[0];
});

renderAuthMode();
renderSession();
if (token) loadTasks();
