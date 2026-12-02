// Тънък слой над Android функциите. В браузър всичко има безопасен резервен вариант,
// за да може интерфейсът да се пробва и без телефон.
import { Capacitor, CapacitorHttp, registerPlugin } from '@capacitor/core';
import { Haptics, ImpactStyle } from '@capacitor/haptics';
import { KeepAwake } from '@capacitor-community/keep-awake';
import { LocalNotifications } from '@capacitor/local-notifications';
import { App } from '@capacitor/app';
import { Browser } from '@capacitor/browser';
import { CapacitorUpdater } from '@capgo/capacitor-updater';

export const isNative = Capacitor.isNativePlatform();
export const WEB_VERSION = __WEB_VERSION__;
export const NATIVE_VERSION = __NATIVE_VERSION__;
const REPO = 'ivo831012/tiha-pauza';
const REL = `https://github.com/${REPO}/releases`;

/* ---------- settings ---------- */
const DEF = { sound: true, voice: true, vib: true, tap: true, palette: 'auto', anim: 'flower', voiceId: 'phone', autoUpd: true, mood: true, voiceRate: 1.0, ttsVoice: '',
  daily: false, dailyAt: '08:30', eyes: false, eyesFrom: 9, eyesTo: 18 };
export const store = {
  get(k, d) { try { const v = localStorage.getItem(k); return v ? JSON.parse(v) : d; } catch { return d; } },
  set(k, v) { try { localStorage.setItem(k, JSON.stringify(v)); } catch {} },
};
export const S = Object.assign({}, DEF, store.get('tp.set', {}));
export const saveS = () => store.set('tp.set', S);

/* ---------- sound (Web Audio bells) ---------- */
let actx = null;
export function ac() {
  if (!actx) { try { actx = new (window.AudioContext || window.webkitAudioContext)(); } catch {} }
  if (actx && actx.state === 'suspended') actx.resume();
  return actx;
}
export function bell(freq = 528, dur = 3, vol = 0.22) {
  const a = ac(); if (!a || !S.sound) return; const t = a.currentTime;
  [[1, 1], [2.76, 0.35], [5.4, 0.12]].forEach(([m, v], i) => {
    const o = a.createOscillator(), g = a.createGain(); o.type = 'sine'; o.frequency.value = freq * m;
    g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(vol * v, t + 0.008);
    g.gain.exponentialRampToValueAtTime(0.0001, t + dur / (i + 1)); o.connect(g).connect(a.destination); o.start(t); o.stop(t + dur);
  });
}
export function tone(freq, dur = 0.5, vol = 0.06) {
  const a = ac(); if (!a || !S.sound) return; const t = a.currentTime, o = a.createOscillator(), g = a.createGain();
  o.type = 'sine'; o.frequency.value = freq; g.gain.setValueAtTime(0, t); g.gain.linearRampToValueAtTime(vol, t + 0.05);
  g.gain.exponentialRampToValueAtTime(0.0001, t + dur); o.connect(g).connect(a.destination); o.start(t); o.stop(t + dur);
}

/* ---------- haptics ---------- */
export function tapHaptic() { if (S.tap) Haptics.impact({ style: ImpactStyle.Light }).catch(() => {}); }
export function breathHaptic(kind) {
  if (!S.vib) return;
  if (kind === 'in') Haptics.vibrate({ duration: 220 }).catch(() => {});
  else if (kind === 'out') { Haptics.impact({ style: ImpactStyle.Heavy }).catch(() => {}); setTimeout(() => Haptics.impact({ style: ImpactStyle.Heavy }).catch(() => {}), 170); }
  else Haptics.impact({ style: ImpactStyle.Light }).catch(() => {});
}
export function cueHaptic() { if (S.vib) Haptics.impact({ style: ImpactStyle.Medium }).catch(() => {}); }
export function testVibration() { Haptics.vibrate({ duration: 220 }).catch(() => {}); setTimeout(() => breathHaptic('out'), 600); }

/* ---------- работа при заключен екран (собствен Android модул) ---------- */
const BgSession = registerPlugin('BackgroundSession');
let bgOn = false;
export function bgStart(title, text) { if (!isNative) return; bgOn = true; BgSession.start({ title, text }).catch(() => { bgOn = false; }); }
export function bgStop() { if (!isNative || !bgOn) return; bgOn = false; BgSession.stop().catch(() => {}); }
export function onBgStop(fn) { if (isNative) BgSession.addListener('stop', () => { bgOn = false; fn(); }).catch(() => {}); }

/* ---------- screen awake ---------- */
export function awake(on) { (on ? KeepAwake.keepAwake() : KeepAwake.allowSleep()).catch(() => {}); }

/* ---------- reminders ----------
   id 1000 – ежедневно, 3000+ – очи 20-20-20, 5000+ – рутини, 9001/9002 – фокус таймер */
const DAILY_ID = 1000, EYES_BASE = 3000, ROUT_BASE = 5000, FOCUS_ID = 9001;
export const ROUTINE_KINDS = {
  breathe: ['Дишане', 'Време е за няколко спокойни вдишвания.'],
  meditate: ['Медитация', 'Време е за медитация. Седни удобно.'],
  both: ['Дишане и медитация', 'Няколко вдишвания, после медитация.'],
  eyes: ['Очи', 'Почивка за очите: 3½ минути.'],
  stretch: ['Разтягане', 'Време е да раздвижиш врата и раменете.'],
  wimhof: ['Wim Hof', 'Време е за дишане по метода на Wim Hof.'],
  pmr: ['Мускулна релаксация', 'Време е да отпуснеш тялото.'],
  sleep: ['Заспиване', 'Време е да се подготвиш за сън.'],
};
export async function ensurePerm() {
  try { let p = await LocalNotifications.checkPermissions(); if (p.display !== 'granted') p = await LocalNotifications.requestPermissions(); return p.display === 'granted'; }
  catch { return false; }
}
export async function syncReminders() {
  if (!isNative) return true;
  try {
    const pend = await LocalNotifications.getPending();
    const old = pend.notifications.filter(n => n.id < 9000);
    if (old.length) await LocalNotifications.cancel({ notifications: old.map(n => ({ id: n.id })) });
    const routines = store.get('tp.routines', []).filter(r => r.on && r.days.length);
    if (!S.daily && !S.eyes && !routines.length) return true;
    if (!(await ensurePerm())) return false;
    const list = [];
    if (S.daily) {
      const [h, m] = S.dailyAt.split(':').map(Number);
      list.push({ id: DAILY_ID, title: 'Тиха пауза', body: 'Време е за няколко спокойни вдишвания.', extra: { go: 'breathe' }, schedule: { on: { hour: h, minute: m }, allowWhileIdle: true } });
    }
    if (S.eyes) {
      let i = 0;
      for (let h = S.eyesFrom; h < S.eyesTo; h++) for (const m of [20, 40, 0]) {
        const hh = m === 0 ? h + 1 : h; if (hh > S.eyesTo) continue;
        list.push({ id: EYES_BASE + i++, title: 'Почивка за очите', body: '20-20-20: погледни нещо далеч за 20 секунди.', extra: { go: 'eyes-far' }, schedule: { on: { hour: hh, minute: m }, allowWhileIdle: true } });
      }
    }
    routines.forEach((r, ri) => {
      const [h, m] = r.at.split(':').map(Number), k = ROUTINE_KINDS[r.kind] || ROUTINE_KINDS.breathe;
      // дни: 1 = понеделник … 7 = неделя; в Android известията 1 = неделя
      r.days.forEach(d => list.push({ id: ROUT_BASE + ri * 10 + d, title: 'Тиха пауза · ' + k[0], body: k[1], extra: { go: r.kind },
        schedule: { on: { weekday: (d % 7) + 1, hour: h, minute: m }, allowWhileIdle: true } }));
    });
    if (list.length) await LocalNotifications.schedule({ notifications: list });
    return true;
  } catch { return false; }
}
export async function notifyAt(when, title, body, go) {
  if (!isNative) return;
  try { if (!(await ensurePerm())) return; await LocalNotifications.schedule({ notifications: [{ id: FOCUS_ID, title, body, extra: { go }, schedule: { at: when, allowWhileIdle: true } }] }); } catch {}
}
export function cancelNotify() { if (isNative) LocalNotifications.cancel({ notifications: [{ id: FOCUS_ID }] }).catch(() => {}); }
export function onReminderTap(fn) {
  if (!isNative) return;
  LocalNotifications.addListener('localNotificationActionPerformed', e => fn((e.notification.extra && e.notification.extra.go) || (e.notification.id >= EYES_BASE && e.notification.id < ROUT_BASE ? 'eyes-far' : 'breathe'))).catch(() => {});
}

/* ---------- app lifecycle ---------- */
export function onBack(fn) { if (isNative) App.addListener('backButton', fn).catch(() => {}); }
export function minimize() { App.minimizeApp().catch(() => {}); }
export function exitApp() { if (isNative) App.exitApp().catch(() => {}); }
export function onResume(fn) { if (isNative) App.addListener('resume', fn).catch(() => {}); }

/* ---------- updates ----------
   Всяко издание в GitHub има version.json, web.zip и tiha-pauza.apk.
   • Ако се е сменила само уеб частта (интерфейс, текстове, упражнения) – приложението
     сваля web.zip и се обновява само, без нов APK.
   • Ако се е сменила Android частта (нови разрешения или модули) – предлага нов APK. */
export const upd = { state: 'idle', remote: null, bundle: null, progress: 0, error: '' };
let updListeners = [];
export const onUpd = fn => updListeners.push(fn);
const emit = () => updListeners.forEach(f => f(upd));

export async function appReady() { if (isNative) { try { await CapacitorUpdater.notifyAppReady(); } catch {} } }
if (isNative) CapacitorUpdater.addListener('download', e => { upd.progress = e.percent || 0; emit(); }).catch(() => {});

export async function checkUpdate() {
  if (!isNative) { upd.state = 'web'; emit(); return upd; }
  if (upd.state === 'checking' || upd.state === 'downloading') return upd;
  upd.state = 'checking'; upd.error = ''; emit();
  try {
    const r = await CapacitorHttp.get({ url: `${REL}/latest/download/version.json?t=${Date.now()}`, responseType: 'text' });
    if (r.status >= 400) throw new Error('Няма публикувано издание (HTTP ' + r.status + ')');
    const m = typeof r.data === 'string' ? JSON.parse(r.data) : r.data;
    upd.remote = m;
    let nativeLocal = NATIVE_VERSION;
    try { nativeLocal = parseInt((await App.getInfo()).build, 10) || NATIVE_VERSION; } catch {}
    if (m.native > nativeLocal) { upd.state = 'apk'; emit(); return upd; }
    if (m.native === nativeLocal && m.web > WEB_VERSION) {
      upd.state = 'downloading'; upd.progress = 0; emit();
      if (!m.checksum) throw new Error('Изданието няма контролна сума');
      const b = await CapacitorUpdater.download({ url: `${REL}/download/${m.tag}/web.zip`, version: `${m.native}.${m.web}.0`, checksum: m.checksum });
      upd.bundle = b;
      await CapacitorUpdater.next({ id: b.id });
      upd.state = 'ready'; emit(); return upd;
    }
    upd.state = 'latest'; emit(); return upd;
  } catch (e) {
    upd.state = 'error'; upd.error = (e && e.message) || 'Няма връзка'; emit(); return upd;
  }
}
export async function applyUpdate() {
  if (upd.bundle) { try { await CapacitorUpdater.set({ id: upd.bundle.id }); } catch (e) { upd.state = 'error'; upd.error = 'Не успях да приложа обновлението'; emit(); } }
}
export function openApkDownload() { Browser.open({ url: `${REL}/latest/download/tiha-pauza.apk` }).catch(() => {}); }
export function openReleases() { Browser.open({ url: `${REL}` }).catch(() => {}); }
