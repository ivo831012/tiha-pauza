import { PATTERNS, PHASE, MEDIT, MEDIT_OUTRO, EYES, STRETCH, GROUND, GROUND_SAY, METTA_SAY, SAY, MOODS, TIPS } from './content.js';
import {
  isNative, WEB_VERSION, NATIVE_VERSION, store, S, saveS, ac, bell, tone, tapHaptic, breathHaptic, cueHaptic, testVibration,
  awake, syncReminders, onReminderTap, onBack, minimize, onResume,
  upd, onUpd, appReady, checkUpdate, applyUpdate, openApkDownload, openReleases,
} from './native.js';
import { say, hush, voices, loadVoices, tts, checkTTS, installTTS, PHONE } from './voice.js';
import { ANIMS, createBreathCanvas, demoState } from './anim.js';

const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];
const pad = n => String(n).padStart(2, '0');
const fmt = s => { s = Math.max(0, Math.ceil(s)); return pad(Math.floor(s / 60)) + ':' + pad(s % 60); };
const dayKey = d => d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

/* ---------- icons (1.6px line, 24 grid) ---------- */
const P = d => `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${d}</svg>`;
const I = {
  today: P('<circle cx="12" cy="12" r="4"/><path d="M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4"/>'),
  breathe: P('<path d="M3 9h11a3 3 0 1 0-3-3"/><path d="M3 15h15a3 3 0 1 1-3 3"/><path d="M3 12h7"/>'),
  meditate: P('<circle cx="12" cy="5.5" r="2"/><path d="M12 9.5c-2.5 0-4 1.6-4.6 4L6 17h12l-1.4-3.5c-.6-2.4-2.1-4-4.6-4z"/><path d="M4 20c2.5-1.2 5-1.8 8-1.8s5.5.6 8 1.8"/>'),
  eyes: P('<path d="M2 12s3.6-6.5 10-6.5S22 12 22 12s-3.6 6.5-10 6.5S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>'),
  more: P('<circle cx="6" cy="6" r="1.6"/><circle cx="18" cy="6" r="1.6"/><circle cx="6" cy="18" r="1.6"/><circle cx="18" cy="18" r="1.6"/>'),
  play: P('<path d="M8 5.5v13l10.5-6.5z" fill="currentColor"/>'),
  stop: P('<rect x="7" y="7" width="10" height="10" rx="2" fill="currentColor"/>'),
  skip: P('<path d="M6 6l8 6-8 6z"/><path d="M18 6v12"/>'),
  back: P('<path d="M15 5l-7 7 7 7"/>'),
  chev: P('<path d="M9 5l7 7-7 7"/>'),
  voice: P('<path d="M4 9.5v5h3.5L13 19V5L7.5 9.5z"/><path d="M16.5 8.5a5 5 0 0 1 0 7"/><path d="M19 6a8.5 8.5 0 0 1 0 12"/>'),
  vib: P('<rect x="8" y="3.5" width="8" height="17" rx="2"/><path d="M4.5 8v8M19.5 8v8M2 10v4M22 10v4"/>'),
  bell: P('<path d="M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15z"/><path d="M10 20.5a2 2 0 0 0 4 0"/>'),
  stretch: P('<circle cx="12" cy="4.5" r="2"/><path d="M4 8.5l8 1.5 8-1.5"/><path d="M12 10v5l-3 6M12 15l3 6"/>'),
  ground: P('<path d="M12 21V11"/><path d="M12 11c0-4 3-7 7-7 0 4-3 7-7 7z"/><path d="M12 14c0-3-2.5-5.5-6-5.5 0 3 2.5 5.5 6 5.5z"/><path d="M5 21h14"/>'),
  journal: P('<path d="M6 3.5h11a1.5 1.5 0 0 1 1.5 1.5v15.5H7.5A2 2 0 0 1 5.5 18.5V5A1.5 1.5 0 0 1 6 3.5z"/><path d="M9 8h6M9 11.5h6M5.5 18.5a2 2 0 0 1 2-2h11"/>'),
  gear: P('<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>'),
  heart: P('<path d="M12 20s-7.5-4.5-7.5-10A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 7.5 3c0 5.5-7.5 10-7.5 10z"/>'),
  moon: P('<path d="M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"/>'),
  wave: P('<path d="M2 12c2.5-4 5-4 7.5 0s5 4 7.5 0 3.5-3 5-1.5"/>'),
  monitor: P('<rect x="3" y="4" width="18" height="12" rx="2"/><path d="M8 20h8M12 16v4"/>'),
  update: P('<path d="M20 12a8 8 0 1 1-2.3-5.6L20 8.5"/><path d="M20 3.5v5h-5"/>'),
};

/* ---------- ripple + haptic on every pressable ---------- */
document.addEventListener('pointerdown', e => {
  const el = e.target.closest('.press'); if (!el || el.disabled) return;
  const r = el.getBoundingClientRect(), size = Math.max(r.width, r.height) * 2.2, sp = document.createElement('span');
  sp.className = 'ripple'; sp.style.width = sp.style.height = size + 'px';
  sp.style.left = (e.clientX - r.left - size / 2) + 'px'; sp.style.top = (e.clientY - r.top - size / 2) + 'px';
  el.appendChild(sp); setTimeout(() => sp.remove(), 650); tapHaptic();
}, { passive: true });

/* ---------- theme ---------- */
const PALETTES = [
  { id: 'auto', name: 'Автоматично', desc: 'Нощ и мед на тъмно, Светло и топло на светло', sw: ['#0F121A', '#E3A85E', '#F7F3EE', '#D2845C'] },
  { id: 'honey', name: 'Нощ и мед', desc: 'Тъмно синьо-черно, кехлибар', sw: ['#0F121A', '#181D28', '#E3A85E', '#F4D29A'] },
  { id: 'indigo', name: 'Индиго и лавандула', desc: 'Синьо-виолетово, лилав', sw: ['#13112A', '#1D1A3A', '#B9A8F4', '#E3DAFF'] },
  { id: 'sky', name: 'Графит и небе', desc: 'Тъмно сиво, небесносиньо', sw: ['#141618', '#1D2023', '#9DC8F1', '#D6EAFB'] },
  { id: 'peach', name: 'Светло и топло', desc: 'Светъл фон, праскова', sw: ['#F7F3EE', '#FFFFFF', '#D2845C', '#F2C3A6'] },
];
const recolorFns = new Set();
function applyPalette() {
  if (S.theme) delete S.theme;
  document.documentElement.setAttribute('data-palette', PALETTES.some(p => p.id === S.palette) ? S.palette : 'auto');
  requestAnimationFrame(() => recolorFns.forEach(f => f()));
}
applyPalette();
matchMedia('(prefers-color-scheme: light)').addEventListener?.('change', () => recolorFns.forEach(f => f()));

/* ---------- bottom sheet ---------- */
const sheetBg = document.createElement('div'); sheetBg.className = 'sheet-bg';
const sheet = document.createElement('div'); sheet.className = 'sheet'; sheet.setAttribute('role', 'dialog');
document.body.append(sheetBg, sheet);
let sheetClose = null;
function openSheet(html, bind, onClose) {
  sheet.innerHTML = `<div class="grab"></div><div class="sheet-in">${html}</div>`; bind(sheet);
  sheetClose = onClose || null; requestAnimationFrame(() => { sheetBg.classList.add('open'); sheet.classList.add('open'); });
}
function closeSheet() { if (!sheet.classList.contains('open')) return false; sheet.classList.remove('open'); sheetBg.classList.remove('open'); const f = sheetClose; sheetClose = null; f && f(); return true; }
sheetBg.onclick = closeSheet;
let sy = null; sheet.addEventListener('touchstart', e => { sy = sheet.scrollTop <= 0 ? e.touches[0].clientY : null; }, { passive: true });
sheet.addEventListener('touchmove', e => { if (sy != null && e.touches[0].clientY - sy > 70) { sy = null; closeSheet(); } }, { passive: true });

/* ---------- toast ---------- */
let toastT;
function toast(text, btn, fn, ms = 4000) {
  const t = $('#toast'); $('#toastText').textContent = text; const b = $('#toastBtn');
  b.hidden = !btn; if (btn) { b.textContent = btn; b.onclick = () => { t.hidden = true; fn && fn(); }; }
  t.hidden = true; void t.offsetWidth; t.hidden = false; clearTimeout(toastT); toastT = setTimeout(() => { t.hidden = true; }, ms);
}

/* ---------- active session ---------- */
let active = null;
function stopActive() { if (active) { const a = active; active = null; a.stop(); } hush(); awake(false); document.body.classList.remove('running'); }
function beginSession() { ac(); awake(true); document.body.classList.add('running'); }
function endSession() { active = null; awake(false); document.body.classList.remove('running'); }

/* ---------- log ---------- */
function logSession(sec) {
  if (sec < 20) return; const log = store.get('tp.log', {}), k = dayKey(new Date());
  const d = log[k] || { s: 0, n: 0 }; d.s += Math.round(sec); d.n += 1; log[k] = d; store.set('tp.log', log);
}

/* ---------- shell: views, tabs, sub-screens ---------- */
const TABS = [['today', 'Днес'], ['breathe', 'Дишане'], ['meditate', 'Медитация'], ['eyes', 'Очи'], ['more', 'Още']];
const views = {}, subs = {};
const tabbar = $('#tabbar');
tabbar.insertAdjacentHTML('beforeend', TABS.map(([k, l]) => `<button class="tab" role="tab" data-tab="${k}" aria-selected="false">${I[k]}<span>${l}</span></button>`).join(''));
for (const [k] of TABS) { const v = document.createElement('section'); v.className = 'view'; v.hidden = true; v.dataset.view = k; $('#views').appendChild(v); views[k] = v; }
let tab = null, sub = null;

function stagger(root) { $$('.st', root).forEach((el, i) => el.style.setProperty('--i', i)); }
function enter(el) { el.classList.remove('enter'); void el.offsetWidth; el.classList.add('enter'); }

function goTab(k) {
  if (sub) closeSub(true);
  if (k === tab) { views[k].scrollTo({ top: 0, behavior: 'smooth' }); return; }
  stopActive(); tab = k;
  for (const [n] of TABS) views[n].hidden = n !== k;
  $$('.tab').forEach(b => b.setAttribute('aria-selected', String(b.dataset.tab === k)));
  $('#tabInd').style.transform = `translateX(${TABS.findIndex(t => t[0] === k) * 100}%)`;
  RENDER[k](views[k]); stagger(views[k]); enter(views[k]); views[k].scrollTop = 0;
}
$$('.tab').forEach(b => b.onclick = () => { tapHaptic(); goTab(b.dataset.tab); });

function openSub(k) {
  stopActive();
  let el = subs[k]; if (!el) { el = document.createElement('section'); el.className = 'sub'; $('#subs').appendChild(el); subs[k] = el; }
  SUBR[k](el); stagger(el); el.scrollTop = 0; sub = k;
  requestAnimationFrame(() => { el.classList.add('open'); enter(el); });
  tabbar.classList.add('away');
}
function closeSub(instant) {
  if (!sub) return; stopActive(); const el = subs[sub]; sub = null;
  if (instant) { el.style.transition = 'none'; el.classList.remove('open'); void el.offsetWidth; el.style.transition = ''; }
  else el.classList.remove('open');
  tabbar.classList.remove('away');
  if (tab === 'today') RENDER.today(views.today);
}
const backBtn = () => `<button class="back press" type="button" data-back>${I.back}<span>Назад</span></button>`;
document.addEventListener('click', e => { if (e.target.closest('[data-back]')) closeSub(); });

onBack(() => { if (closeSheet()) return; if (sub) closeSub(); else if (active) stopActive(); else if (tab !== 'today') goTab('today'); else minimize(); });

/* =================================================================== TODAY */
const QUICK = [
  ['sigh', 'Напрегнат съм', '1 мин · дишане', I.wave],
  ['eyes', 'Цял ден на екран', '3½ мин · очи', I.monitor],
  ['stretch', 'Схванат врат', '4 мин · тяло', I.stretch],
  ['medit', 'Много мисли', '5 мин · ум', I.meditate],
  ['ground', 'Тревожно ми е', '2 мин · сетива', I.ground],
  ['sleep', 'Не мога да заспя', '2 мин · 4-7-8', I.moon],
];
function renderToday(v) {
  const now = new Date(), h = now.getHours();
  const greet = h < 5 ? 'Лека нощ' : h < 11 ? 'Добро утро' : h < 18 ? 'Добър ден' : 'Добър вечер';
  const log = store.get('tp.log', {}), td = log[dayKey(now)];
  let streak = 0; const d = new Date(now); if (!log[dayKey(d)]) d.setDate(d.getDate() - 1);
  while (log[dayKey(d)]) { streak++; d.setDate(d.getDate() - 1); }
  const total = Object.values(log).reduce((a, x) => a + x.n, 0);
  const days = []; for (let i = 6; i >= 0; i--) { const x = new Date(now); x.setDate(x.getDate() - i); days.push(x); }
  const mins = days.map(x => (log[dayKey(x)] ? log[dayKey(x)].s / 60 : 0)), max = Math.max(10, ...mins);
  const doy = Math.floor((now - new Date(now.getFullYear(), 0, 0)) / 864e5);
  v.innerHTML = `<div class="view-in">
    <header class="head st"><span class="eyebrow">${esc(now.toLocaleDateString('bg-BG', { weekday: 'long', day: 'numeric', month: 'long' }))}</span><h1>${greet}</h1>
      <p class="lede">Как се чувстваш точно сега?</p></header>
    <div class="cards">${QUICK.map(([k, t, s, ic]) => `<button class="card qcard press st" type="button" data-q="${k}"><span class="ic">${ic}</span><div><b>${t}</b><br><span>${s}</span></div></button>`).join('')}</div>
    <div class="stats st">
      <div class="stat"><b>${td ? Math.round(td.s / 60) : 0}</b><span>мин днес</span></div>
      <div class="stat"><b>${streak}</b><span>поредни дни</span></div>
      <div class="stat"><b>${total}</b><span>сесии общо</span></div></div>
    <div class="card st"><div style="display:flex;justify-content:space-between;align-items:baseline"><h3>Последните 7 дни</h3><span class="small muted">минути</span></div>
      <div class="week">${days.map((x, i) => `<div><i class="${mins[i] ? '' : 'zero'} ${i === 6 ? 'today' : ''}" style="height:${Math.max(4, (mins[i] / max) * 60)}px;animation-delay:${i * 60}ms"></i><span>${esc(x.toLocaleDateString('bg-BG', { weekday: 'short' }))}</span></div>`).join('')}</div></div>
    <div class="tip st"><span class="eyebrow">Идея за деня</span><p>${esc(TIPS[doy % TIPS.length])}</p></div>
  </div>`;
  $$('[data-q]', v).forEach(b => b.onclick = () => {
    const q = b.dataset.q;
    if (q === 'sigh') { bSel.pat = 'sigh'; bSel.dur = 1; goTab('breathe'); }
    else if (q === 'sleep') { bSel.pat = '478'; bSel.dur = 'c4'; goTab('breathe'); }
    else if (q === 'eyes') goTab('eyes');
    else if (q === 'medit') { mSel.type = 'breaths'; mSel.dur = 5; goTab('meditate'); }
    else openSub(q);
  });
}

/* =================================================================== BREATHE */
const bSel = { pat: store.get('tp.bpat', 'box'), dur: store.get('tp.bdur', 3) };
const B_DURS = [[1, '1 мин'], ['c4', '4 цикъла'], [3, '3 мин'], [5, '5 мин'], [10, '10 мин']];
const durLabel = d => (d === 'c4' ? '4 цикъла' : d + ' мин');
const ease = x => (x < 0.5 ? 2 * x * x : 1 - Math.pow(-2 * x + 2, 2) / 2);
const bRun = { running: false, i: 0, start: 0, dur: 1, b0: 0.2, b1: 0.2, phases: PATTERNS[0].ph };
function breathState(t) {
  if (!bRun.running) { const b = 0.22 + 0.1 * Math.sin(t * 0.55); return { b, i: 0, f: 0, phases: bRun.phases, running: false }; }
  const f = Math.min(1, Math.max(0, (performance.now() - bRun.start) / (bRun.dur * 1000)));
  return { b: bRun.b0 + (bRun.b1 - bRun.b0) * ease(f), i: bRun.i, f, phases: bRun.phases, running: true };
}
let bCanvas = null;
function mountCanvas(cv) {
  if (bCanvas) { recolorFns.delete(bCanvas.recolor); bCanvas.destroy(); }
  bCanvas = createBreathCanvas(cv, breathState, () => S.anim); recolorFns.add(bCanvas.recolor);
}
const fabHTML = id => `<button class="fab press" type="button" id="${id}" aria-label="Започни">${I.play.replace('<svg', '<svg class="i-play"')}${I.stop.replace('<svg', '<svg class="i-stop"')}</button>`;
const chevDown = I.chev;
function renderBreathe(v) {
  const p = PATTERNS.find(x => x.id === bSel.pat) || PATTERNS[0];
  if (bSel.dur === 'c4' && p.id !== '478') bSel.dur = 3;
  bRun.phases = p.ph; bRun.running = false;
  v.innerHTML = `<div class="view-in">
    <header class="head st hide-on-run"><span class="eyebrow">Дишане</span><h1>${esc(p.tag)}</h1></header>
    <button class="pill press st hide-on-run" type="button" id="bPill">${esc(p.name)} · ${durLabel(bSel.dur)} ${chevDown}</button>
    <div class="stage st">
      <div class="breath"><canvas id="bCv"></canvas></div>
      <div class="phase"><span class="ph" id="bPh">Готов ли си?</span><span class="cnt" id="bCnt">&nbsp;</span></div>
      <div class="progress"><i id="bBar"></i></div>
      <div class="fab-row">
        <button class="iconbtn press" type="button" data-tog="voice" aria-label="Глас" aria-pressed="${S.voice}">${I.voice}</button>
        ${fabHTML('bGo')}
        <button class="iconbtn press" type="button" data-tog="vib" aria-label="Вибрация" aria-pressed="${S.vib}">${I.vib}</button>
      </div>
      <p class="small muted center num" id="bLeft">&nbsp;</p>
      <p class="small muted center hide-on-run" style="max-width:40ch">${esc(p.desc)}</p>
    </div>
    <p class="note st hide-on-run">Ако ти се завие свят, върни се към нормално дишане. При бременност, високо кръвно или сърдечни проблеми избягвай дългите задържания.</p>
  </div>`;
  mountCanvas($('#bCv', v));
  bindToggles(v);
  $('#bPill', v).onclick = () => openBreathSheet(v);
  $('#bGo', v).onclick = () => { if (active && active.kind === 'breathe') { stopActive(); return; } stopActive(); runBreath(v); };
}
function openBreathSheet(v) {
  const draw = () => `<span class="eyebrow">Техника</span><div class="opts">${PATTERNS.map(x => `<button class="opt press" type="button" data-p="${x.id}" aria-pressed="${x.id === bSel.pat}"><span class="mark"></span><span class="tx"><b>${esc(x.name)}</b><span>${esc(x.tag)}</span></span><span class="rh">${x.ph.map(y => String(y[1]).replace('.', ',')).join(' · ')}</span></button>`).join('')}</div>
    <span class="eyebrow">Продължителност</span><div class="chips wrap">${B_DURS.filter(d => d[0] !== 'c4' || bSel.pat === '478').map(d => `<button class="chip press" type="button" data-d="${d[0]}" aria-pressed="${d[0] === bSel.dur}">${d[1]}</button>`).join('')}</div>
    <button class="btn press" type="button" id="shDone">Готово</button>`;
  const bind = el => {
    $$('[data-p]', el).forEach(b => b.onclick = () => { bSel.pat = b.dataset.p; if (bSel.dur === 'c4' && bSel.pat !== '478') bSel.dur = 3; store.set('tp.bpat', bSel.pat); $('.sheet-in', el).innerHTML = draw(); bind(el); });
    $$('[data-d]', el).forEach(b => b.onclick = () => { bSel.dur = b.dataset.d === 'c4' ? 'c4' : +b.dataset.d; store.set('tp.bdur', bSel.dur); $$('[data-d]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
    $('#shDone', el).onclick = closeSheet;
  };
  openSheet(draw(), bind, () => renderBreathe(v));
}
function bindToggles(root) {
  $$('[data-tog]', root).forEach(b => b.onclick = () => {
    const k = b.dataset.tog; S[k] = !S[k]; saveS(); b.setAttribute('aria-pressed', String(S[k]));
    if (k === 'voice') { if (!S[k]) hush(); toast(S.voice ? 'Гласът е включен' : 'Гласът е изключен'); }
    if (k === 'vib') { if (S.vib) breathHaptic('in'); toast(S.vib ? 'Вибрацията е включена' : 'Вибрацията е изключена'); }
    if (k === 'sound') toast(S.sound ? 'Камбанките са включени' : 'Камбанките са изключени');
  });
}
function runBreath(v) {
  const p = PATTERNS.find(x => x.id === bSel.pat) || PATTERNS[0], cl = p.ph.reduce((a, x) => a + x[1], 0);
  const total = bSel.dur === 'c4' ? cl * 4 : Math.max(cl, Math.round((bSel.dur * 60) / cl) * cl);
  const hasIn2 = p.ph.some(x => x[0] === 'in2');
  let i = 0, cyc = 0, t0 = 0, phaseEnd = 0, to = null, iv = null, stopped = false;
  const go = $('#bGo', v);
  go.classList.add('on'); go.setAttribute('aria-label', 'Спри'); v.classList.add('focus'); beginSession();
  const cur = () => breathState(0).b;
  const setPhase = (k, s, idx) => {
    const b0 = cur(), target = k === 'in' ? (hasIn2 ? 0.82 : 1) : k === 'in2' ? 1 : k === 'hold' ? b0 : 0;
    Object.assign(bRun, { running: true, i: idx, start: performance.now(), dur: s, b0, b1: target });
  };
  function next() {
    if (stopped) return;
    if (i === 0) { if ((performance.now() - t0) / 1000 >= total - 0.2) return finish(true); cyc++; }
    const [k, s] = p.ph[i];
    setPhase(k, s, i); $('#bPh', v).textContent = PHASE[k];
    tone(k.startsWith('in') ? 440 : k === 'hold' ? 392 : 330, 0.6, 0.05);
    breathHaptic(k === 'in' ? 'in' : k.startsWith('out') ? 'out' : 'hold');
    if (cyc <= 3 && s >= 2.5) say(PHASE[k] + '.');
    phaseEnd = performance.now() + s * 1000; i = (i + 1) % p.ph.length; to = setTimeout(next, s * 1000);
  }
  function tick() {
    const now = performance.now(); $('#bCnt', v).textContent = Math.max(1, Math.ceil((phaseEnd - now) / 1000));
    const el = (now - t0) / 1000; $('#bBar', v).style.width = Math.min(100, (el / total) * 100) + '%'; $('#bLeft', v).textContent = 'остават ' + fmt(total - el);
  }
  function finish(done) {
    if (stopped) return; stopped = true; clearTimeout(to); clearInterval(iv);
    const el = t0 ? (performance.now() - t0) / 1000 : 0;
    Object.assign(bRun, { running: false }); v.classList.remove('focus');
    $('#bPh', v).textContent = done ? 'Браво' : 'Готов ли си?'; $('#bCnt', v).innerHTML = '&nbsp;';
    go.classList.remove('on'); go.setAttribute('aria-label', 'Започни');
    $('#bLeft', v).textContent = done ? 'Забележи как се чувстваш сега.' : ' '; $('#bBar', v).style.width = done ? '100%' : '0';
    if (done) { bell(528, 3.5); say(SAY.breathDone); endSession(); }
    logSession(el);
  }
  active = { kind: 'breathe', stop: () => finish(false) };
  Object.assign(bRun, { running: true, i: 0, start: performance.now(), dur: 2.4, b0: cur(), b1: 0, phases: p.ph });
  $('#bPh', v).textContent = 'Издишай всичко'; $('#bCnt', v).innerHTML = '&nbsp;';
  bell(528, 2.5, 0.15); say(SAY.breathStart);
  to = setTimeout(() => { t0 = performance.now(); next(); iv = setInterval(tick, 100); tick(); }, 2600);
}

/* =================================================================== MEDITATE */
const mSel = { type: store.get('tp.mtype', 'breaths'), dur: store.get('tp.mdur', 5), interval: true, text: true };
const C = 2 * Math.PI * 92;
function renderMeditate(v) {
  const m = MEDIT[mSel.type] || MEDIT.breaths;
  v.innerHTML = `<div class="view-in">
    <header class="head st hide-on-run"><span class="eyebrow">Медитация</span><h1>Седни удобно</h1></header>
    <button class="pill press st hide-on-run" type="button" id="mPill">${esc(m.name)} · ${mSel.dur} мин ${chevDown}</button>
    <div class="stage st">
      <div class="mring" id="mRing"><div class="breath"></div>
        <svg viewBox="0 0 200 200" aria-hidden="true"><circle class="bgc" cx="100" cy="100" r="92"/><circle class="fgc" id="mArc" cx="100" cy="100" r="92" stroke-dasharray="${C}" stroke-dashoffset="${C}"/></svg>
        <div class="mid"><b id="mTime">${fmt(mSel.dur * 60)}</b><span class="small muted" id="mState">минути</span></div></div>
      <p class="prompt" id="mPrompt">${esc(m.desc)}</p>
      <div class="fab-row">
        <button class="iconbtn press" type="button" data-tog="voice" aria-label="Глас" aria-pressed="${S.voice}">${I.voice}</button>
        ${fabHTML('mGo')}
        <button class="iconbtn press" type="button" data-tog="sound" aria-label="Камбанки" aria-pressed="${S.sound}">${I.bell}</button>
      </div>
    </div>
  </div>`;
  bindToggles(v);
  $('#mPill', v).onclick = () => openMeditSheet(v);
  $('#mGo', v).onclick = () => { if (active && active.kind === 'medit') { stopActive(); return; } stopActive(); runMedit(v); };
}
function openMeditSheet(v) {
  const html = `<span class="eyebrow">Вид</span><div class="opts">${Object.entries(MEDIT).map(([k, x]) => `<button class="opt press" type="button" data-t="${k}" aria-pressed="${k === mSel.type}"><span class="mark"></span><span class="tx"><b>${esc(x.name)}</b><span>${esc(x.desc)}</span></span></button>`).join('')}</div>
    <span class="eyebrow">Минути</span><div class="chips wrap">${[3, 5, 10, 15, 20].map(d => `<button class="chip press" type="button" data-d="${d}" aria-pressed="${d === mSel.dur}">${d}</button>`).join('')}</div>
    <div class="list">
      <label class="setrow"><div class="tx"><b>Камбанка на всеки 5 минути</b></div><input class="switch" type="checkbox" id="shInt" ${mSel.interval ? 'checked' : ''}></label>
      <label class="setrow"><div class="tx"><b>Напътствия на екрана</b></div><input class="switch" type="checkbox" id="shTxt" ${mSel.text ? 'checked' : ''}></label></div>
    <button class="btn press" type="button" id="shDone">Готово</button>`;
  openSheet(html, el => {
    $$('[data-t]', el).forEach(b => b.onclick = () => { mSel.type = b.dataset.t; store.set('tp.mtype', mSel.type); $$('[data-t]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
    $$('[data-d]', el).forEach(b => b.onclick = () => { mSel.dur = +b.dataset.d; store.set('tp.mdur', mSel.dur); $$('[data-d]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
    $('#shInt', el).onchange = e => { mSel.interval = e.target.checked; };
    $('#shTxt', el).onchange = e => { mSel.text = e.target.checked; };
    $('#shDone', el).onclick = closeSheet;
  }, () => renderMeditate(v));
}
function promptAt(type, el, total) {
  const m = MEDIT[type];
  if (type === 'body') { const n = m.seq.length; return m.seq[Math.min(n - 1, Math.floor(el / (total / n)))]; }
  if (type === 'metta') { const g = m.groups[Math.min(3, Math.floor(el / (total / 4)))]; return g[1 + (Math.floor(el / 15) % 4)]; }
  if (type === 'silence') return el < 20 ? m.prompts[0] : '';
  const k = Math.floor(el / 45); return Math.floor(el) % 45 < 25 ? m.prompts[k % m.prompts.length] : '';
}
function runMedit(v) {
  const type = mSel.type, m = MEDIT[type], total = mSel.dur * 60, arc = $('#mArc', v), go = $('#mGo', v), pr = $('#mPrompt', v);
  let t0 = performance.now(), iv, lastBell = 0, stopped = false, spoken = '', lastG = 0;
  const setPrompt = t => { if (!mSel.text) t = ''; if (pr.dataset.t === t) return; pr.dataset.t = t; pr.classList.add('fade'); setTimeout(() => { pr.textContent = t; pr.classList.remove('fade'); }, 800); };
  go.classList.add('on'); v.classList.add('focus'); $('#mRing', v).classList.add('on'); $('#mState', v).textContent = 'остават'; beginSession(); bell(432, 4, 0.25);
  const first = promptAt(type, 0, total); spoken = first;
  setTimeout(() => { if (!stopped) say(type === 'silence' ? [m.intro] : [m.intro, first]); }, 1500);
  function tick() {
    const el = (performance.now() - t0) / 1000; if (el >= total) return finish(true);
    $('#mTime', v).textContent = fmt(total - el); arc.style.strokeDashoffset = C * (1 - el / total);
    const b = Math.floor(el / 300); if (mSel.interval && b > lastBell && total - el > 30) { lastBell = b; bell(432, 3, 0.15); }
    const p = promptAt(type, el, total), gi = Math.min(3, Math.floor(el / (total / 4)));
    setPrompt(type === 'metta' && p ? 'Пожелание ' + m.groups[gi][0] + ':\n' + p : p);
    if (p && p !== spoken && el > 14) {
      spoken = p;
      if (type === 'metta' && gi !== lastG) { lastG = gi; say([METTA_SAY[gi], p]); }
      else if (type !== 'silence') say(p);
    }
  }
  function finish(done) {
    if (stopped) return; stopped = true; clearInterval(iv); const el = (performance.now() - t0) / 1000;
    go.classList.remove('on'); v.classList.remove('focus'); $('#mRing', v).classList.remove('on'); $('#mState', v).textContent = done ? 'приключи' : 'минути';
    if (done) {
      arc.style.strokeDashoffset = 0; $('#mTime', v).textContent = '00:00';
      bell(432, 4, 0.25); setTimeout(() => bell(432, 4, 0.2), 2200); setTimeout(() => bell(432, 5, 0.15), 4400);
      mSel.text = true; setPrompt('Отвори бавно очи. Раздвижи пръстите. Не бързай да ставаш.'); setTimeout(() => say(MEDIT_OUTRO), 1500);
      endSession();
    } else { arc.style.strokeDashoffset = C; $('#mTime', v).textContent = fmt(total); pr.dataset.t = ''; pr.textContent = m.desc; }
    logSession(el);
  }
  active = { kind: 'medit', stop: () => finish(false) }; iv = setInterval(tick, 250); tick();
}

/* =================================================================== sequence runner */
function runSeq(steps, h) {
  let i = -1, t0, raf, stopped = false; const T0 = performance.now();
  function go(n) { i = n; if (i >= steps.length) return end(true); t0 = performance.now(); h.onStep(steps[i], i); if (i > 0) bell(660, 1.4, 0.12); }
  function loop(now) { if (stopped) return; const el = (now - t0) / 1000; if (el >= steps[i].d) { go(i + 1); if (stopped) return; } else h.onTick(steps[i], el, i); raf = requestAnimationFrame(loop); }
  function end(done) { if (stopped) return; stopped = true; cancelAnimationFrame(raf); h.onDone(done, (performance.now() - T0) / 1000); }
  go(0); raf = requestAnimationFrame(loop);
  return { stop: () => end(false), skip: () => { if (!stopped) go(i + 1); } };
}

/* =================================================================== EYES */
const EYE_SVG = `<svg viewBox="0 0 300 200" aria-hidden="true">
  <defs><clipPath id="eyeClip"><path d="M24 100 Q150 6 276 100 Q150 194 24 100Z"/></clipPath></defs>
  <g class="open-eye"><path class="lid" d="M24 100 Q150 6 276 100 Q150 194 24 100Z"/>
    <g clip-path="url(#eyeClip)"><g class="iris" id="eIris"><circle cx="150" cy="100" r="44"/><circle class="pupil" cx="150" cy="100" r="19"/><circle class="glint" cx="137" cy="87" r="6"/></g></g></g>
  <path class="shut" d="M24 100 Q150 158 276 100"/><path class="shut" d="M80 128 l-10 16 M150 140 v18 M220 128 l10 16"/>
  <circle class="far-ring" cx="150" cy="100" r="70"/></svg>`;
const DIRS = { l: [-74, 0], r: [74, 0], u: [0, -36], d: [0, 36], ul: [-62, -30], ur: [62, -30], dl: [-62, 30], dr: [62, 30] };
function renderEyes(v) {
  v.innerHTML = `<div class="view-in">
    <header class="head st hide-on-run"><span class="eyebrow">Очи · около 3½ минути</span><h1>Гледай в стаята, не в екрана</h1>
      <p class="lede">Гласът казва накъде да гледаш, а телефонът потрепва при всяка смяна. Главата остава неподвижна, движенията са възможно най-широки.</p></header>
    <div class="eyeart st" id="eArt">${EYE_SVG}</div>
    <div class="cue st" id="eCue">&nbsp;</div>
    <p class="small muted center st" id="eSay" style="max-width:40ch;justify-self:center">${EYES.length} упражнения: мигане, посоки, кръгове, близо–далеч, поглед надалеч и палминг.</p>
    <div class="eyesteps st" id="eDots">${EYES.map(() => '<i></i>').join('')}</div>
    <div class="fab-row st">
      <button class="iconbtn press" type="button" data-tog="voice" aria-label="Глас" aria-pressed="${S.voice}">${I.voice}</button>
      ${fabHTML('eGo')}
      <button class="iconbtn press" type="button" id="eSkip" aria-label="Следващо" disabled>${I.skip}</button>
    </div>
    <div class="list st hide-on-run">
      <label class="setrow"><div class="tx"><b>Напомняне 20-20-20</b><span>Известие на всеки 20 минути от ${S.eyesFrom}:00 до ${S.eyesTo}:00</span></div><input class="switch" type="checkbox" id="eRem" ${S.eyes ? 'checked' : ''}></label>
    </div>
  </div>`;
  bindToggles(v);
  $('#eGo', v).onclick = () => { if (active && active.kind === 'eyes') { stopActive(); return; } stopActive(); runEyes(v, 0, false); };
  $('#eSkip', v).onclick = () => active && active.skip && active.skip();
  $('#eRem', v).onchange = async e => { S.eyes = e.target.checked; saveS(); const ok = await syncReminders(); if (!ok && S.eyes) { S.eyes = false; saveS(); e.target.checked = false; toast('Разреши известията в настройките на телефона'); } else toast(S.eyes ? 'Ще ти напомням за очите' : 'Напомнянето е изключено'); };
}
async function runEyes(v, start, single) {
  const list = single ? [EYES[start]] : EYES, art = $('#eArt', v), iris = $('#eIris', v), cue = $('#eCue', v), dots = $$('#eDots i', v), go = $('#eGo', v);
  let stopped = false, rafId = 0, skipFn = null; const timers = []; const T0 = performance.now();
  const wait = ms => new Promise(r => timers.push(setTimeout(r, ms)));
  const setDir = dir => {
    cancelAnimationFrame(rafId); art.classList.remove('blink', 'closed', 'far');
    if (dir === 'blink' || dir === 'closed' || dir === 'far') art.classList.add(dir);
    if (dir === 'cw' || dir === 'ccw') {
      const sg = dir === 'cw' ? 1 : -1, t0 = performance.now();
      const loop = now => { const a = -Math.PI / 2 + (sg * (now - t0) / 1000) * (2 * Math.PI / 5); iris.style.transition = 'none'; iris.style.transform = `translate(${Math.cos(a) * 64}px,${Math.sin(a) * 32}px)`; rafId = requestAnimationFrame(loop); };
      rafId = requestAnimationFrame(loop); return;
    }
    const [x, y] = DIRS[dir] || [0, 0]; iris.style.transition = ''; iris.style.transform = `translate(${x}px,${y}px)${dir === 'near' ? ' scale(1.18)' : dir === 'far' ? ' scale(.86)' : ''}`;
  };
  const cueText = t => { cue.textContent = t || ' '; cue.classList.remove('pop'); void cue.offsetWidth; cue.classList.add('pop'); };
  go.classList.add('on'); v.classList.add('focus'); $('#eSkip', v).disabled = single; beginSession();
  const finish = done => {
    if (stopped) return; stopped = true; timers.forEach(clearTimeout); cancelAnimationFrame(rafId); skipFn && skipFn();
    go.classList.remove('on'); v.classList.remove('focus'); $('#eSkip', v).disabled = true; setDir(null); dots.forEach(d => d.classList.remove('on', 'done'));
    cueText(done ? 'Готово' : ''); $('#eSay', v).textContent = done ? 'Премигай няколко пъти и се върни към работа.' : `${EYES.length} упражнения: мигане, посоки, кръгове, близо–далеч, поглед надалеч и палминг.`;
    if (done) { bell(528, 3); say(SAY.eyesDone); endSession(); }
    logSession((performance.now() - T0) / 1000);
  };
  active = { kind: 'eyes', stop: () => finish(false), skip: () => skipFn && skipFn() };
  for (let k = 0; k < list.length && !stopped; k++) {
    const s = list[k], gi = single ? start : k;
    dots.forEach((d, j) => { d.classList.toggle('on', j === gi); d.classList.toggle('done', j < gi); });
    if (k > 0) bell(660, 1.4, 0.12);
    setDir(null); cueText(s.n); $('#eSay', v).textContent = s.say;
    const intro = S.voice ? Promise.all([say([s.n + '.', s.say]), wait(2500)]) : wait(4500);
    await Promise.race([intro, new Promise(r => { skipFn = r; })]);
    if (stopped) break;
    const c0 = s.cues[0][0];
    await new Promise(res => {
      skipFn = res;
      s.cues.forEach(c => timers.push(setTimeout(() => {
        if (stopped) return; setDir(c[1]); cueHaptic();
        if (c[2]) { cueText(c[2]); say(c[2]); }
      }, (c[0] - c0) * 1000)));
      timers.push(setTimeout(res, (s.d - c0) * 1000));
    });
    timers.forEach(clearTimeout); timers.length = 0; hush();
  }
  if (!stopped) finish(true);
}

/* =================================================================== MORE */
function renderMore(v) {
  const rows = [
    ['stretch', 'Разтягане на бюрото', '10 движения · 4½ минути', I.stretch],
    ['ground', 'Заземяване 5-4-3-2-1', 'При тревожност', I.ground],
    ['journal', 'Дневник', 'Три добри неща и настроение', I.journal],
    ['settings', 'Настройки', 'Глас, вибрация, напомняния, обновления', I.gear],
  ];
  v.innerHTML = `<div class="view-in">
    <header class="head st"><span class="eyebrow">Още</span><h1>Малки грижи</h1></header>
    <div class="list st">${rows.map(([k, t, s, ic]) => `<button class="rowbtn press" type="button" data-sub="${k}"><span class="ic">${ic}</span><span class="tx"><b>${t}</b><span>${s}</span></span>${I.chev.replace('<svg', '<svg class="chev"')}</button>`).join('')}</div>
    <p class="small muted center st">Тиха пауза · версия ${NATIVE_VERSION}.${WEB_VERSION}</p>
  </div>`;
  $$('[data-sub]', v).forEach(b => b.onclick = () => openSub(b.dataset.sub));
}

/* =================================================================== STRETCH */
function renderStretch(el) {
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Разтягане на бюрото</span><h1>Врат, рамене, гръб</h1><p class="lede">Бавно и без болка. Камбанката отбелязва смяната.</p></header>
    <div class="scard st"><span class="eyebrow" id="sNo">10 движения · около 4½ минути</span><div class="name" id="sName">Готов за пауза?</div>
      <p class="muted" id="sHow">Седни в предната част на стола, стъпалата на пода.</p><div class="clock" id="sClock">—</div>
      <div class="progress" style="width:100%"><i id="sBar"></i></div>
      <div class="fab-row" style="justify-content:flex-start">
        <button class="fab press" type="button" id="sGo" aria-label="Започни">${I.play.replace('<svg', '<svg class="i-play"')}${I.stop.replace('<svg', '<svg class="i-stop"')}</button>
        <button class="iconbtn press" type="button" id="sSkip" aria-label="Следващо" disabled>${I.skip}</button>
        <button class="iconbtn press" type="button" data-tog="voice" aria-label="Глас" aria-pressed="${S.voice}">${I.voice}</button></div></div>
    <ul class="steps st" id="sList"></ul></div>`;
  const drawList = cur => { $('#sList', el).innerHTML = STRETCH.map((s, i) => `<li class="${i === cur ? 'on' : i < cur ? 'done' : ''}"><span>${s.n}</span><span class="num">${s.d} с</span></li>`).join(''); };
  drawList(-1); bindToggles(el);
  $('#sSkip', el).onclick = () => active && active.skip && active.skip();
  $('#sGo', el).onclick = () => {
    if (active && active.kind === 'stretch') { stopActive(); return; } stopActive();
    const go = $('#sGo', el); go.classList.add('on'); $('#sSkip', el).disabled = false; beginSession();
    const swap = n => { n.classList.remove('swap'); void n.offsetWidth; n.classList.add('swap'); };
    const seq = runSeq(STRETCH, {
      onStep(s, i) { $('#sNo', el).textContent = `Движение ${i + 1} от ${STRETCH.length}`; $('#sName', el).textContent = s.n; $('#sHow', el).textContent = s.how; swap($('#sName', el)); swap($('#sHow', el)); drawList(i); say([s.n + '.', s.how]); },
      onTick(s, t) { $('#sClock', el).textContent = Math.ceil(s.d - t); $('#sBar', el).style.width = (t / s.d) * 100 + '%'; },
      onDone(done, sec) {
        go.classList.remove('on'); $('#sSkip', el).disabled = true; $('#sClock', el).textContent = '—'; $('#sBar', el).style.width = '0';
        $('#sName', el).textContent = done ? 'Готово' : 'Готов за пауза?'; $('#sHow', el).textContent = done ? 'Изпий чаша вода и се върни към работа.' : 'Седни в предната част на стола, стъпалата на пода.';
        drawList(done ? STRETCH.length : -1); if (done) { bell(528, 3); say(SAY.stretchDone); endSession(); } logSession(sec);
      },
    });
    active = { kind: 'stretch', stop: seq.stop, skip: seq.skip };
  };
}

/* =================================================================== GROUND */
let gStep = 0, gT0 = 0;
function renderGround(el) {
  const body = () => {
    if (gStep >= GROUND.length) {
      if (gT0) logSession((performance.now() - gT0) / 1000); gT0 = 0; bell(528, 3); say(SAY.groundDone);
      return `<div class="gnum st">✓</div><h1 class="st">Тук си.</h1><p class="lede st">Направи още едно бавно издишване. Ако тревогата е още силна, опитай физиологичната въздишка.</p>
        <div class="fab-row st" style="justify-content:flex-start"><button class="btn press" type="button" id="gBreath">Към дишането</button><button class="btn ghost press" type="button" id="gAgain">Отначало</button></div>`;
    }
    const [n, what, hint] = GROUND[gStep];
    return `<span class="eyebrow st">Стъпка ${gStep + 1} от 5</span><div class="gnum st">${n}</div><h1 class="st">${what}</h1><p class="lede st">${hint}</p>
      <div class="taps st">${Array.from({ length: n }, (_, i) => `<button type="button" aria-label="Забелязах ${i + 1}">${i + 1}</button>`).join('')}</div>
      <div class="st"><button class="btn press" type="button" id="gNext">${gStep < 4 ? 'Напред' : 'Готово'}</button></div>`;
  };
  const draw = () => {
    el.innerHTML = `<div class="view-in">${backBtn()}<header class="head"><span class="eyebrow">Заземяване 5-4-3-2-1</span></header>${body()}</div>`;
    stagger(el); enter(el);
    if (gStep < GROUND.length) {
      if (gT0) say([GROUND_SAY[gStep], GROUND[gStep][2]]);
      $$('.taps button', el).forEach(b => b.onclick = () => {
        if (!gT0) gT0 = performance.now(); b.classList.toggle('hit'); tone(520 + gStep * 60, 0.4, 0.05); tapHaptic();
        if ($$('.taps button', el).every(x => x.classList.contains('hit'))) setTimeout(() => { gStep++; draw(); }, 450);
      });
      $('#gNext', el).onclick = () => { if (!gT0) gT0 = performance.now(); gStep++; draw(); };
    } else {
      $('#gAgain', el).onclick = () => { gStep = 0; draw(); };
      $('#gBreath', el).onclick = () => { bSel.pat = 'sigh'; bSel.dur = 1; closeSub(true); goTab('breathe'); };
    }
  };
  gStep = 0; gT0 = 0; draw();
}

/* =================================================================== JOURNAL */
function renderJournal(el) {
  let mood = null;
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Дневник</span><h1>Три добри неща</h1><p class="lede">Записите остават само на този телефон.</p></header>
    <form class="view-in st" id="jForm" style="gap:18px">
      <div class="field"><span class="lbl">Как се чувстваш?</span><div class="moods" id="jMood">${MOODS.map((m, i) => `<button class="press" type="button" data-m="${i}" aria-pressed="false"><i style="background:${m[1]}"></i>${m[0]}</button>`).join('')}</div></div>
      <div class="field"><label for="j1">Благодарен съм за…</label>
        <input class="inp" id="j1" placeholder="разходката по обяд"><input class="inp" id="j2" placeholder="разговор с приятел"><input class="inp" id="j3" placeholder="топлия чай"></div>
      <div class="field"><label for="j4">Едно мило нещо за себе си утре</label><textarea class="inp" id="j4" placeholder="ще си легна до 23:00"></textarea></div>
      <button class="btn press" type="submit">Запази</button>
    </form>
    <div class="view-in st" id="jList" style="gap:10px"></div></div>`;
  $$('[data-m]', el).forEach(b => b.onclick = () => { mood = +b.dataset.m; $$('[data-m]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
  const drawList = () => {
    const list = store.get('tp.journal', []);
    $('#jList', el).innerHTML = list.length ? '<h3>Предишни записи</h3>' + list.slice(0, 30).map((e, i) => `<article class="entry"><header><span>${esc(new Date(e.t).toLocaleDateString('bg-BG', { weekday: 'short', day: 'numeric', month: 'long' }))}${e.m != null ? ' · ' + MOODS[e.m][0] : ''}</span><button class="linkbtn" type="button" data-del="${i}">Изтрий</button></header>${e.g.length ? '<ul>' + e.g.map(x => `<li>${esc(x)}</li>`).join('') + '</ul>' : ''}${e.k ? `<p class="small muted">Утре: ${esc(e.k)}</p>` : ''}</article>`).join('') : '<p class="small muted center">Тук ще се появят записите ти.</p>';
    $$('[data-del]', el).forEach(b => b.onclick = () => {
      if (b.dataset.sure) { const l = store.get('tp.journal', []); l.splice(+b.dataset.del, 1); store.set('tp.journal', l); drawList(); }
      else { b.dataset.sure = '1'; b.textContent = 'Натисни пак, за да изтриеш'; }
    });
  };
  drawList();
  $('#jForm', el).addEventListener('submit', e => {
    e.preventDefault();
    const g = ['#j1', '#j2', '#j3'].map(s => $(s, el).value.trim()).filter(Boolean), k = $('#j4', el).value.trim();
    if (!g.length && !k && mood == null) { toast('Напиши поне едно нещо или избери настроение'); return; }
    const l = store.get('tp.journal', []); l.unshift({ t: Date.now(), m: mood, g, k }); store.set('tp.journal', l);
    ['#j1', '#j2', '#j3', '#j4'].forEach(s => { $(s, el).value = ''; }); mood = null; $$('[data-m]', el).forEach(x => x.setAttribute('aria-pressed', 'false'));
    drawList(); logSession(60); toast('Записано'); document.activeElement && document.activeElement.blur();
  });
}

/* =================================================================== SETTINGS */
function updText() {
  switch (upd.state) {
    case 'checking': return ['<span class="spin"></span> Проверявам…', ''];
    case 'downloading': return [`Свалям обновлението… ${Math.round(upd.progress)}%`, ''];
    case 'ready': return [`Версия ${upd.remote.native}.${upd.remote.web} е готова`, 'Приложи сега'];
    case 'apk': return [`Нова версия ${upd.remote.native}.${upd.remote.web} изисква нов APK`, 'Изтегли'];
    case 'latest': return ['Имаш най-новата версия', ''];
    case 'error': return ['Не успях да проверя: ' + esc(upd.error), ''];
    case 'web': return ['Обновленията работят само в приложението', ''];
    default: return ['', ''];
  }
}
let miniCanvases = [];
function renderSettings(el) {
  miniCanvases.forEach(c => { recolorFns.delete(c.recolor); c.destroy(); }); miniCanvases = [];
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Настройки</span><h1>По твой вкус</h1></header>
    <div class="sect st"><span class="eyebrow">Цветове</span><div class="palgrid">${PALETTES.map(p => `<button class="palopt press" type="button" data-pal="${p.id}" aria-pressed="${S.palette === p.id}">
      <span class="pv" style="background:linear-gradient(135deg,${p.sw[0]} 0 60%,${p.sw[2]} 60% 100%)">${p.sw.slice(1).map(c => `<i style="background:${c}"></i>`).join('')}</span><b>${p.name}</b><span>${p.desc}</span></button>`).join('')}</div></div>
    <div class="sect st"><span class="eyebrow">Анимация за дишане</span><div class="animgrid">${ANIMS.map(a => `<button class="animopt press" type="button" data-anim="${a.id}" aria-pressed="${S.anim === a.id}"><canvas data-cv="${a.id}"></canvas><b>${a.name}</b><span>${a.desc}</span></button>`).join('')}</div></div>
    <div class="sect st"><span class="eyebrow">Глас</span>
      <div class="list"><label class="setrow"><div class="tx"><b>Гласово водене</b><span>Глас при дишане, медитация, очи и разтягане</span></div><input class="switch" type="checkbox" data-set="voice" ${S.voice ? 'checked' : ''}></label></div>
      <div class="opts" id="vList"></div>
      <div class="list" id="ttsRow" hidden><div class="setrow"><div class="tx"><b>Няма български глас на телефона</b><span class="warn">Изтегли „Български“ в Google Синтез на реч</span></div><button class="btn soft sm press" type="button" id="vInst">Отвори</button></div></div>
    </div>
    <div class="sect st"><span class="eyebrow">Звук и вибрация</span><div class="list">
      <label class="setrow"><div class="tx"><b>Камбанки и тонове</b><span>В началото, в края и при смяна на фазата</span></div><input class="switch" type="checkbox" data-set="sound" ${S.sound ? 'checked' : ''}></label>
      <label class="setrow"><div class="tx"><b>Вибрация</b><span>При дишане и при всяка смяна в упражненията за очите</span></div><input class="switch" type="checkbox" data-set="vib" ${S.vib ? 'checked' : ''}></label>
      <label class="setrow"><div class="tx"><b>Леко потрепване при докосване</b></div><input class="switch" type="checkbox" data-set="tap" ${S.tap ? 'checked' : ''}></label>
      <div class="setrow"><div class="tx"><b>Пробвай вибрацията</b></div><button class="btn soft sm press" type="button" id="vibTest">${I.vib}Пробвай</button></div>
    </div></div>
    <div class="sect st"><span class="eyebrow">Напомняния</span><div class="list">
      <label class="setrow"><div class="tx"><b>Всеки ден</b><span>Покана за кратка пауза</span></div><input class="switch" type="checkbox" data-set="daily" ${S.daily ? 'checked' : ''}></label>
      <div class="setrow"><div class="tx"><b>Час</b></div><input class="time" type="time" id="dAt" value="${S.dailyAt}"></div>
      <label class="setrow"><div class="tx"><b>Очи 20-20-20</b><span>На всеки 20 минути в работно време</span></div><input class="switch" type="checkbox" data-set="eyes" ${S.eyes ? 'checked' : ''}></label>
      <div class="setrow"><div class="tx"><b>Работно време</b></div><input class="time" type="number" id="eF" min="5" max="22" value="${S.eyesFrom}" style="width:64px"> – <input class="time" type="number" id="eT" min="6" max="23" value="${S.eyesTo}" style="width:64px"></div>
    </div></div>
    <div class="sect st"><span class="eyebrow">Обновления</span><div class="list">
      <div class="upd"><div style="display:flex;justify-content:space-between;gap:10px;align-items:center"><div class="tx" style="display:grid;gap:2px"><b>Версия ${NATIVE_VERSION}.${WEB_VERSION}</b><span class="small muted" id="uSt"></span></div>
        <button class="btn sm press" type="button" id="uBtn">${I.update}Провери</button></div><div class="bar" id="uBar" hidden><i></i></div></div>
      <label class="setrow"><div class="tx"><b>Проверявай автоматично</b><span>При всяко отваряне. Малките обновления се свалят сами.</span></div><input class="switch" type="checkbox" data-set="autoUpd" ${S.autoUpd ? 'checked' : ''}></label>
      <div class="setrow"><div class="tx"><b>Всички издания</b><span>github.com/ivo831012/tiha-pauza</span></div><button class="btn ghost sm press" type="button" id="uRel">Отвори</button></div>
    </div></div>
  </div>`;
  $$('[data-pal]', el).forEach(b => b.onclick = () => { S.palette = b.dataset.pal; saveS(); applyPalette(); $$('[data-pal]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
  $$('[data-cv]', el).forEach(cv => { const id = cv.dataset.cv, c = createBreathCanvas(cv, demoState, () => id); miniCanvases.push(c); recolorFns.add(c.recolor); });
  $$('[data-anim]', el).forEach(b => b.onclick = () => { S.anim = b.dataset.anim; saveS(); $$('[data-anim]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
  const drawVoices = () => {
    $('#vList', el).innerHTML = voices.list.map(vo => `<div class="opt" role="radio" aria-checked="${S.voiceId === vo.id}" aria-pressed="${S.voiceId === vo.id}" data-vid="${vo.id}" tabindex="0"><span class="mark"></span><span class="tx"><b>${esc(vo.name)}</b><span>${esc(vo.desc || '')}</span></span><button class="btn soft sm press" type="button" data-hear="${vo.id}">${I.voice}Чуй</button></div>`).join('')
      + (voices.list.length < 2 ? '<p class="small muted">Записаните гласове ще се появят тук с обновление.</p>' : '');
    $$('[data-vid]', el).forEach(o => o.onclick = e => { if (e.target.closest('[data-hear]')) return; S.voiceId = o.dataset.vid; saveS(); drawVoices(); });
    $$('[data-hear]', el).forEach(b => b.onclick = () => say(SAY.test, { force: true, voiceId: b.dataset.hear }));
    $('#ttsRow', el).hidden = !(S.voiceId === 'phone' && tts.ok === false && isNative);
  };
  drawVoices(); checkTTS().then(drawVoices);
  $('#vInst', el).onclick = installTTS;
  $$('[data-set]', el).forEach(i => i.onchange = async () => {
    const k = i.dataset.set; S[k] = i.checked; saveS();
    if (k === 'voice' && !S.voice) hush();
    if (k === 'vib' && S.vib) breathHaptic('in');
    if (k === 'daily' || k === 'eyes') { const ok = await syncReminders(); if (!ok && S[k]) { S[k] = false; saveS(); i.checked = false; toast('Разреши известията в настройките на телефона'); } }
  });
  $('#dAt', el).onchange = e => { S.dailyAt = e.target.value || '08:30'; saveS(); syncReminders(); };
  $('#eF', el).onchange = $('#eT', el).onchange = () => {
    const f = Math.min(22, Math.max(5, +$('#eF', el).value || 9)), t = Math.min(23, Math.max(f + 1, +$('#eT', el).value || 18));
    S.eyesFrom = f; S.eyesTo = t; $('#eF', el).value = f; $('#eT', el).value = t; saveS(); syncReminders();
  };
  $('#vibTest', el).onclick = testVibration;
  $('#uRel', el).onclick = openReleases;
  const drawUpd = () => {
    const [t, act] = updText(); $('#uSt', el).innerHTML = t || 'Натисни „Провери“';
    const btn = $('#uBtn', el);
    btn.disabled = upd.state === 'checking' || upd.state === 'downloading';
    btn.innerHTML = act ? act : I.update + 'Провери';
    btn.onclick = upd.state === 'ready' ? applyUpdate : upd.state === 'apk' ? openApkDownload : () => checkUpdate();
    const bar = $('#uBar', el); bar.hidden = upd.state !== 'downloading'; bar.firstElementChild.style.width = upd.progress + '%';
  };
  drawUpd(); settingsUpd = drawUpd;
}
let settingsUpd = null;
onUpd(() => {
  if (settingsUpd && subs.settings && subs.settings.classList.contains('open')) settingsUpd();
  if (upd.state === 'ready' && upd.auto) toast('Има нова версия', 'Обнови', applyUpdate, 9000);
  if (upd.state === 'apk' && upd.auto) toast('Нова версия изисква нов APK', 'Изтегли', openApkDownload, 9000);
});

/* ---------- registries & boot ---------- */
const RENDER = { today: renderToday, breathe: renderBreathe, meditate: renderMeditate, eyes: renderEyes, more: renderMore };
const SUBR = { stretch: renderStretch, ground: renderGround, journal: renderJournal, settings: renderSettings };

goTab('today');
appReady();
loadVoices().then(() => saveS());
checkTTS();
syncReminders();
onReminderTap(kind => { if (kind === 'eyes') { goTab('eyes'); setTimeout(() => runEyes(views.eyes, EYES.findIndex(e => e.id === 'far'), true), 400); } else goTab('breathe'); });
async function autoCheck() { if (S.autoUpd && isNative && !active) { upd.auto = true; await checkUpdate(); upd.auto = false; } }
setTimeout(autoCheck, 2500);
onResume(() => { if (tab === 'today' && !sub) RENDER.today(views.today); });
document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible' && active) awake(true); });
