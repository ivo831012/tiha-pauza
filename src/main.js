import { PATTERNS, PHASE, MEDIT, MEDIT_OUTRO, EYES, STRETCH, GROUND, GROUND_SAY, METTA_SAY, SAY, MOODS, TIPS, WH, PMR_INTRO, PMR_RELAX, PMR, PMR_DONE, SLEEP, WALK, COLD, FOCUS, BOLT_LEVELS, PROGRAM, REVIEW_Q } from './content.js';
import {
  isNative, WEB_VERSION, NATIVE_VERSION, store, S, saveS, ac, bell, tone, tapHaptic, breathHaptic, cueHaptic, testVibration,
  awake, syncReminders, onReminderTap, onBack, minimize, onResume, exitApp, notifyAt, cancelNotify, ROUTINE_KINDS, bgStart, bgStop, onBgStop,
  upd, onUpd, appReady, checkUpdate, applyUpdate, openApkDownload, openReleases,
} from './native.js';
import { say, hush, voices, loadVoices, tts, checkTTS, installTTS, PHONE, loadPhoneVoices, phoneVoiceLabel, englishLabel } from './voice.js';
import { ANIMS, createBreathCanvas, demoState } from './anim.js';
import { SOUNDS, amb, playAmbient, stopAmbient, setAmbientVolume, ambientTimer, keepAlive } from './ambient.js';
import { INFO } from './info.js';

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
  lungs: P('<path d="M12 4v8"/><path d="M12 10c-1.5 1-3 1.5-3 1.5V7.5C9 6 7.5 5 6 6.5S3 13 3 16.5 5 20 7 19.5 9 17 9 15.5"/><path d="M12 10c1.5 1 3 1.5 3 1.5V7.5C15 6 16.5 5 18 6.5S21 13 21 16.5 19 20 17 19.5 15 17 15 15.5"/>'),
  snow: P('<path d="M12 2v20M4 6.5l16 11M4 17.5l16-11"/><path d="M9 3.5l3 2 3-2M9 20.5l3-2 3 2"/>'),
  timer: P('<circle cx="12" cy="13" r="8"/><path d="M12 9v4l2.5 2.5M9.5 2.5h5"/>'),
  calendar: P('<rect x="3.5" y="5" width="17" height="15" rx="2.5"/><path d="M3.5 10h17M8 3v4M16 3v4"/>'),
  walk: P('<circle cx="13" cy="4.5" r="1.8"/><path d="M9 21l2.5-6.5L14 17v4M11.5 14.5L12.5 9l-3 1.5L8 13.5M12.5 9l2.5 2.5 3 1"/>'),
  music: P('<path d="M9 18V5.5l11-2V16"/><circle cx="6.5" cy="18" r="2.5"/><circle cx="17.5" cy="16" r="2.5"/>'),
  hand: P('<path d="M7 11V5.5a1.5 1.5 0 0 1 3 0V10M10 10V4a1.5 1.5 0 0 1 3 0v6M13 10V5a1.5 1.5 0 0 1 3 0v6M16 11V8a1.5 1.5 0 0 1 3 0v6c0 4-3 7-7 7s-6-2-7.5-5L3 13a1.5 1.5 0 0 1 2.5-1.5L7 13"/>'),
  info: P('<circle cx="12" cy="12" r="9"/><path d="M12 11v5.5M12 7.6v.2"/>'),
  grid: P('<rect x="3.5" y="3.5" width="17" height="17" rx="2.5"/><path d="M9.2 3.5v17M14.8 3.5v17M3.5 9.2h17M3.5 14.8h17"/>'),
  brain: P('<path d="M9 4.5a3 3 0 0 0-3 3 3 3 0 0 0-2 5.2A3 3 0 0 0 6.5 18 2.5 2.5 0 0 0 11.5 19V5.5A1.5 1.5 0 0 0 9 4.5z"/><path d="M15 4.5a3 3 0 0 1 3 3 3 3 0 0 1 2 5.2 3 3 0 0 1-2.5 5.3 2.5 2.5 0 0 1-5 1V5.5A1.5 1.5 0 0 1 15 4.5z"/>'),
  target: P('<circle cx="12" cy="12" r="8.5"/><circle cx="12" cy="12" r="4.5"/><circle cx="12" cy="12" r="1" fill="currentColor"/>'),
  palette: P('<path d="M12 3.5a8.5 8.5 0 1 0 0 17c1.2 0 1.8-.9 1.4-1.9-.5-1.2.3-2.6 1.6-2.6H17a3.5 3.5 0 0 0 3.5-3.5c0-5-3.8-9-8.5-9z"/><circle cx="7.5" cy="11" r="1.2"/><circle cx="10.5" cy="7.2" r="1.2"/><circle cx="15" cy="7.8" r="1.2"/>'),
  cards: P('<rect x="3.5" y="6" width="10" height="14" rx="2"/><path d="M9 4.5 17.6 3a2 2 0 0 1 2.3 1.6l2 11.4"/>'),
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
  { id: 'auto', name: 'Автоматично', desc: 'Следва светлата или тъмната тема на телефона', sw: ['#F2EDE3', '#4F6B54', '#191B17', '#9DB59F'] },
  { id: 'mist', name: 'Утринна мъгла', desc: 'Кремава хартия, градински чай', sw: ['#F2EDE3', '#FAF7F0', '#4F6B54', '#B8925A'] },
  { id: 'night', name: 'Нощна мъгла', desc: 'Тъмна хартия за вечерта', sw: ['#191B17', '#22251F', '#9DB59F', '#D4B47C'] },
];
// Старите палитри от преди „Хартия и мъгла“: светлата става Утринна мъгла, тъмните — Нощна.
const OLD_PAL = { peach: 'mist', honey: 'night', indigo: 'night', sky: 'night' };
const recolorFns = new Set();
function applyPalette() {
  if (S.theme) delete S.theme;
  if (OLD_PAL[S.palette]) { S.palette = OLD_PAL[S.palette]; saveS(); }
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
function stopActive() { if (active) { const a = active; active = null; a.stop(); } hush(); awake(false); bgStop(); keepAlive(false); document.body.classList.remove('running'); }
const KIND_LABEL = { breathe: 'Дишане', medit: 'Медитация', eyes: 'Упражнения за очите', stretch: 'Разтягане', pmr: 'Мускулна релаксация', sleep: 'Заспиване', cold: 'Студен душ', walk: 'Медитация при ходене' };
function beginSession(kind) {
  ac(); awake(true); document.body.classList.add('running');
  if (isNative) { keepAlive(true); bgStart('Тиха пауза · ' + (KIND_LABEL[kind] || 'практика'), 'Продължава и при заключен екран'); }
}
function endSession(kind) { active = null; awake(false); bgStop(); keepAlive(false); document.body.classList.remove('running'); if (kind) afterSession(kind); }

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
  if (k === 'brain' && subs.brain) subs.brain._game = null;
  let el = subs[k]; if (!el) { el = document.createElement('section'); el.className = 'sub'; $('#subs').appendChild(el); subs[k] = el; }
  SUBR[k](el); stagger(el); el.scrollTop = 0; sub = k;
  requestAnimationFrame(() => { el.classList.add('open'); enter(el); });
  tabbar.classList.add('away');
}
function closeSub(instant) {
  if (!sub) return; stopActive(); if (brainCleanup) { brainCleanup(); brainCleanup = null; } const el = subs[sub]; sub = null;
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
  const QK = { sigh: 'дишане', eyes: 'очи', stretch: 'тяло', medit: 'ум', ground: 'сетива', sleep: '4-7-8' };
  const tmin = td ? Math.round(td.s / 60) : 0;
  // Празно състояние: вместо три нули — една спокойна покана.
  const ledger = total
    ? `<div class="stats"><div class="stat"><b>${tmin}</b><span>мин днес</span></div><div class="stat"><b>${streak}</b><span>${streak === 1 ? 'ден подред' : 'поредни дни'}</span></div><div class="stat"><b>${total}</b><span>сесии общо</span></div></div>`
    : `<div class="empty">${I.wave}<p><b>Още няма паузи.</b> Тук ще се трупат минутите ти. Започни с „Напрегнат съм“ — отнема една минута.</p></div>`;
  v.innerHTML = `<div class="view-in">
    <header class="head st"><span class="eyebrow">${esc(now.toLocaleDateString('bg-BG', { weekday: 'long', day: 'numeric', month: 'long' }))}</span><h1>${greet}</h1>
      <p class="today-q">Как се чувстваш точно сега?</p></header>
    <div class="feel st" role="list">${QUICK.map(([k, t, s, ic]) => `<button class="feel-row press" type="button" role="listitem" data-q="${k}"><span class="ic">${ic}</span><span><b>${t}</b><span class="k">${QK[k] || ''}</span></span><span class="dur">${s.split(' · ')[0]}</span>${I.chev.replace('<svg', '<svg class="go"')}</button>`).join('')}</div>
    ${todayExtras()}
    <section class="sec st"><div class="sec-h"><h2>Седмицата</h2><span>минути на ден</span></div>
      ${ledger}
      <div class="week${total ? '' : ' flat'}" aria-label="Минути през последните 7 дни">${days.map((x, i) => `<div><i class="${mins[i] ? '' : 'zero'} ${i === 6 ? 'today' : ''}" style="height:${Math.max(8, (mins[i] / max) * 64)}px;animation-delay:${i * 60}ms"></i><span class="${i === 6 ? 't' : ''}">${i === 6 ? 'днес' : esc(x.toLocaleDateString('bg-BG', { weekday: 'short' }))}</span></div>`).join('')}</div></section>
    <blockquote class="tip st" style="margin:0"><span class="eyebrow">Идея за деня</span><p>${esc(TIPS[doy % TIPS.length])}</p></blockquote>
  </div>`;
  const pg = $('#tdProg', v); if (pg) pg.onclick = () => { const p = PROGRAM.find(x => !store.get('tp.prog', {})[x.d]); if (p) startProgramDay(p); else openSub('program'); };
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
const bSel = { pat: store.get('tp.bpat', 'box'), dur: store.get('tp.bdur', 3), sleepAfter: store.get('tp.bsleep', false) };
const B_DURS = [[1, '1 мин'], ['c4', '4 цикъла'], [3, '3 мин'], [5, '5 мин'], [10, '10 мин']];
const durLabel = d => (bSel.pat === 'wimhof' ? `${whSel.rounds} рунда × ${whSel.breaths}` : d === 'c4' ? '4 цикъла' : d + ' мин');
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
    <button class="pill press st hide-on-run" type="button" id="bPill">${esc(p.name)} · ${durLabel(bSel.dur)}${bSel.sleepAfter ? ' · после сън' : ''} ${chevDown}</button>
    <div class="st hide-on-run" style="margin-top:-14px">${infoLink(p.id)}</div>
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
      <p class="small muted center hide-on-run" style="max-width:40ch">${esc(p.desc)}${p.special && store.get('tp.whbest', 0) ? `<br>Най-дълга задръжка: <b>${fmt(store.get('tp.whbest', 0))}</b>` : ''}</p>
    </div>
    <p class="note st hide-on-run">Ако ти се завие свят, върни се към нормално дишане. При бременност, високо кръвно или сърдечни проблеми избягвай дългите задържания.</p>
  </div>`;
  mountCanvas($('#bCv', v));
  bindToggles(v);
  $('#bPill', v).onclick = () => openBreathSheet(v);
  $('#bGo', v).onclick = () => { if (active && active.kind === 'breathe') { stopActive(); return; } stopActive(); withMood('breathe', () => (p.special ? runWimHof(v) : runBreath(v))); };
}
function openBreathSheet(v) {
  const draw = () => `<span class="eyebrow">Техника</span><div class="opts">${PATTERNS.map(x => `<button class="opt press" type="button" data-p="${x.id}" aria-pressed="${x.id === bSel.pat}"><span class="mark"></span><span class="tx"><b>${esc(x.name)}</b><span>${esc(x.tag)}</span></span><span class="rh">${x.ph.map(y => String(y[1]).replace('.', ',')).join(' · ')}</span></button>`).join('')}</div>
    ${bSel.pat === 'wimhof' ? `<span class="eyebrow">Рундове</span><div class="chips wrap">${[2, 3, 4].map(r => `<button class="chip press" type="button" data-wr="${r}" aria-pressed="${r === whSel.rounds}">${r}</button>`).join('')}</div>
    <span class="eyebrow">Вдишвания в рунд</span><div class="chips wrap">${[20, 30, 40].map(r => `<button class="chip press" type="button" data-wb="${r}" aria-pressed="${r === whSel.breaths}">${r}</button>`).join('')}</div>`
    : `<span class="eyebrow">Продължителност</span><div class="chips wrap">${B_DURS.filter(d => d[0] !== 'c4' || bSel.pat === '478').map(d => `<button class="chip press" type="button" data-d="${d[0]}" aria-pressed="${d[0] === bSel.dur}">${d[1]}</button>`).join('')}</div>`}
    <div class="list"><label class="setrow"><div class="tx"><b>После: заспиване</b><span>Гласът отпуска тялото, екранът изгасва, приложението се затваря</span></div><input class="switch" type="checkbox" id="shSleep" ${bSel.sleepAfter ? 'checked' : ''}></label></div>
    <button class="btn press" type="button" id="shDone">Готово</button>`;
  const bind = el => {
    const ss = $('#shSleep', el); if (ss) ss.onchange = e => { bSel.sleepAfter = e.target.checked; store.set('tp.bsleep', bSel.sleepAfter); };
    $$('[data-p]', el).forEach(b => b.onclick = () => { bSel.pat = b.dataset.p; if (bSel.dur === 'c4' && bSel.pat !== '478') bSel.dur = 3; store.set('tp.bpat', bSel.pat); $('.sheet-in', el).innerHTML = draw(); bind(el); });
    $$('[data-d]', el).forEach(b => b.onclick = () => { bSel.dur = b.dataset.d === 'c4' ? 'c4' : +b.dataset.d; store.set('tp.bdur', bSel.dur); $$('[data-d]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
    $$('[data-wr]', el).forEach(b => b.onclick = () => { whSel.rounds = +b.dataset.wr; store.set('tp.whr', whSel.rounds); $$('[data-wr]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
    $$('[data-wb]', el).forEach(b => b.onclick = () => { whSel.breaths = +b.dataset.wb; store.set('tp.whb', whSel.breaths); $$('[data-wb]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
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
  go.classList.add('on'); go.setAttribute('aria-label', 'Спри'); v.classList.add('focus'); beginSession('breathe');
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
    if (done) { bell(528, 3.5); if (bSel.sleepAfter) { endSession('breathe'); sleepAfterBreath(); } else { say(SAY.breathDone); endSession('breathe'); } }
    logSession(el);
  }
  active = { kind: 'breathe', stop: () => finish(false) };
  Object.assign(bRun, { running: true, i: 0, start: performance.now(), dur: 2.4, b0: cur(), b1: 0, phases: p.ph });
  $('#bPh', v).textContent = 'Издишай всичко'; $('#bCnt', v).innerHTML = '&nbsp;';
  bell(528, 2.5, 0.15); say(SAY.breathStart);
  to = setTimeout(() => { t0 = performance.now(); next(); iv = setInterval(tick, 100); tick(); }, 2600);
}

/* =================================================================== MEDITATE */
const mSel = { type: store.get('tp.mtype', 'breaths'), dur: store.get('tp.mdur', 5), interval: true, text: true, bg: store.get('tp.mbg', '') };
const C = 2 * Math.PI * 92;
function renderMeditate(v) {
  const m = MEDIT[mSel.type] || MEDIT.breaths;
  v.innerHTML = `<div class="view-in">
    <header class="head st hide-on-run"><span class="eyebrow">Медитация</span><h1>Седни удобно</h1></header>
    <button class="pill press st hide-on-run" type="button" id="mPill">${esc(m.name)} · ${mSel.dur} мин ${chevDown}</button>
    <div class="st hide-on-run" style="margin-top:-14px">${infoLink(mSel.type)}</div>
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
  $('#mGo', v).onclick = () => { if (active && active.kind === 'medit') { stopActive(); return; } stopActive(); withMood('medit', () => runMedit(v)); };
}
function openMeditSheet(v) {
  const html = `<span class="eyebrow">Вид</span><div class="opts">${Object.entries(MEDIT).map(([k, x]) => `<button class="opt press" type="button" data-t="${k}" aria-pressed="${k === mSel.type}"><span class="mark"></span><span class="tx"><b>${esc(x.name)}</b><span>${esc(x.desc)}</span></span></button>`).join('')}</div>
    <span class="eyebrow">Минути</span><div class="chips wrap">${[3, 5, 10, 15, 20].map(d => `<button class="chip press" type="button" data-d="${d}" aria-pressed="${d === mSel.dur}">${d}</button>`).join('')}</div>
    <span class="eyebrow">Фонов звук</span><div class="chips wrap">${[['', 'Без'], ...SOUNDS.map(x => [x.id, x.name])].map(([id, n]) => `<button class="chip press" type="button" data-bg="${id}" aria-pressed="${mSel.bg === id}">${n}</button>`).join('')}</div>
    <div class="list">
      <label class="setrow"><div class="tx"><b>Камбанка на всеки 5 минути</b></div><input class="switch" type="checkbox" id="shInt" ${mSel.interval ? 'checked' : ''}></label>
      <label class="setrow"><div class="tx"><b>Напътствия на екрана</b></div><input class="switch" type="checkbox" id="shTxt" ${mSel.text ? 'checked' : ''}></label></div>
    <button class="btn press" type="button" id="shDone">Готово</button>`;
  openSheet(html, el => {
    $$('[data-t]', el).forEach(b => b.onclick = () => { mSel.type = b.dataset.t; store.set('tp.mtype', mSel.type); $$('[data-t]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
    $$('[data-d]', el).forEach(b => b.onclick = () => { mSel.dur = +b.dataset.d; store.set('tp.mdur', mSel.dur); $$('[data-d]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
    $$('[data-bg]', el).forEach(b => b.onclick = () => { mSel.bg = b.dataset.bg; store.set('tp.mbg', mSel.bg); $$('[data-bg]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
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
  go.classList.add('on'); v.classList.add('focus'); $('#mRing', v).classList.add('on'); $('#mState', v).textContent = 'остават'; beginSession('medit'); bell(432, 4, 0.25);
  const first = promptAt(type, 0, total); spoken = first; if (mSel.bg) { playAmbient(mSel.bg); setAmbientVolume(0.4); }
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
    if (mSel.bg && amb.id === mSel.bg) stopAmbient(false, 8);
    go.classList.remove('on'); v.classList.remove('focus'); $('#mRing', v).classList.remove('on'); $('#mState', v).textContent = done ? 'приключи' : 'минути';
    if (done) {
      arc.style.strokeDashoffset = 0; $('#mTime', v).textContent = '00:00';
      bell(432, 4, 0.25); setTimeout(() => bell(432, 4, 0.2), 2200); setTimeout(() => bell(432, 5, 0.15), 4400);
      mSel.text = true; setPrompt('Отвори бавно очи. Раздвижи пръстите. Не бързай да ставаш.'); setTimeout(() => say(MEDIT_OUTRO), 1500);
      endSession('medit');
    } else { arc.style.strokeDashoffset = C; $('#mTime', v).textContent = fmt(total); pr.dataset.t = ''; pr.textContent = m.desc; }
    logSession(el);
  }
  active = { kind: 'medit', stop: () => finish(false) }; iv = setInterval(tick, 250); tick();
}

/* =================================================================== sequence runner */
function runSeq(steps, h) {
  let i = -1, t0, iv, stopped = false; const T0 = performance.now();
  function go(n) { i = n; if (i >= steps.length) return end(true); t0 = performance.now(); h.onStep(steps[i], i); if (i > 0) bell(660, 1.4, 0.12); }
  function loop() { if (stopped) return; const el = (performance.now() - t0) / 1000; if (el >= steps[i].d) go(i + 1); else h.onTick(steps[i], el, i); }
  function end(done) { if (stopped) return; stopped = true; clearInterval(iv); h.onDone(done, (performance.now() - T0) / 1000); }
  go(0); iv = setInterval(loop, 200);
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
      <p class="lede">Гласът казва накъде да гледаш, а телефонът потрепва при всяка смяна. Главата остава неподвижна, движенията са възможно най-широки.</p>${infoLink('eyes')}</header>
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
  $('#eGo', v).onclick = () => { if (active && active.kind === 'eyes') { stopActive(); return; } stopActive(); withMood('eyes', () => runEyes(v, 0, false)); };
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
  go.classList.add('on'); v.classList.add('focus'); $('#eSkip', v).disabled = single; beginSession('eyes');
  const finish = done => {
    if (stopped) return; stopped = true; timers.forEach(clearTimeout); cancelAnimationFrame(rafId); skipFn && skipFn();
    go.classList.remove('on'); v.classList.remove('focus'); $('#eSkip', v).disabled = true; setDir(null); dots.forEach(d => d.classList.remove('on', 'done'));
    cueText(done ? 'Готово' : ''); $('#eSay', v).textContent = done ? 'Премигай няколко пъти и се върни към работа.' : `${EYES.length} упражнения: мигане, посоки, кръгове, близо–далеч, поглед надалеч и палминг.`;
    if (done) { bell(528, 3); say(SAY.eyesDone); endSession('eyes'); }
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
  const groups = [
    ['Тяло и дъх', [
      ['stretch', 'Разтягане на бюрото', '10 движения · 4½ минути', I.stretch],
      ['pmr', 'Мускулна релаксация', 'Стегни и отпусни · 5 мин', I.hand],
      ['cold', 'Студен душ', 'От 15 секунди до 2 минути', I.snow],
      ['bolt', 'Тест за задържане на дъха', 'Веднъж седмично', I.lungs],
    ]],
    ['Ум', [
      ['brain', 'Памет и внимание', '5 кратки игри: Шулте, N назад и др.', I.brain],
    ]],
    ['Ум и сетива', [
      ['ground', 'Заземяване 5-4-3-2-1', 'При тревожност', I.ground],
      ['walk', 'Медитация при ходене', '5–15 минути навън', I.walk],
      ['sounds', 'Фонови звуци', 'Дъжд, море, вятър, с таймер', I.music],
    ]],
    ['Ден и нощ', [
      ['program', '7 дни за начало', 'По една практика на ден', I.calendar],
      ['focus', 'Фокус с паузи', '25 минути работа, 5 пауза', I.timer],
      ['sleep', 'Заспиване', 'Дишане и отпускане преди сън', I.moon],
      ['journal', 'Дневник', 'Три добри неща и вечерен преглед', I.journal],
    ]],
    ['Настройки', [
      ['routines', 'Рутини', 'Напомняния в избрани дни и час', I.bell],
      ['settings', 'Настройки', 'Цветове, глас, вибрация, обновления', I.gear],
    ]],
  ];
  v.innerHTML = `<div class="view-in">
    <header class="head st"><span class="eyebrow">Още</span><h1>Малки грижи</h1></header>
    ${groups.map(([g, rows]) => `<div class="sect st"><span class="eyebrow">${g}</span><div class="list">${rows.map(([k, t, s, ic]) => `<button class="rowbtn press" type="button" data-sub="${k}"><span class="ic">${ic}</span><span class="tx"><b>${t}</b><span>${s}</span></span>${I.chev.replace('<svg', '<svg class="chev"')}</button>`).join('')}</div></div>`).join('')}
    <p class="small muted center st">Тиха пауза · версия ${NATIVE_VERSION}.${WEB_VERSION}</p>
  </div>`;
  $$('[data-sub]', v).forEach(b => b.onclick = () => openSub(b.dataset.sub));
}

/* =================================================================== STRETCH */
function renderStretch(el) {
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Разтягане на бюрото</span><h1>Врат, рамене, гръб</h1><p class="lede">Бавно и без болка. Камбанката отбелязва смяната.</p>${infoLink('stretch')}</header>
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
    const go = $('#sGo', el); go.classList.add('on'); $('#sSkip', el).disabled = false; beginSession('stretch');
    const swap = n => { n.classList.remove('swap'); void n.offsetWidth; n.classList.add('swap'); };
    const seq = runSeq(STRETCH, {
      onStep(s, i) { $('#sNo', el).textContent = `Движение ${i + 1} от ${STRETCH.length}`; $('#sName', el).textContent = s.n; $('#sHow', el).textContent = s.how; swap($('#sName', el)); swap($('#sHow', el)); drawList(i); say([s.n + '.', s.how]); },
      onTick(s, t) { $('#sClock', el).textContent = Math.ceil(s.d - t); $('#sBar', el).style.width = (t / s.d) * 100 + '%'; },
      onDone(done, sec) {
        go.classList.remove('on'); $('#sSkip', el).disabled = true; $('#sClock', el).textContent = '—'; $('#sBar', el).style.width = '0';
        $('#sName', el).textContent = done ? 'Готово' : 'Готов за пауза?'; $('#sHow', el).textContent = done ? 'Изпий чаша вода и се върни към работа.' : 'Седни в предната част на стола, стъпалата на пода.';
        drawList(done ? STRETCH.length : -1); if (done) { bell(528, 3); say(SAY.stretchDone); endSession('stretch'); } logSession(sec);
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
    el.innerHTML = `<div class="view-in">${backBtn()}<header class="head"><span class="eyebrow">Заземяване 5-4-3-2-1</span>${gStep === 0 ? infoLink('ground') : ''}</header>${body()}</div>`;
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
  if (el._mode === 'review') return renderReview(el);
  let mood = null;
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Дневник</span><h1>Три добри неща</h1><p class="lede">Записите остават само на този телефон.</p>${infoLink('journal')}</header>
    <div class="chips wrap st"><button class="chip press" type="button" aria-pressed="true">Три добри неща</button><button class="chip press" type="button" id="jRev">Вечерен преглед</button></div>
    <form class="view-in st" id="jForm" style="gap:18px">
      <div class="field"><span class="lbl">Как се чувстваш?</span><div class="moods" id="jMood">${MOODS.map((m, i) => `<button class="press" type="button" data-m="${i}" aria-pressed="false"><i style="background:${m[1]}"></i>${m[0]}</button>`).join('')}</div></div>
      <div class="field"><label for="j1">Благодарен съм за…</label>
        <input class="inp" id="j1" placeholder="разходката по обяд"><input class="inp" id="j2" placeholder="разговор с приятел"><input class="inp" id="j3" placeholder="топлия чай"></div>
      <div class="field"><label for="j4">Едно мило нещо за себе си утре</label><textarea class="inp" id="j4" placeholder="ще си легна до 23:00"></textarea></div>
      <button class="btn press" type="submit">Запази</button>
    </form>
    <div class="view-in st" id="jList" style="gap:10px"></div></div>`;
  $$('[data-m]', el).forEach(b => b.onclick = () => { mood = +b.dataset.m; $$('[data-m]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
  $('#jRev', el).onclick = () => { el._mode = 'review'; renderJournal(el); stagger(el); };
  const drawList = () => {
    const list = store.get('tp.journal', []);
    $('#jList', el).innerHTML = list.length ? '<h3>Предишни записи</h3>' + list.slice(0, 30).map((e, i) => `<article class="entry"><header><span>${esc(new Date(e.t).toLocaleDateString('bg-BG', { weekday: 'short', day: 'numeric', month: 'long' }))}${e.m != null ? ' · ' + MOODS[e.m][0] : ''}</span><button class="linkbtn" type="button" data-del="${i}">Изтрий</button></header>${e.g && e.g.length ? '<ul>' + e.g.map(x => `<li>${esc(x)}</li>`).join('') + '</ul>' : ''}${e.k ? `<p class="small muted">Утре: ${esc(e.k)}</p>` : ''}${e.r ? e.r.map((x, j) => x ? `<p class="small"><span class="muted">${esc(REVIEW_Q[j])}</span><br>${esc(x)}</p>` : '').join('') : ''}</article>`).join('') : '<p class="small muted center">Тук ще се появят записите ти.</p>';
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

    </div>
    <div class="sect st"><span class="eyebrow">Звук и вибрация</span><div class="list">
      <label class="setrow"><div class="tx"><b>Камбанки и тонове</b><span>В началото, в края и при смяна на фазата</span></div><input class="switch" type="checkbox" data-set="sound" ${S.sound ? 'checked' : ''}></label>
      <label class="setrow"><div class="tx"><b>Вибрация</b><span>При дишане и при всяка смяна в упражненията за очите</span></div><input class="switch" type="checkbox" data-set="vib" ${S.vib ? 'checked' : ''}></label>
      <label class="setrow"><div class="tx"><b>Леко потрепване при докосване</b></div><input class="switch" type="checkbox" data-set="tap" ${S.tap ? 'checked' : ''}></label>
      <label class="setrow"><div class="tx"><b>Питай как се чувствам</b><span>Преди и след практика, за графиката в „Днес“</span></div><input class="switch" type="checkbox" data-set="mood" ${S.mood ? 'checked' : ''}></label>
      <div class="setrow"><div class="tx"><b>Пробвай вибрацията</b></div><button class="btn soft sm press" type="button" id="vibTest">${I.vib}Пробвай</button></div>
    </div></div>
    <div class="sect st"><span class="eyebrow">Напомняния</span><div class="list">
      <label class="setrow"><div class="tx"><b>Всеки ден</b><span>Покана за кратка пауза</span></div><input class="switch" type="checkbox" data-set="daily" ${S.daily ? 'checked' : ''}></label>
      <div class="setrow"><div class="tx"><b>Час</b></div><input class="time" type="time" id="dAt" value="${S.dailyAt}"></div>
      <label class="setrow"><div class="tx"><b>Очи 20-20-20</b><span>На всеки 20 минути в работно време</span></div><input class="switch" type="checkbox" data-set="eyes" ${S.eyes ? 'checked' : ''}></label>
      <div class="setrow"><div class="tx"><b>Работно време</b></div><input class="time" type="number" id="eF" min="5" max="22" value="${S.eyesFrom}" style="width:64px"> – <input class="time" type="number" id="eT" min="6" max="23" value="${S.eyesTo}" style="width:64px"></div>
    </div></div>
    <div class="sect st"><span class="eyebrow">Обновления</span><div class="list">
      <div class="upd"><div class="updrow"><div class="tx"><b>Версия ${NATIVE_VERSION}.${WEB_VERSION}</b><span class="small muted" id="uSt"></span></div>
        <button class="btn sm press" type="button" id="uBtn">${I.update}Провери</button></div><div class="bar" id="uBar" hidden><i></i></div></div>
      <label class="setrow"><div class="tx"><b>Проверявай автоматично</b><span>При всяко отваряне. Малките обновления се свалят сами.</span></div><input class="switch" type="checkbox" data-set="autoUpd" ${S.autoUpd ? 'checked' : ''}></label>
      <div class="setrow"><div class="tx"><b>Всички издания</b><span>github.com/ivo831012/tiha-pauza</span></div><button class="btn ghost sm press" type="button" id="uRel">Отвори</button></div>
    </div></div>
  </div>`;
  $$('[data-pal]', el).forEach(b => b.onclick = () => { S.palette = b.dataset.pal; saveS(); applyPalette(); $$('[data-pal]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
  $$('[data-cv]', el).forEach(cv => { const id = cv.dataset.cv, c = createBreathCanvas(cv, demoState, () => id); miniCanvases.push(c); recolorFns.add(c.recolor); });
  $$('[data-anim]', el).forEach(b => b.onclick = () => { S.anim = b.dataset.anim; saveS(); $$('[data-anim]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
  const drawVoices = () => {
    const packs = voices.list.filter(vo => vo.id !== 'phone');
    const phone = tts.voices;
    let html = '';
    if (packs.length) html += packs.concat([PHONE]).map(vo => `<div class="opt" role="radio" aria-pressed="${S.voiceId === vo.id}" data-vid="${vo.id}" tabindex="0"><span class="mark"></span><span class="tx"><b>${esc(vo.name)}</b><span>${esc(vo.desc || '')}</span></span><button class="btn soft sm press" type="button" data-hear="${vo.id}">${I.voice}Чуй</button></div>`).join('');
    if (S.voiceId === 'phone' || !packs.length) {
      const bgV = phone.filter(v => v.lang !== 'en'), enV = phone.filter(v => v.lang === 'en');
      const row = (key, n, d) => { const on = S.ttsVoice ? S.ttsVoice === key : key === (bgV[0] && (bgV[0].voiceURI || bgV[0].name));
        return `<div class="opt" role="radio" aria-pressed="${on}" data-pv="${esc(key)}" tabindex="0"><span class="mark"></span><span class="tx"><b>${n}</b><span>${esc(d)}</span></span><button class="btn soft sm press" type="button" data-hearpv="${esc(key)}">${I.voice}Чуй</button></div>`; };
      if (bgV.length) html += `<span class="eyebrow">Български</span>` + bgV.map((v, i) => { const [n, d] = phoneVoiceLabel(v, i); return row(v.voiceURI || v.name, n, d); }).join('');
      else html += `<div class="opt" aria-pressed="true"><span class="mark"></span><span class="tx"><b>${PHONE.name}</b><span>Българският глас на Google в телефона</span></span><button class="btn soft sm press" type="button" data-hear="phone">${I.voice}Чуй</button></div>`;
      if (enV.length) html += `<span class="eyebrow" style="margin-top:8px">English</span><p class="small muted">Гласът води на английски. Текстът на екрана остава на български.</p>` + enV.map(v => { const [n, d] = englishLabel(v); return row(v.name, n, d); }).join('');
    }
    html += `<div class="list"><div class="setrow" style="display:grid;gap:8px"><div class="tx" style="display:flex;justify-content:space-between"><b>Скорост на гласа</b><span class="num" id="vRateTx">${Math.round((S.voiceRate || 1) * 100)}%</span></div>
      <input type="range" id="vRate" min="0.8" max="1.1" step="0.05" value="${S.voiceRate || 1}" style="width:100%;accent-color:var(--accent)"></div></div>`;
    $('#vList', el).innerHTML = html;
    $$('[data-vid]', el).forEach(o => o.onclick = e => { if (e.target.closest('[data-hear]')) return; S.voiceId = o.dataset.vid; saveS(); drawVoices(); });
    $$('[data-hear]', el).forEach(b => b.onclick = () => say(SAY.test, { force: true, voiceId: b.dataset.hear }));
    $$('[data-pv]', el).forEach(o => o.onclick = e => { S.ttsVoice = o.dataset.pv; S.voiceId = 'phone'; saveS(); if (e.target.closest('[data-hearpv]')) say(SAY.test, { force: true, voiceId: 'phone' }); drawVoices(); });
    const r = $('#vRate', el);
    r.oninput = () => { S.voiceRate = +r.value; $('#vRateTx', el).textContent = Math.round(S.voiceRate * 100) + '%'; };
    r.onchange = () => { saveS(); say(SAY.test, { force: true }); };

  };
  drawVoices(); checkTTS().then(drawVoices); loadPhoneVoices().then(drawVoices);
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

/* =================================================================== MOOD before/after */
const MOOD5 = [['Зле', '#8A7FA8'], ['Напрегнато', '#C9734A'], ['Нормално', '#9AA39F'], ['Спокойно', '#5E9C8E'], ['Отлично', '#D3A23F']];
let pendingMood = null, pendingProgram = null, chainNext = null;
function moodSheet(title, onPick) {
  openSheet(`<span class="eyebrow">Настроение</span><h2>${title}</h2>
    <div class="moods">${MOOD5.map((m, i) => `<button class="press" type="button" data-mm="${i}"><i style="background:${m[1]}"></i>${m[0]}</button>`).join('')}</div>
    <button class="btn ghost press" type="button" id="mmSkip">Пропусни</button>`, el => {
    $$('[data-mm]', el).forEach(b => b.onclick = () => { onPick(+b.dataset.mm); closeSheet(); });
    $('#mmSkip', el).onclick = () => { onPick(null); closeSheet(); };
  });
}
/** Пита „как си преди“ (ако е включено) и после стартира. */
function withMood(kind, start) {
  if (!S.mood) return start();
  let picked = false;
  moodSheet('Как се чувстваш преди?', m => { if (picked) return; picked = true; pendingMood = m == null ? null : { k: kind, b: m, t: Date.now() }; setTimeout(start, 350); });
}
function afterSession(kind) {
  if (pendingProgram && pendingProgram.kind === kind) {
    const p = store.get('tp.prog', {}); p[pendingProgram.d] = Date.now(); store.set('tp.prog', p);
    toast(`Ден ${pendingProgram.d} от програмата е готов`); pendingProgram = null;
  }
  if (pendingMood) {
    const pm = pendingMood; pendingMood = null;
    setTimeout(() => moodSheet('А как си сега?', m => { if (m == null) return; const l = store.get('tp.moodlog', []); l.push({ ...pm, a: m }); store.set('tp.moodlog', l.slice(-200)); }), 2500);
  }
  if (chainNext && kind === 'breathe') { const n = chainNext; chainNext = null; setTimeout(() => toast('Продължи с медитация', 'Започни', () => goTab(n), 10000), 4000); }
}

/* =================================================================== WIM HOF */
const whSel = { rounds: store.get('tp.whr', 3), breaths: store.get('tp.whb', 30) };
function runWimHof(v) {
  if (!store.get('tp.whok', false)) {
    openSheet(`<span class="eyebrow">Преди да започнеш</span><h2>Дишане по метода на Wim Hof</h2><p class="lede">${esc(WH.warn)}</p>
      <button class="btn press" type="button" id="whOk">Разбирам</button>`, el => { $('#whOk', el).onclick = () => { store.set('tp.whok', true); closeSheet(); setTimeout(() => runWimHof(v), 300); }; });
    return;
  }
  const go = $('#bGo', v), ph = $('#bPh', v), cnt = $('#bCnt', v), left = $('#bLeft', v);
  let stopped = false, timers = [], tapRes = null, results = [];
  const origGo = go.onclick;
  const wait = ms => new Promise(r => timers.push(setTimeout(r, ms)));
  const setB = (b1, dur, i) => Object.assign(bRun, { running: true, i, start: performance.now(), dur, b0: breathState(0).b, b1 });
  go.classList.add('on'); v.classList.add('focus'); beginSession('breathe');
  const finish = done => {
    if (stopped) return; stopped = true; timers.forEach(clearTimeout); tapRes && tapRes(); bRun.running = false; v.classList.remove('focus');
    go.classList.remove('on'); go.onclick = origGo;
    v.onclick = null; cnt.innerHTML = '&nbsp;';
    if (done) {
      const best = Math.max(store.get('tp.whbest', 0), ...results); store.set('tp.whbest', best);
      const h = store.get('tp.whlog', []); h.push({ t: Date.now(), r: results }); store.set('tp.whlog', h.slice(-60));
      ph.textContent = 'Браво'; left.textContent = 'Задръжки: ' + results.map(s => fmt(s)).join(' · ') + ' · най-добро ' + fmt(best);
      bell(528, 3.5); say(WH.done); endSession('breathe');
    } else { ph.textContent = 'Готов ли си?'; left.innerHTML = '&nbsp;'; }
  };
  active = { kind: 'breathe', stop: () => finish(false) };
  (async () => {
    say(WH.intro); ph.textContent = 'Подготви се'; await wait(5000);
    for (let r = 1; r <= whSel.rounds && !stopped; r++) {
      if (r > 1) { say(WH.next); await wait(2500); }
      left.textContent = `Рунд ${r} от ${whSel.rounds}`;
      for (let i = 1; i <= whSel.breaths && !stopped; i++) {
        ph.textContent = 'Вдишай'; cnt.textContent = i; setB(1, 1.6, 0); breathHaptic('hold'); tone(440, 0.4, 0.04);
        if (i <= 2) say('Вдишай.');
        await wait(1600); if (stopped) return;
        ph.textContent = 'Издишай'; setB(0.15, 1.4, 1); tone(330, 0.4, 0.03);
        await wait(1400);
      }
      if (stopped) return;
      say(WH.last); ph.textContent = 'Издишай и задръж'; setB(0, 2, 1); await wait(2500); if (stopped) return;
      // задържане: таймер нагоре, край с докосване
      bRun.running = true; Object.assign(bRun, { b0: 0, b1: 0 }); breathHaptic('out');
      const t0 = performance.now(); ph.textContent = 'Задръж'; go.onclick = null;
      const iv = setInterval(() => { cnt.textContent = fmt((performance.now() - t0) / 1000); }, 200); timers.push(iv);
      left.textContent = 'Докосни екрана, когато имаш нужда от въздух';
      await new Promise(res => { tapRes = res; v.onclick = e => { if (e.target.closest('[data-tog]')) return; res(); }; });
      clearInterval(iv); v.onclick = null; if (stopped) return;
      results.push(Math.round((performance.now() - t0) / 1000));
      go.onclick = origGo;
      say(WH.recover); ph.textContent = 'Вдишай и задръж'; setB(1, 2, 0); breathHaptic('in');
      for (let s = 15; s > 0 && !stopped; s--) { cnt.textContent = s; await wait(1000); }
      if (stopped) return;
      say(WH.release); ph.textContent = 'Издишай'; setB(0.2, 2.5, 1); await wait(3000);
    }
    if (!stopped) finish(true);
  })();
}

/* =================================================================== PMR */
function renderPMR(el) {
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Прогресивна мускулна релаксация · 5 мин</span><h1>Стегни и отпусни</h1><p class="lede">Стягаш група мускули за 5 секунди и после я отпускаш. Разликата учи тялото как се отпуска.</p>${infoLink('pmr')}</header>
    <div class="scard st"><span class="eyebrow" id="pNo">${PMR.length} групи мускули</span><div class="name" id="pName">Седни или легни удобно</div>
      <p class="muted" id="pHow">Стягай силно, но без болка.</p><div class="clock" id="pClock">—</div>
      <div class="fab-row" style="justify-content:flex-start">${fabHTML('pGo')}<button class="iconbtn press" type="button" data-tog="voice" aria-label="Глас" aria-pressed="${S.voice}">${I.voice}</button></div></div></div>`;
  bindToggles(el);
  $('#pGo', el).onclick = () => { if (active && active.kind === 'pmr') { stopActive(); return; } stopActive(); withMood('pmr', () => runPMR(el)); };
}
function runPMR(el) {
  let stopped = false; const timers = [], T0 = performance.now(), go = $('#pGo', el);
  const wait = ms => new Promise(r => timers.push(setTimeout(r, ms)));
  const count = async (n, lbl) => { for (let s = n; s > 0 && !stopped; s--) { $('#pClock', el).textContent = s; await wait(1000); } };
  go.classList.add('on'); beginSession('pmr');
  const finish = done => {
    if (stopped) return; stopped = true; timers.forEach(clearTimeout); go.classList.remove('on'); $('#pClock', el).textContent = '—';
    $('#pName', el).textContent = done ? 'Готово' : 'Седни или легни удобно'; $('#pHow', el).textContent = done ? PMR_DONE : 'Стягай силно, но без болка.';
    if (done) { bell(528, 3); say(PMR_DONE); endSession('pmr'); }
    logSession((performance.now() - T0) / 1000);
  };
  active = { kind: 'pmr', stop: () => finish(false) };
  (async () => {
    say(PMR_INTRO); await wait(7000);
    for (let i = 0; i < PMR.length && !stopped; i++) {
      const [g, how] = PMR[i];
      $('#pNo', el).textContent = `Група ${i + 1} от ${PMR.length}`; $('#pName', el).textContent = g + ': стегни'; $('#pHow', el).textContent = how;
      say([g + '.', how]); cueHaptic(); await wait(2600); await count(5);
      if (stopped) return;
      $('#pName', el).textContent = g + ': отпусни'; $('#pHow', el).textContent = PMR_RELAX; say(PMR_RELAX); breathHaptic('out'); bell(392, 1.5, 0.08);
      await count(10);
    }
    if (!stopped) finish(true);
  })();
}

/* =================================================================== AMBIENT SOUNDS */
const TIMERS = [[0, 'Без'], [10, '10 мин'], [20, '20 мин'], [30, '30 мин'], [60, '1 час']];
function renderSounds(el) {
  const draw = () => {
    el.innerHTML = `<div class="view-in">${backBtn()}
      <header class="head st"><span class="eyebrow">Фонови звуци</span><h1>Звук за отпускане</h1><p class="lede">Звуците се създават в телефона, без интернет. Може да ги пуснеш и под медитацията.</p>${infoLink('sounds')}</header>
      <div class="cards st">${SOUNDS.map(s => `<button class="card qcard press" type="button" data-snd="${s.id}" aria-pressed="${amb.id === s.id}" style="${amb.id === s.id ? 'box-shadow:inset 0 0 0 2px var(--accent);background:var(--accent-soft)' : ''}"><span class="ic">${amb.id === s.id ? I.stop : I.play}</span><div><b>${s.name}</b><br><span>${amb.id === s.id ? 'свири' : 'натисни, за да пуснеш'}</span></div></button>`).join('')}</div>
      <div class="sect st"><span class="eyebrow">Сила</span><input type="range" id="sVol" min="0.05" max="1" step="0.05" value="${amb.vol}" style="width:100%;accent-color:var(--accent)"></div>
      <div class="sect st"><span class="eyebrow">Изключи след</span><div class="chips wrap">${TIMERS.map(([m, l]) => `<button class="chip press" type="button" data-tm="${m}" aria-pressed="${(S.sndTimer || 0) === m}">${l}</button>`).join('')}</div>
        <p class="small muted num" id="sLeft"></p></div></div>`;
    $$('[data-snd]', el).forEach(b => b.onclick = () => { if (amb.id === b.dataset.snd) stopAmbient(); else { playAmbient(b.dataset.snd); ambientTimer(S.sndTimer || 0); } draw(); });
    $('#sVol', el).oninput = e => setAmbientVolume(+e.target.value);
    $$('[data-tm]', el).forEach(b => b.onclick = () => { S.sndTimer = +b.dataset.tm; saveS(); if (amb.id) ambientTimer(S.sndTimer); draw(); });
  };
  draw();
  const tick = () => { const s = $('#sLeft', el); if (!s) return; s.textContent = amb.id && amb.endAt ? 'спира след ' + fmt((amb.endAt - Date.now()) / 1000) : ''; if (subs.sounds && subs.sounds.classList.contains('open')) setTimeout(tick, 1000); };
  setTimeout(tick, 500);
  amb.listeners.clear(); amb.listeners.add(() => { if (subs.sounds && subs.sounds.classList.contains('open') && !amb.id) draw(); });
}

/* =================================================================== SLEEP */
const SLEEP_PATS = ['478', 'ext', 'coh', 'box'];
const sleepSel = { pat: store.get('tp.slpat', '478'), len: store.get('tp.sllen', 'c4'), scan: store.get('tp.slscan', true) };
const SLEEP_LENS = [['c4', '4 цикъла'], [3, '3 мин'], [5, '5 мин'], [10, '10 мин']];
function renderSleep(el) {
  const chip = (attr, val, cur, label) => `<button class="chip press" type="button" ${attr}="${val}" aria-pressed="${cur === val}">${label}</button>`;
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st hide-on-run"><span class="eyebrow">Заспиване</span><h1>Лека нощ</h1>
      <p class="lede">Легни, натисни бутона и остави телефона. Дишаш, после гласът отпуска тялото, екранът изгасва сам, звукът затихва и приложението се затваря.</p>${infoLink('sleep')}</header>
    <div class="sect st hide-on-run"><span class="eyebrow">Дишане</span><div class="chips wrap">${SLEEP_PATS.map(id => chip('data-sp', id, sleepSel.pat, PATTERNS.find(p => p.id === id).name)).join('')}</div>
      <div class="chips wrap">${SLEEP_LENS.map(([v, l]) => chip('data-sl', String(v), String(sleepSel.len), l)).join('')}</div></div>
    <div class="list st hide-on-run"><label class="setrow"><div class="tx"><b>Отпускане на тялото след дишането</b><span>Около 3 минути, с все по-тих глас</span></div><input class="switch" type="checkbox" id="slScan" ${sleepSel.scan ? 'checked' : ''}></label></div>
    <div class="sect st hide-on-run"><span class="eyebrow">Фонов звук</span><div class="chips wrap">${[['', 'Без'], ...SOUNDS.map(s => [s.id, s.name])].map(([id, n]) => chip('data-ss', id, S.sleepSnd || '', n)).join('')}</div></div>
    <div class="sect st hide-on-run"><span class="eyebrow">Звукът спира след</span><div class="chips wrap">${[[10, '10 мин'], [20, '20 мин'], [30, '30 мин'], [45, '45 мин']].map(([m, l]) => chip('data-sm', String(m), String(S.sleepMin || 20), l)).join('')}</div></div>
    <div class="breath st" style="width:min(60vw,240px)"><canvas id="slCv"></canvas></div>
    <div class="phase st"><span class="ph" id="slPh">&nbsp;</span><span class="cnt" id="slCnt">&nbsp;</span></div>
    <div class="fab-row st">${fabHTML('slGo')}</div></div>
    <div id="slDim" style="position:fixed;inset:0;background:#000;opacity:0;pointer-events:none;transition:opacity 4s;z-index:4"></div>`;
  const pick = (attr, fn) => $$(`[${attr}]`, el).forEach(b => b.onclick = () => { fn(b.getAttribute(attr)); $$(`[${attr}]`, el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
  pick('data-sp', v => { sleepSel.pat = v; store.set('tp.slpat', v); el._st.phases = PATTERNS.find(p => p.id === v).ph; });
  pick('data-sl', v => { sleepSel.len = v === 'c4' ? 'c4' : +v; store.set('tp.sllen', sleepSel.len); });
  pick('data-ss', v => { S.sleepSnd = v; saveS(); });
  pick('data-sm', v => { S.sleepMin = +v; saveS(); });
  $('#slScan', el).onchange = e => { sleepSel.scan = e.target.checked; store.set('tp.slscan', sleepSel.scan); };
  const st = { running: false, i: 0, start: 0, dur: 1, b0: 0.2, b1: 0.2, phases: PATTERNS.find(p => p.id === sleepSel.pat).ph };
  el._st = st;
  if (el._cv) { recolorFns.delete(el._cv.recolor); el._cv.destroy(); }
  el._cv = createBreathCanvas($('#slCv', el), t => { if (!st.running) return { b: 0.2 + 0.08 * Math.sin(t * 0.5), i: 0, f: 0, phases: st.phases, running: false }; const f = Math.min(1, (performance.now() - st.start) / (st.dur * 1000)); return { b: st.b0 + (st.b1 - st.b0) * ease(f), i: st.i, f, phases: st.phases, running: true }; }, () => S.anim);
  recolorFns.add(el._cv.recolor);
  $('#slGo', el).onclick = () => { if (active && active.kind === 'sleep') { stopActive(); return; } stopActive(); runSleep(el, st, false); };
}
/** skipBreath: директно към отпускането (след дишане от раздела „Дишане“). */
function runSleep(el, st, skipBreath) {
  let stopped = false; const timers = [], T0 = performance.now(), go = $('#slGo', el), dim = $('#slDim', el);
  const view = el.querySelector('.view-in');
  const wait = ms => new Promise(r => timers.push(setTimeout(r, ms)));
  const setB = (b1, dur, i) => Object.assign(st, { running: true, i, start: performance.now(), dur, b0: st.running ? st.b1 : 0.2, b1 });
  go.classList.add('on'); view.classList.add('focus'); el.classList.add('focus'); beginSession('sleep');
  if (S.sleepSnd) { playAmbient(S.sleepSnd); setAmbientVolume(0.45); }
  const goodnight = () => { bgStop(); keepAlive(false); exitApp(); };
  const finish = done => {
    if (stopped) return; stopped = true; timers.forEach(clearTimeout); go.classList.remove('on'); st.running = false;
    view.classList.remove('focus'); el.classList.remove('focus');
    $('#slPh', el).innerHTML = '&nbsp;'; $('#slCnt', el).innerHTML = '&nbsp;';
    logSession((performance.now() - T0) / 1000);
    if (done) {
      // фоновата сесия остава, докато звукът затихне, после приложението се затваря
      active = null; document.body.classList.remove('running'); afterSession('sleep');
      if (S.sleepSnd && amb.id) ambientTimer(S.sleepMin || 20, goodnight); else timers.push(setTimeout(goodnight, 20000));
    } else { dim.style.opacity = 0; stopAmbient(); }
  };
  active = { kind: 'sleep', stop: () => finish(false) };
  (async () => {
    if (!skipBreath) {
      const p = PATTERNS.find(x => x.id === sleepSel.pat), cl = p.ph.reduce((a, x) => a + x[1], 0);
      const cycles = sleepSel.len === 'c4' ? 4 : Math.max(1, Math.round((sleepSel.len * 60) / cl));
      say('Легни удобно и остави телефона до себе си.'); await wait(4000);
      for (let c = 0; c < cycles && !stopped; c++) {
        for (let j = 0; j < p.ph.length && !stopped; j++) {
          const [k, s] = p.ph[j];
          $('#slPh', el).textContent = PHASE[k]; setB(k.startsWith('in') ? 1 : k === 'hold' ? st.b1 : 0, s, j);
          if (c < 2 && s >= 2.5) say(PHASE[k] + '.', { volume: c ? 0.7 : 1 });
          breathHaptic(k.startsWith('in') ? 'in' : k === 'hold' ? 'hold' : 'out');
          for (let x = Math.ceil(s); x > 0 && !stopped; x--) { $('#slCnt', el).textContent = x; await wait((s / Math.ceil(s)) * 1000); }
        }
        if (c === 1) awake(false); // екранът може да изгасне сам, практиката продължава
      }
    } else awake(false);
    if (stopped) return;
    $('#slPh', el).innerHTML = '&nbsp;'; $('#slCnt', el).innerHTML = '&nbsp;'; st.running = false; dim.style.opacity = 0.7;
    if (sleepSel.scan) {
      for (let i = 0; i < SLEEP.scan.length && !stopped; i++) { say(SLEEP.scan[i], { volume: Math.max(0.3, 0.9 - i * 0.12) }); dim.style.opacity = Math.min(0.97, 0.7 + i * 0.05); await wait(30000); }
    }
    if (!stopped) { say(SLEEP.end, { volume: 0.3 }); dim.style.opacity = 0.97; await wait(4000); finish(true); }
  })();
}
function sleepAfterBreath() {
  closeSub(true); openSub('sleep');
  setTimeout(() => { const el = subs.sleep; if (el && !active) runSleep(el, el._st, true); }, 700);
}

/* =================================================================== PROGRAM */
function renderProgram(el) {
  const done = store.get('tp.prog', {}), next = PROGRAM.find(p => !done[p.d]);
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">7 дни за начало</span><h1>По една практика на ден</h1><p class="lede">Всеки ден е кратък и различен. Отметката се слага сама, когато завършиш практиката от тук.</p></header>
    <div class="list st">${PROGRAM.map(p => `<button class="rowbtn press" type="button" data-pd="${p.d}"><span class="ic" style="${done[p.d] ? 'background:var(--accent);color:var(--accent-ink)' : ''}">${done[p.d] ? '✓' : p.d}</span><span class="tx"><b>Ден ${p.d}: ${p.t}</b><span>${p.s}${next && next.d === p.d ? ' · днес' : ''}</span></span>${I.chev.replace('<svg', '<svg class="chev"')}</button>`).join('')}</div>
    ${Object.keys(done).length ? '<button class="linkbtn st" type="button" id="prReset">Започни програмата отначало</button>' : ''}</div>`;
  $$('[data-pd]', el).forEach(b => b.onclick = () => startProgramDay(PROGRAM.find(p => p.d === +b.dataset.pd)));
  const r = $('#prReset', el); if (r) r.onclick = () => { if (r.dataset.sure) { store.set('tp.prog', {}); renderProgram(el); } else { r.dataset.sure = 1; r.textContent = 'Натисни пак, за да изтриеш отметките'; } };
}
function startProgramDay(p) {
  pendingProgram = { d: p.d, kind: p.kind };
  const g = p.go;
  if (g.sub) { closeSub(true); openSub(g.sub); return; }
  if (g.pat) { bSel.pat = g.pat; bSel.dur = g.dur; }
  if (g.type) { mSel.type = g.type; mSel.dur = g.dur; }
  closeSub(true); goTab(g.tab);
}

/* =================================================================== BOLT */
function renderBolt(el) {
  const log = store.get('tp.bolt', []);
  const level = s => BOLT_LEVELS.find(l => s < l[0])[1];
  const max = Math.max(40, ...log.map(x => x.s));
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Тест за задържане на дъха (BOLT)</span><h1>Колко спокойно дишаш</h1>
      <p class="lede">Седни спокойно за минута. Вдишай нормално през носа, издишай нормално и запуши носа. Натисни „Старт“. Натисни „Спрях“ при първото желание за въздух, не когато вече не издържаш.</p>${infoLink('bolt')}</header>
    <div class="scard st" style="justify-items:center;text-align:center"><div class="clock" id="boClock">0</div><span class="muted small">секунди</span>
      <button class="btn press" type="button" id="boGo">Старт</button><p class="small muted" id="boRes">${log.length ? 'Последно: ' + log[log.length - 1].s + ' с · ' + level(log[log.length - 1].s) : 'Прави теста сутрин, веднъж седмично.'}</p></div>
    ${log.length ? `<div class="card st"><h3>История</h3><div class="week">${log.slice(-7).map(x => `<div><i style="height:${Math.max(4, (x.s / max) * 60)}px"></i><span>${x.s}</span></div>`).join('')}</div></div>` : ''}
    <p class="note st">Не е медицински тест. Под 10 секунди: ниско. 20–30: обичайно. Над 40: отлично.</p></div>`;
  let t0 = 0, iv = 0;
  $('#boGo', el).onclick = () => {
    const b = $('#boGo', el);
    if (!t0) { t0 = performance.now(); b.textContent = 'Спрях'; cueHaptic(); iv = setInterval(() => { $('#boClock', el).textContent = Math.floor((performance.now() - t0) / 1000); }, 200); }
    else { clearInterval(iv); const s = Math.round((performance.now() - t0) / 1000); t0 = 0; const l = store.get('tp.bolt', []); l.push({ t: Date.now(), s }); store.set('tp.bolt', l.slice(-52)); renderBolt(el); stagger(el); toast(s + ' секунди'); }
  };
}

/* =================================================================== COLD SHOWER */
function renderCold(el) {
  const c = store.get('tp.cold', { lvl: 0, last: '' }), target = Math.min(120, 15 + c.lvl * 15), today = dayKey(new Date());
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Студен душ · ниво ${c.lvl + 1}</span><h1>${target} секунди студ</h1>
      <p class="lede">Започни с топла вода, после пусни студената. Дишай бавно, с дълго издишване. Всеки ден, в който завършиш, добавя 15 секунди, до 2 минути.</p>${infoLink('cold')}</header>
    <div class="scard st" style="justify-items:center;text-align:center"><div class="clock" id="coClock">${target}</div>
      <div class="fab-row">${fabHTML('coGo')}</div><p class="small muted">${c.last === today ? 'Днес вече го направи. Браво!' : 'Натисни, когато пуснеш студената вода.'}</p></div>
    <p class="note st">Не е подходящо при сърдечни проблеми и високо кръвно. Не стой под студена вода, ако ти се завие свят.</p></div>`;
  $('#coGo', el).onclick = () => {
    if (active && active.kind === 'cold') { stopActive(); return; } stopActive();
    let stopped = false, left = target; const go = $('#coGo', el); go.classList.add('on'); beginSession('cold'); say(COLD.start);
    const iv = setInterval(() => {
      left--; $('#coClock', el).textContent = left;
      if (left === Math.floor(target / 2)) say(COLD.mid);
      if (left === 5) say(COLD.last);
      if (left <= 0) finish(true);
    }, 1000);
    const finish = done => {
      if (stopped) return; stopped = true; clearInterval(iv); go.classList.remove('on');
      if (done) {
        bell(528, 3); say(COLD.done); endSession('cold'); logSession(target);
        const cc = store.get('tp.cold', { lvl: 0, last: '' }); if (cc.last !== today) { cc.lvl = Math.min(7, cc.lvl + 1); cc.last = today; store.set('tp.cold', cc); }
        setTimeout(() => { if (subs.cold && subs.cold.classList.contains('open')) { renderCold(el); stagger(el); } }, 4000);
      } else $('#coClock', el).textContent = target;
    };
    active = { kind: 'cold', stop: () => finish(false) };
  };
}

/* =================================================================== FOCUS */
const FOCUS_MODES = [[25, 5], [50, 10], [15, 3]];
const focus = { phase: null, endAt: 0, mode: store.get('tp.fmode', 0), cycles: 0, iv: 0 };
function renderFocus(el) {
  const [w, b] = FOCUS_MODES[focus.mode];
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Фокус с паузи</span><h1>${w} минути работа, ${b} пауза</h1>
      <p class="lede">Работиш спокойно, а когато дойде паузата, телефонът ще те извика, дори ако приложението е затворено.</p>${infoLink('focus')}</header>
    <div class="chips wrap st">${FOCUS_MODES.map(([a, c], i) => `<button class="chip press" type="button" data-fm="${i}" aria-pressed="${i === focus.mode}">${a} / ${c}</button>`).join('')}</div>
    <div class="scard st" style="justify-items:center;text-align:center"><span class="eyebrow" id="foPh">${focus.phase === 'work' ? 'Работа' : focus.phase === 'break' ? 'Пауза' : 'Готов ли си?'}</span>
      <div class="clock" id="foClock">${focus.phase ? fmt((focus.endAt - Date.now()) / 1000) : fmt(w * 60)}</div>
      <div class="fab-row"><button class="fab press ${focus.phase ? 'on' : ''}" type="button" id="foGo" aria-label="Започни">${I.play.replace('<svg', '<svg class="i-play"')}${I.stop.replace('<svg', '<svg class="i-stop"')}</button></div>
      <p class="small muted">Завършени цикли днес: <b id="foCyc">${focus.cycles}</b></p></div>
    <div class="sect st" id="foBreak" ${focus.phase === 'break' ? '' : 'hidden'}><span class="eyebrow">Какво да правиш в паузата</span><div class="cards">
      <button class="card qcard press" type="button" data-fb="sigh"><span class="ic">${I.wave}</span><b>Дишане 1 мин</b></button>
      <button class="card qcard press" type="button" data-fb="eyes"><span class="ic">${I.eyes}</span><b>Очи</b></button>
      <button class="card qcard press" type="button" data-fb="stretch"><span class="ic">${I.stretch}</span><b>Разтягане</b></button>
      <button class="card qcard press" type="button" data-fb="walk"><span class="ic">${I.ground}</span><b>Разходка</b></button></div></div></div>`;
  $$('[data-fm]', el).forEach(x => x.onclick = () => { if (focus.phase) return; focus.mode = +x.dataset.fm; store.set('tp.fmode', focus.mode); renderFocus(el); stagger(el); });
  $('#foGo', el).onclick = () => { if (focus.phase) stopFocus(); else startFocus('work'); renderFocus(el); stagger(el); };
  $$('[data-fb]', el).forEach(x => x.onclick = () => {
    const k = x.dataset.fb; closeSub(true);
    if (k === 'sigh') { bSel.pat = 'sigh'; bSel.dur = 1; goTab('breathe'); } else if (k === 'eyes') goTab('eyes'); else openSub(k);
  });
  clearInterval(focus.iv);
  focus.iv = setInterval(() => {
    if (!focus.phase) return;
    const l = (focus.endAt - Date.now()) / 1000, c = $('#foClock', el); if (c) c.textContent = fmt(l);
    if (l <= 0) {
      if (focus.phase === 'work') { focus.cycles++; bell(528, 3); say(FOCUS.breakStart); startFocus('break'); }
      else { bell(660, 2); say(FOCUS.workStart); startFocus('work'); }
      if (subs.focus && subs.focus.classList.contains('open')) { renderFocus(el); stagger(el); }
    }
  }, 500);
}
function startFocus(phase) {
  const [w, b] = FOCUS_MODES[focus.mode], min = phase === 'work' ? w : b;
  focus.phase = phase; focus.endAt = Date.now() + min * 60000;
  notifyAt(new Date(focus.endAt), phase === 'work' ? 'Време за пауза' : 'Обратно към работа', phase === 'work' ? `${b} минути тиха пауза. Стани от екрана.` : 'Паузата свърши.', 'focus');
}
function stopFocus() { focus.phase = null; cancelNotify(); }

/* =================================================================== WALK */
function renderWalk(el) {
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Медитация при ходене</span><h1>Стъпка по стъпка</h1>
      <p class="lede">Гласът те води по време на разходка. Сложи слушалки или дръж телефона в ръка. Може да заключиш телефона, гласът продължава.</p>${infoLink('walk')}</header>
    <div class="chips wrap st">${[5, 10, 15].map(m => `<button class="chip press" type="button" data-wm="${m}" aria-pressed="${(S.walkMin || 10) === m}">${m} мин</button>`).join('')}</div>
    <div class="scard st" style="justify-items:center;text-align:center"><div class="clock" id="wkClock">${fmt((S.walkMin || 10) * 60)}</div><p class="prompt" id="wkTxt" style="min-height:3em">${esc(WALK.intro)}</p>
      <div class="fab-row">${fabHTML('wkGo')}</div></div></div>
    <div id="wkDim" style="position:fixed;inset:0;background:#000;opacity:0;pointer-events:none;transition:opacity 3s;z-index:4;display:grid;place-items:center;color:#555;font-size:.85rem">Докосни, за да видиш екрана</div>`;
  $$('[data-wm]', el).forEach(b => b.onclick = () => { S.walkMin = +b.dataset.wm; saveS(); $$('[data-wm]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); $('#wkClock', el).textContent = fmt(S.walkMin * 60); });
  $('#wkGo', el).onclick = () => { if (active && active.kind === 'walk') { stopActive(); return; } stopActive(); withMood('walk', () => runWalk(el)); };
}
function runWalk(el) {
  const total = (S.walkMin || 10) * 60, go = $('#wkGo', el), dim = $('#wkDim', el), T0 = performance.now();
  let stopped = false, k = 0, next = 25; go.classList.add('on'); beginSession('walk'); say(WALK.intro);
  const showDim = () => { dim.style.opacity = 0.92; dim.style.pointerEvents = 'auto'; };
  const dimT = setTimeout(showDim, 15000);
  dim.onclick = () => { dim.style.opacity = 0; dim.style.pointerEvents = 'none'; setTimeout(() => { if (!stopped) showDim(); }, 8000); };
  const iv = setInterval(() => {
    const el2 = (performance.now() - T0) / 1000; $('#wkClock', el).textContent = fmt(total - el2);
    if (el2 >= total) return finish(true);
    if (el2 >= next && total - el2 > 20) { const p = WALK.prompts[k++ % WALK.prompts.length]; $('#wkTxt', el).textContent = p; say(p); next += 50; }
  }, 500);
  const finish = done => {
    if (stopped) return; stopped = true; clearInterval(iv); clearTimeout(dimT); go.classList.remove('on'); dim.style.opacity = 0; dim.style.pointerEvents = 'none';
    $('#wkTxt', el).textContent = done ? WALK.end : WALK.intro; $('#wkClock', el).textContent = fmt(total);
    if (done) { bell(528, 3); say(WALK.end); endSession('walk'); }
    logSession((performance.now() - T0) / 1000);
  };
  active = { kind: 'walk', stop: () => finish(false) };
}

/* =================================================================== ROUTINES */
const WD = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Нд'];
function renderRoutines(el) {
  const list = store.get('tp.routines', []);
  const draft = el._draft || { kind: 'both', days: [1, 2, 3, 4, 5], at: '07:30', on: true };
  el._draft = draft;
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Рутини</span><h1>Кога да спреш за малко</h1><p class="lede">Избери практика, дни и час. Телефонът ще ти напомня, а с едно докосване започваш.</p></header>
    <div class="list st">${list.length ? list.map((r, i) => `<div class="setrow"><div class="tx"><b>${esc(ROUTINE_KINDS[r.kind][0])} · ${r.at}</b><span>${r.days.length === 7 ? 'всеки ден' : r.days.map(d => WD[d - 1]).join(', ')}</span></div>
      <button class="linkbtn" type="button" data-rdel="${i}">Изтрий</button><input class="switch" type="checkbox" data-ron="${i}" ${r.on ? 'checked' : ''}></div>`).join('') : '<div class="setrow"><div class="tx"><span>Още нямаш рутини. Добави първата отдолу.</span></div></div>'}</div>
    <div class="sect st"><span class="eyebrow">Нова рутина</span>
      <div class="chips wrap">${Object.entries(ROUTINE_KINDS).map(([k, v]) => `<button class="chip press" type="button" data-rk="${k}" aria-pressed="${draft.kind === k}">${v[0]}</button>`).join('')}</div>
      <div class="chips wrap">${WD.map((d, i) => `<button class="chip press" type="button" data-rd="${i + 1}" aria-pressed="${draft.days.includes(i + 1)}">${d}</button>`).join('')}</div>
      <div class="setrow" style="padding-inline:0"><div class="tx"><b>Час</b></div><input class="time" type="time" id="rAt" value="${draft.at}"></div>
      <button class="btn press" type="button" id="rAdd">Добави рутина</button></div></div>`;
  const save = async l => { store.set('tp.routines', l); const ok = await syncReminders(); if (!ok) toast('Разреши известията в настройките на телефона'); renderRoutines(el); stagger(el); };
  $$('[data-rk]', el).forEach(b => b.onclick = () => { draft.kind = b.dataset.rk; $$('[data-rk]', el).forEach(x => x.setAttribute('aria-pressed', String(x === b))); });
  $$('[data-rd]', el).forEach(b => b.onclick = () => { const d = +b.dataset.rd; draft.days = draft.days.includes(d) ? draft.days.filter(x => x !== d) : [...draft.days, d].sort(); b.setAttribute('aria-pressed', String(draft.days.includes(d))); });
  $('#rAt', el).onchange = e => { draft.at = e.target.value || '07:30'; };
  $('#rAdd', el).onclick = () => { if (!draft.days.length) { toast('Избери поне един ден'); return; } const l = store.get('tp.routines', []); l.push({ ...draft, days: [...draft.days] }); el._draft = null; save(l); toast('Рутината е добавена'); };
  $$('[data-ron]', el).forEach(i => i.onchange = () => { const l = store.get('tp.routines', []); l[+i.dataset.ron].on = i.checked; save(l); });
  $$('[data-rdel]', el).forEach(b => b.onclick = () => { if (b.dataset.sure) { const l = store.get('tp.routines', []); l.splice(+b.dataset.rdel, 1); save(l); } else { b.dataset.sure = 1; b.textContent = 'Сигурен ли си?'; } });
}

/* =================================================================== reminder routing */
function openFromReminder(go) {
  if (sub) closeSub(true);
  if (go === 'eyes-far') { goTab('eyes'); setTimeout(() => runEyes(views.eyes, EYES.findIndex(e => e.id === 'far'), true), 400); }
  else if (go === 'both') { chainNext = 'meditate'; goTab('breathe'); }
  else if (go === 'wimhof') { bSel.pat = 'wimhof'; goTab('breathe'); }
  else if (go === 'focus') openSub('focus');
  else if (['stretch', 'pmr', 'sleep'].includes(go)) openSub(go);
  else if (['breathe', 'meditate', 'eyes'].includes(go)) goTab(go);
  else goTab('breathe');
}


/* =================================================================== TODAY extras & review */
function todayExtras() {
  const done = store.get('tp.prog', {}), next = PROGRAM.find(p => !done[p.d]), n = Object.keys(done).length;
  const ml = store.get('tp.moodlog', []).slice(-12);
  let out = '';
  if (next) out += `<button class="next press st" type="button" id="tdProg"><span class="eyebrow">Следваща стъпка · 7 дни за начало</span><b>Ден ${next.d}: ${esc(next.t)}</b><span class="go" aria-hidden="true">${I.play}</span><span class="s">${esc(next.s)}</span><span class="segs" aria-label="${n} от 7">${PROGRAM.map(p => `<i class="${done[p.d] ? 'd' : p.d === next.d ? 'n' : ''}"></i>`).join('')}</span></button>`;
  if (ml.length >= 2) {
    const avg = ml.reduce((a, x) => a + (x.a - x.b), 0) / ml.length;
    out += `<div class="card st"><div style="display:flex;justify-content:space-between;align-items:baseline"><h3>Как ти помагат практиките</h3><span class="small muted">последни ${ml.length}</span></div>
      <div class="week">${ml.map(x => `<div><i style="height:${8 + x.b * 10}px;background:var(--line)"></i></div><div><i style="height:${8 + x.a * 10}px"></i></div>`).join('')}</div>
      <p class="small muted">${avg > 0.2 ? `Средно се чувстваш с ${avg.toFixed(1)} степени по-добре след практика.` : avg < -0.2 ? 'Последните практики не помагат особено. Пробвай друга техника.' : 'Настроението остава почти същото. Дай си време.'} Сиво: преди, цветно: след.</p></div>`;
  }
  return out;
}
function renderReview(el) {
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Дневник</span><h1>Вечерен преглед</h1><p class="lede">Три кратки въпроса преди сън. Пиши колкото искаш, дори само една дума.</p></header>
    <div class="chips wrap st"><button class="chip press" type="button" id="rvBack">Три добри неща</button><button class="chip press" type="button" aria-pressed="true">Вечерен преглед</button></div>
    <form class="view-in st" id="rvForm" style="gap:18px">${REVIEW_Q.map((q, i) => `<div class="field"><label for="rv${i}">${q}</label><textarea class="inp" id="rv${i}"></textarea></div>`).join('')}
      <button class="btn press" type="submit">Запази</button></form></div>`;
  $('#rvBack', el).onclick = () => { el._mode = ''; renderJournal(el); stagger(el); };
  $('#rvForm', el).addEventListener('submit', e => {
    e.preventDefault(); const r = REVIEW_Q.map((_, i) => $('#rv' + i, el).value.trim());
    if (!r.some(Boolean)) { toast('Напиши поне един отговор'); return; }
    const l = store.get('tp.journal', []); l.unshift({ t: Date.now(), m: null, g: [], k: '', r }); store.set('tp.journal', l);
    logSession(60); toast('Записано. Лека нощ.'); el._mode = ''; renderJournal(el); stagger(el);
  });
}


/* =================================================================== INFO: „За какво помага“ */
function infoLink(key) { return INFO[key] ? `<button class="infolink press" type="button" data-info="${key}">${I.info}За какво помага</button>` : ''; }
document.addEventListener('click', e => {
  const b = e.target.closest('[data-info]'); if (!b) return;
  const x = INFO[b.dataset.info]; if (!x) return;
  openSheet(`<span class="eyebrow">За какво помага</span><h2>${esc(x.t)}</h2><p class="lede">${esc(x.what)}</p>
    <ul class="helps">${x.helps.map(h => `<li>${esc(h)}</li>`).join('')}</ul>
    ${x.tip ? `<p class="small"><b>Съвет:</b> ${esc(x.tip)}</p>` : ''}${x.caution ? `<p class="note">${esc(x.caution)}</p>` : ''}
    <button class="btn press" type="button" id="infoOk">Разбрах</button>`, el => { $('#infoOk', el).onclick = closeSheet; });
});
onBgStop(() => stopActive());

/* =================================================================== BRAIN: памет и внимание */
const GAMES = [
  ['schulte', 'Таблица на Шулте', 'Числата от 1 до 25 по ред', I.grid],
  ['seq', 'Запомни реда', 'Повтори светлините, всяко ниво е по-дълго', I.brain],
  ['nback', 'N назад', 'Натисни, когато мястото се повтаря', I.target],
  ['stroop', 'Цвят или дума', 'Избери цвета, не думата', I.palette],
  ['pairs', 'Двойки', 'Обърни картите и намери еднаквите', I.cards],
];
const best = (k, v, lower) => { const b = store.get('tp.best', {}); if (v != null && (b[k] == null || (lower ? v < b[k] : v > b[k]))) { b[k] = v; store.set('tp.best', b); return true; } return false; };
const getBest = k => store.get('tp.best', {})[k];
let brainCleanup = null;
function renderBrain(el) {
  if (brainCleanup) { brainCleanup(); brainCleanup = null; }
  $('#toast').hidden = true;
  const g = el._game;
  if (g) return BRAIN_GAMES[g](el);
  el.innerHTML = `<div class="view-in">${backBtn()}
    <header class="head st"><span class="eyebrow">Ум</span><h1>Памет и внимание</h1>
      <p class="lede">Кратки игри от 1 до 3 минути. Прави ги спокойно, с внимание, а не на бързо.</p>${infoLink('brain')}</header>
    <div class="list st">${GAMES.map(([k, t, s, ic]) => { const b = getBest(k); return `<button class="rowbtn press" type="button" data-game="${k}"><span class="ic">${ic}</span><span class="tx"><b>${t}</b><span>${s}${b != null ? ' · рекорд ' + fmtBest(k, b) : ''}</span></span>${I.chev.replace('<svg', '<svg class="chev"')}</button>`; }).join('')}</div></div>`;
  $$('[data-game]', el).forEach(b => b.onclick = () => { el._game = b.dataset.game; renderBrain(el); stagger(el); enter(el); });
}
function fmtBest(k, v) { return k === 'schulte' ? (v / 10).toFixed(1) + ' с' : k === 'seq' ? 'ниво ' + v : k === 'nback' ? v + '%' : k === 'stroop' ? v + ' верни' : v + ' хода'; }
const gameHead = (t, sub, key) => `<button class="back press" type="button" data-gback>${I.back}<span>Игри</span></button>
  <header class="head st"><span class="eyebrow">Ум</span><h1>${t}</h1><p class="lede">${sub}</p>${infoLink(key)}</header>`;
function bindGameBack(el) { $('[data-gback]', el).onclick = () => { el._game = null; renderBrain(el); stagger(el); enter(el); }; }
const shuffle = a => { for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [a[i], a[j]] = [a[j], a[i]]; } return a; };
const shake = b => { b.classList.remove('shake'); void b.offsetWidth; b.classList.add('shake'); };

const BRAIN_GAMES = {
  /* ---- Шулте ---- */
  schulte(el) {
    const n = 25, nums = shuffle(Array.from({ length: n }, (_, i) => i + 1));
    let next = 1, t0 = 0, iv = 0;
    el.innerHTML = `<div class="view-in">${gameHead('Таблица на Шулте', 'Гледай центъра на таблицата и намирай числата от 1 до 25 по ред, без да местиш много погледа.', 'schulte')}
      <div class="gbar st"><span>Следващо: <b id="scNext">1</b></span><span class="num" id="scTime">0.0 с</span></div>
      <div class="ggrid st" style="grid-template-columns:repeat(5,1fr)">${nums.map(x => `<button class="gcell press" type="button" data-n="${x}">${x}</button>`).join('')}</div>
      <p class="small muted center st">${getBest('schulte') != null ? 'Рекорд: ' + fmtBest('schulte', getBest('schulte')) : 'Таймерът тръгва с първото докосване.'}</p></div>`;
    bindGameBack(el);
    $$('[data-n]', el).forEach(b => b.onclick = () => {
      const x = +b.dataset.n;
      if (x !== next) { shake(b); cueHaptic(); return; }
      if (next === 1) { t0 = performance.now(); iv = setInterval(() => { $('#scTime', el).textContent = ((performance.now() - t0) / 1000).toFixed(1) + ' с'; }, 100); }
      b.classList.add('done'); tone(440 + next * 12, 0.15, 0.03); next++;
      $('#scNext', el).textContent = next <= n ? next : '✓';
      if (next > n) {
        clearInterval(iv); const t = Math.round((performance.now() - t0) / 100), rec = best('schulte', t, true);
        bell(528, 2); logSession(t / 10);
        $('#scTime', el).textContent = (t / 10).toFixed(1) + ' с';
        toast(rec ? `Нов рекорд: ${(t / 10).toFixed(1)} с` : `Време: ${(t / 10).toFixed(1)} с`, 'Пак', () => { renderBrain(el); stagger(el); }, 8000);
      }
    });
    brainCleanup = () => clearInterval(iv);
  },

  /* ---- Запомни реда ---- */
  seq(el) {
    let seq = [], pos = 0, level = 0, busy = true, timers = [];
    const TONES = [262, 294, 330, 349, 392, 440, 494, 523, 587];
    el.innerHTML = `<div class="view-in">${gameHead('Запомни реда', 'Гледай кои квадратчета светват и ги натисни в същия ред.', 'seq')}
      <div class="gbar st"><span>Ниво: <b id="sqLvl">0</b></span><span id="sqMsg">Гледай…</span></div>
      <div class="ggrid sq st" style="grid-template-columns:repeat(3,1fr)">${Array.from({ length: 9 }, (_, i) => `<button class="gcell tile press" type="button" data-t="${i}" aria-label="Квадрат ${i + 1}"></button>`).join('')}</div>
      <div class="center st"><button class="btn press" type="button" id="sqGo">Започни</button></div></div>`;
    bindGameBack(el);
    const tiles = $$('[data-t]', el);
    const flash = (i, ms = 420) => { tiles[i].classList.add('lit'); tone(TONES[i], 0.3, 0.05); timers.push(setTimeout(() => tiles[i].classList.remove('lit'), ms)); };
    const play = () => {
      busy = true; pos = 0; $('#sqMsg', el).textContent = 'Гледай…';
      seq.forEach((t, k) => timers.push(setTimeout(() => flash(t), 700 + k * 650)));
      timers.push(setTimeout(() => { busy = false; $('#sqMsg', el).textContent = 'Твой ред'; }, 700 + seq.length * 650));
    };
    const nextLevel = () => { level++; $('#sqLvl', el).textContent = level; seq.push(Math.floor(Math.random() * 9)); play(); };
    $('#sqGo', el).onclick = () => { $('#sqGo', el).hidden = true; seq = [Math.floor(Math.random() * 9), Math.floor(Math.random() * 9)]; level = 1; $('#sqLvl', el).textContent = 1; play(); };
    tiles.forEach(b => b.onclick = () => {
      if (busy) return; const i = +b.dataset.t; flash(i, 200);
      if (i !== seq[pos]) {
        busy = true; shake(b); cueHaptic(); const done = level - 1, rec = best('seq', done);
        if (done > 0) logSession(done * 6);
        $('#sqMsg', el).textContent = 'Грешка'; toast(rec ? `Нов рекорд: ниво ${done}` : `Стигна до ниво ${done}`, 'Пак', () => { renderBrain(el); stagger(el); }, 8000);
        return;
      }
      pos++; if (pos === seq.length) { busy = true; $('#sqMsg', el).textContent = 'Браво'; timers.push(setTimeout(nextLevel, 700)); }
    });
    brainCleanup = () => timers.forEach(clearTimeout);
  },

  /* ---- N назад ---- */
  nback(el) {
    const N = store.get('tp.nb', 2), TRIALS = 20 + N, STEP = 2500;
    let hist = [], k = 0, iv = 0, hits = 0, misses = 0, fa = 0, pressed = false, running = false;
    el.innerHTML = `<div class="view-in">${gameHead('N назад', `Квадратче светва на различни места. Натисни „Съвпада“, когато е на същото място като преди ${N} ${N === 1 ? 'ход' : 'хода'}.`, 'nback')}
      <div class="chips wrap st">${[1, 2, 3].map(x => `<button class="chip press" type="button" data-nb="${x}" aria-pressed="${x === N}">${x} назад</button>`).join('')}</div>
      <div class="gbar st"><span>Ход <b id="nbK">0</b> от ${TRIALS}</span><span id="nbMsg">&nbsp;</span></div>
      <div class="ggrid sq st" style="grid-template-columns:repeat(3,1fr)">${Array.from({ length: 9 }, (_, i) => `<div class="gcell tile" data-c="${i}"></div>`).join('')}</div>
      <div class="center st"><button class="btn press" type="button" id="nbGo">Започни</button></div></div>`;
    bindGameBack(el);
    $$('[data-nb]', el).forEach(b => b.onclick = () => { if (running) return; store.set('tp.nb', +b.dataset.nb); renderBrain(el); stagger(el); });
    const cells = $$('[data-c]', el);
    const isMatch = i => i >= N && hist[i] === hist[i - N];
    const step = () => {
      if (k > 0) { const prev = k - 1; if (isMatch(prev) && !pressed) misses++; }
      if (k >= TRIALS) return end();
      pressed = false;
      // около 30% съвпадения
      let pos = Math.floor(Math.random() * 9);
      if (k >= N && Math.random() < 0.3) pos = hist[k - N]; else if (k >= N && pos === hist[k - N]) pos = (pos + 1 + Math.floor(Math.random() * 8)) % 9;
      hist.push(pos); cells.forEach(c => c.classList.remove('lit')); void cells[pos].offsetWidth; cells[pos].classList.add('lit');
      setTimeout(() => cells[pos].classList.remove('lit'), 900);
      $('#nbK', el).textContent = k + 1; k++;
    };
    const end = () => {
      clearInterval(iv); running = false; const targets = hist.filter((_, i) => isMatch(i)).length;
      const acc = Math.max(0, Math.round(100 * (hits - fa * 0.5) / Math.max(1, targets))), rec = best('nback' + N, acc);
      if (N === 2) best('nback', acc);
      logSession((TRIALS * STEP) / 1000);
      $('#nbMsg', el).textContent = `${hits} от ${targets} · ${fa} излишни`;
      $('#nbGo', el).textContent = 'Пак'; $('#nbGo', el).hidden = false; $('#nbGo', el).onclick = () => { renderBrain(el); stagger(el); };
      $('#nbMatch', el) && ($('#nbMatch', el).hidden = true);
      toast(`${rec ? 'Нов рекорд: ' : 'Точност: '}${acc}%`);
    };
    $('#nbGo', el).onclick = () => {
      running = true; $('#nbGo', el).hidden = true;
      el.querySelector('.view-in').insertAdjacentHTML('beforeend', '<div class="center"><button class="btn press" type="button" id="nbMatch" style="min-width:60%;padding:18px">Съвпада</button></div>');
      $('#nbMatch', el).onclick = () => {
        if (!running || pressed || k === 0) return; pressed = true; const cur = k - 1;
        if (isMatch(cur)) { hits++; $('#nbMsg', el).textContent = 'Вярно'; tone(660, 0.2, 0.05); } else { fa++; $('#nbMsg', el).textContent = 'Не съвпада'; cueHaptic(); }
      };
      step(); iv = setInterval(step, STEP);
    };
    brainCleanup = () => clearInterval(iv);
  },

  /* ---- Цвят или дума (Струп) ---- */
  stroop(el) {
    const C = [['ЧЕРВЕНО', '#E0574F'], ['СИНЬО', '#4C8DF0'], ['ЗЕЛЕНО', '#3FAE6A'], ['ЖЪЛТО', '#E8B931']];
    let ok = 0, bad = 0, cur = null, t0 = 0, iv = 0, times = [], shown = 0, running = false;
    el.innerHTML = `<div class="view-in">${gameHead('Цвят или дума', 'Натисни бутона с <b>цвета</b>, с който е изписана думата, а не това, което пише. 45 секунди.', 'stroop')}
      <div class="gbar st"><span>Верни: <b id="stOk">0</b> · грешни: <b id="stBad">0</b></span><span class="num" id="stT">0:45</span></div>
      <div class="stroop st" id="stWord">Готов ли си?</div>
      <div class="ggrid st" style="grid-template-columns:repeat(2,1fr)">${C.map(([n, c], i) => `<button class="gcell press" type="button" data-sc="${i}" style="font-size:.95rem;aspect-ratio:auto;padding:18px 10px"><i style="display:inline-block;width:12px;height:12px;border-radius:50%;background:${c};margin-right:8px"></i>${n.charAt(0) + n.slice(1).toLowerCase()}</button>`).join('')}</div>
      <div class="center st"><button class="btn press" type="button" id="stGo">Започни</button></div></div>`;
    bindGameBack(el);
    const nextWord = () => {
      const w = Math.floor(Math.random() * 4); let ink = Math.floor(Math.random() * 4); if (Math.random() < 0.75 && ink === w) ink = (ink + 1 + Math.floor(Math.random() * 3)) % 4;
      cur = ink; shown = performance.now(); const el2 = $('#stWord', el); el2.textContent = C[w][0]; el2.style.color = C[ink][1];
      el2.classList.remove('pop'); void el2.offsetWidth; el2.classList.add('pop');
    };
    $('#stGo', el).onclick = () => {
      $('#stGo', el).hidden = true; running = true; t0 = performance.now(); nextWord();
      iv = setInterval(() => {
        const left = 45 - (performance.now() - t0) / 1000; $('#stT', el).textContent = fmt(left);
        if (left <= 0) {
          clearInterval(iv); running = false; const avg = times.length ? Math.round(times.reduce((a, b) => a + b, 0) / times.length) : 0, rec = best('stroop', ok);
          logSession(45); $('#stWord', el).style.color = ''; $('#stWord', el).textContent = `${ok} верни`;
          toast(`${rec ? 'Нов рекорд! ' : ''}${ok} верни, средно ${(avg / 1000).toFixed(2)} с`, 'Пак', () => { renderBrain(el); stagger(el); }, 8000);
        }
      }, 200);
    };
    $$('[data-sc]', el).forEach(b => b.onclick = () => {
      if (!running) return;
      if (+b.dataset.sc === cur) { ok++; times.push(performance.now() - shown); tone(600, 0.12, 0.03); } else { bad++; shake(b); cueHaptic(); }
      $('#stOk', el).textContent = ok; $('#stBad', el).textContent = bad; nextWord();
    });
    brainCleanup = () => clearInterval(iv);
  },

  /* ---- Двойки ---- */
  pairs(el) {
    const icons = [I.wave, I.moon, I.eyes, I.ground, I.snow, I.music, I.walk, I.heart];
    const deck = shuffle([...icons.keys(), ...icons.keys()]);
    let open = [], moves = 0, found = 0, lock = false;
    el.innerHTML = `<div class="view-in">${gameHead('Двойки', 'Обръщай по две карти. Запомняй къде какво има и намери всички 8 двойки с възможно най-малко ходове.', 'pairs')}
      <div class="gbar st"><span>Ходове: <b id="prM">0</b></span><span>Двойки: <b id="prF">0</b> от 8</span></div>
      <div class="ggrid st" style="grid-template-columns:repeat(4,1fr)">${deck.map((x, i) => `<button class="gcell card2 press" type="button" data-pc="${i}"><span class="face">${icons[x]}</span></button>`).join('')}</div>
      <p class="small muted center st">${getBest('pairs') != null ? 'Рекорд: ' + getBest('pairs') + ' хода' : '&nbsp;'}</p></div>`;
    bindGameBack(el);
    const t0 = performance.now();
    $$('[data-pc]', el).forEach(b => b.onclick = () => {
      if (lock || b.classList.contains('up') || b.classList.contains('done')) return;
      b.classList.add('up'); tone(500, 0.1, 0.03); open.push(b);
      if (open.length < 2) return;
      moves++; $('#prM', el).textContent = moves;
      const [a, c] = open; open = [];
      if (deck[+a.dataset.pc] === deck[+c.dataset.pc]) {
        a.classList.add('done'); c.classList.add('done'); found++; $('#prF', el).textContent = found; tone(700, 0.25, 0.05);
        if (found === 8) { const rec = best('pairs', moves, true); bell(528, 2); logSession((performance.now() - t0) / 1000); toast(rec ? `Нов рекорд: ${moves} хода` : `${moves} хода`, 'Пак', () => { renderBrain(el); stagger(el); }, 8000); }
      } else { lock = true; setTimeout(() => { a.classList.remove('up'); c.classList.remove('up'); lock = false; }, 800); }
    });
  },
};

/* ---------- registries & boot ---------- */
const RENDER = { today: renderToday, breathe: renderBreathe, meditate: renderMeditate, eyes: renderEyes, more: renderMore };
const SUBR = { brain: renderBrain, stretch: renderStretch, ground: renderGround, journal: renderJournal, settings: renderSettings, pmr: renderPMR, sounds: renderSounds, sleep: renderSleep, program: renderProgram, bolt: renderBolt, cold: renderCold, focus: renderFocus, walk: renderWalk, routines: renderRoutines };

goTab('today');
appReady();
loadVoices().then(() => saveS());
loadPhoneVoices();
checkTTS();
syncReminders();
onReminderTap(openFromReminder);
async function autoCheck() { if (S.autoUpd && isNative && !active) { upd.auto = true; await checkUpdate(); upd.auto = false; } }
setTimeout(autoCheck, 2500);
onResume(() => { if (tab === 'today' && !sub) RENDER.today(views.today); });
document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible' && active) awake(true); });
