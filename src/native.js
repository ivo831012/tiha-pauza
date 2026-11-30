// Тънък слой над Android функциите. В браузър всичко има безопасен резервен вариант,
// за да може интерфейсът да се пробва и без телефон.
import { Capacitor, CapacitorHttp } from '@capacitor/core';
import { Haptics, ImpactStyle } from '@capacitor/haptics';
import { TextToSpeech } from '@capacitor-community/text-to-speech';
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
const DEF = { sound: true, voice: true, vib: true, tap: true, theme: 'system', autoUpd: true,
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
export function testVibration() { Haptics.vibrate({ duration: 220 }).catch(() => {}); setTimeout(() => breathHaptic('out'), 600); }

/* ---------- voice ---------- */
export const voice = { ok: null };
export async function checkVoice() {
  try { const r = await TextToSpeech.isLanguageSupported({ lang: 'bg-BG' }); voice.ok = !!r.supported; }
  catch { voice.ok = false; }
  return voice.ok;
}
export function say(text, force = false) {
  if ((!S.voice && !force) || !text) return;
  TextToSpeech.speak({ text, lang: 'bg-BG', rate: 0.88, pitch: 1.0, volume: 1.0, queueStrategy: 0 }).catch(() => {});
}
export function hush() { TextToSpeech.stop().catch(() => {}); }
export function installVoice() { TextToSpeech.openInstall().catch(() => {}); }

/* ---------- screen awake ---------- */
export function awake(on) { (on ? KeepAwake.keepAwake() : KeepAwake.allowSleep()).catch(() => {}); }

/* ---------- reminders ---------- */
const DAILY_ID = 1000, EYES_BASE = 3000;
async function ensurePerm() {
  try { let p = await LocalNotifications.checkPermissions(); if (p.display !== 'granted') p = await LocalNotifications.requestPermissions(); return p.display === 'granted'; }
  catch { return false; }
}
export async function syncReminders() {
  if (!isNative) return true;
  try {
    const pend = await LocalNotifications.getPending();
    if (pend.notifications.length) await LocalNotifications.cancel({ notifications: pend.notifications.map(n => ({ id: n.id })) });
    if (!S.daily && !S.eyes) return true;
    if (!(await ensurePerm())) return false;
    const list = [];
    if (S.daily) {
      const [h, m] = S.dailyAt.split(':').map(Number);
      list.push({ id: DAILY_ID, title: 'Тиха пауза', body: 'Време е за няколко спокойни вдишвания.', schedule: { on: { hour: h, minute: m }, allowWhileIdle: true } });
    }
    if (S.eyes) {
      let i = 0;
      for (let h = S.eyesFrom; h < S.eyesTo; h++) for (const m of [20, 40, 0]) {
        const hh = m === 0 ? h + 1 : h; if (hh > S.eyesTo) continue;
        list.push({ id: EYES_BASE + i++, title: 'Почивка за очите', body: '20-20-20: погледни нещо далеч за 20 секунди.', schedule: { on: { hour: hh, minute: m }, allowWhileIdle: true } });
      }
    }
    await LocalNotifications.schedule({ notifications: list });
    return true;
  } catch { return false; }
}
export function onReminderTap(fn) {
  if (!isNative) return;
  LocalNotifications.addListener('localNotificationActionPerformed', e => fn(e.notification.id >= EYES_BASE ? 'eyes' : 'daily')).catch(() => {});
}

/* ---------- app lifecycle ---------- */
export function onBack(fn) { if (isNative) App.addListener('backButton', fn).catch(() => {}); }
export function minimize() { App.minimizeApp().catch(() => {}); }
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
      const b = await CapacitorUpdater.download({ url: `${REL}/download/${m.tag}/web.zip`, version: String(m.web) });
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
