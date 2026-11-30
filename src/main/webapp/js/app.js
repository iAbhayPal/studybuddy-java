/* StudyBuddy frontend: talks to the Java servlets under /api. No API key lives here. */
const $ = id => document.getElementById(id);
const el = (tag, cls, text) => {
  const e = document.createElement(tag);
  if (cls) e.className = cls;
  if (text !== undefined) e.textContent = text; // textContent, never innerHTML -> no XSS
  return e;
};

// ---------- helpers ----------
const store = (k, v) => {
  try { if (v !== undefined) localStorage.setItem(k, v); return localStorage.getItem(k); }
  catch (e) { return null; }
};
const sessionId = store('sb-sid') ||
  store('sb-sid', crypto.randomUUID ? crypto.randomUUID() : Date.now() + Math.random().toString(36).slice(2));

async function api(path, opts = {}) {
  const res = await fetch(path, opts);
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || 'Request failed (' + res.status + ')');
  return data;
}
function toast(msg) {
  const t = $('toast'); t.textContent = msg; t.hidden = false;
  clearTimeout(toast.timer); toast.timer = setTimeout(() => t.hidden = true, 3000);
}

// ---------- theme ----------
const ACCENTS = { Blue: '#2563eb', Violet: '#7c3aed', Emerald: '#059669', Rose: '#e11d48', Amber: '#d97706' };
function setAccent(name) {
  document.documentElement.style.setProperty('--ac', ACCENTS[name]);
  document.querySelectorAll('#sw button').forEach(b => b.classList.toggle('on', b.title === name));
  store('sb-acc', name);
}
Object.keys(ACCENTS).forEach(n => {
  const b = el('button'); b.title = n; b.style.background = ACCENTS[n]; b.onclick = () => setAccent(n); $('sw').append(b);
});
function setTheme(t) {
  document.documentElement.dataset.theme = t;
  $('th').textContent = t === 'dark' ? '☀️' : '🌙';
  store('sb-theme', t);
}
$('th').onclick = () => setTheme(document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark');
setTheme(store('sb-theme') || (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'));
setAccent(ACCENTS[store('sb-acc')] ? store('sb-acc') : 'Blue');

// ---------- tabs ----------
function showTab(n) {
  $('chat').classList.toggle('on', n === 1); $('notes').classList.toggle('on', n === 2);
  $('t1').classList.toggle('on', n === 1);   $('t2').classList.toggle('on', n === 2);
}
$('t1').onclick = () => showTab(1);
$('t2').onclick = () => showTab(2);

// ---------- chat ----------
function addRow(cls) {
  const row = el('div', 'r ' + cls), bubble = el('div', 'b');
  if (cls !== 'u') row.append(el('div', 'av', 'S'));
  row.append(bubble); $('log').append(row); $('log').scrollTop = 1e9;
  return bubble;
}
function welcome() {
  const b = addRow('a');
  b.textContent = 'Hi! I’m StudyBuddy. Ask me anything, or add notes and I’ll answer from them with page citations.';
  const chips = el('div', 'chips');
  [['💡 Explain a topic', 'Explain this topic simply: ', false],
   ['📄 Summarize my notes', 'Summarize the key points of my notes', true],
   ['🧠 Test me', 'Ask me 3 quick questions about my notes', true]].forEach(([label, text, needsNotes]) => {
    const chip = el('button', 'chip', label);
    chip.onclick = () => { $('q').value = text; if (needsNotes && !$('use').disabled) $('use').checked = true; $('q').focus(); };
    chips.append(chip);
  });
  b.append(chips);
}
function renderSources(bubble, hits) {
  if (!hits || !hits.length) return;
  const d = el('details'); d.append(el('summary', '', 'Sources (' + hits.length + ')'));
  hits.forEach((h, i) => {
    const s = el('div', 's');
    s.append(el('strong', '', '[' + (i + 1) + '] ' + h.chunk.source + ', page ' + h.chunk.page + ' '),
             el('small', '', '(score ' + h.score.toFixed(2) + ')'),
             el('div', '', h.chunk.text.slice(0, 300) + '…'));
    d.append(s);
  });
  bubble.append(d);
}
async function loadHistory() {
  try {
    const msgs = await api('/api/chat?sessionId=' + encodeURIComponent(sessionId));
    msgs.forEach(m => { addRow(m.role === 'user' ? 'u' : 'a').textContent = m.content; });
  } catch (e) { /* first visit or server not ready: just show the welcome message */ }
}
$('f').onsubmit = async e => {
  e.preventDefault();
  const q = $('q').value.trim(); if (!q) return;
  $('q').value = ''; addRow('u').textContent = q;
  const bot = addRow('a'); bot.innerHTML = '<span class="dots"><i></i><i></i><i></i></span>';
  $('go').disabled = true;
  try {
    const data = await api('/api/chat', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ sessionId, question: q, useNotes: $('use').checked })
    });
    bot.textContent = data.answer; renderSources(bot, data.sources);
  } catch (err) { bot.classList.add('err'); bot.textContent = err.message; }
  $('go').disabled = false; $('q').focus(); $('log').scrollTop = 1e9;
};
$('nc').onclick = async () => {
  try { await api('/api/chat?sessionId=' + encodeURIComponent(sessionId), { method: 'DELETE' }); } catch (e) { toast(e.message); }
  $('log').replaceChildren(); welcome();
};

// ---------- notes ----------
async function loadDocs() {
  try {
    const docs = await api('/api/documents');
    $('docs').replaceChildren();
    docs.forEach(d => {
      const chip = el('div', 'doc'); chip.append(el('span', '', '📄 ' + d.name + ' · ' + d.chunkCount));
      const x = el('button', '', '×'); x.title = 'Remove';
      x.onclick = async () => {
        try { await api('/api/documents?id=' + d.id, { method: 'DELETE' }); loadDocs(); }
        catch (err) { toast(err.message); }
      };
      chip.append(x); $('docs').append(chip);
    });
    const total = docs.reduce((n, d) => n + d.chunkCount, 0);
    $('cnt').textContent = total ? '(' + total + ' chunks)' : '(none yet)';
    $('use').disabled = !total; if (!total) $('use').checked = false;
  } catch (err) { toast(err.message); }
}
$('files').onchange = () => $('fn').textContent = [...$('files').files].map(f => f.name).join(', ');
const dz = $('dz');
['dragover', 'dragenter'].forEach(v => dz.addEventListener(v, e => { e.preventDefault(); dz.classList.add('ov'); }));
['dragleave', 'drop'].forEach(v => dz.addEventListener(v, e => { e.preventDefault(); dz.classList.remove('ov'); }));
dz.addEventListener('drop', e => { $('files').files = e.dataTransfer.files; $('files').onchange(); });

$('add').onclick = async () => {
  const files = [...$('files').files], paste = $('paste').value.trim();
  if (!files.length && !paste) { $('ust').textContent = 'Choose a file or paste some text.'; return; }
  const form = new FormData();
  files.forEach(f => form.append('files', f));
  if (paste) form.append('paste', paste);
  $('add').disabled = true; $('ust').textContent = 'Uploading…';
  try {
    const data = await api('/api/upload', { method: 'POST', body: form });
    $('ust').textContent = '✓ Added ' + data.added + ' chunks. Switch to Chat and turn on “Use my notes”.';
    $('files').value = ''; $('fn').textContent = ''; $('paste').value = '';
    loadDocs();
  } catch (err) { $('ust').textContent = err.message; }
  $('add').disabled = false;
};

// ---------- quiz ----------
$('qz').onclick = async () => {
  const topic = $('topic').value.trim(); if (!topic) { toast('Enter a topic first'); return; }
  const out = el('div', 'm', 'Writing questions…'); $('qo').replaceChildren(out); $('qz').disabled = true;
  try {
    const data = await api('/api/quiz', {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ topic, count: parseInt($('n').value, 10) || 5 })
    });
    out.textContent = data.quiz;
  } catch (err) { out.classList.add('err'); out.textContent = err.message; }
  $('qz').disabled = false;
};

// ---------- start ----------
welcome(); loadHistory(); loadDocs();
