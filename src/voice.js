// Гласово водене. Ако е избран записан глас (пакет в www/voices/<id>/), се пускат
// готовите аудио файлове; за изречение без запис – и при „Гласът на телефона“ – се ползва
// синтезът на реч на Android.
import { TextToSpeech } from '@capacitor-community/text-to-speech';
import { S } from './native.js';
import { phraseKey } from './phrases.js';

export const PHONE = { id: 'phone', name: 'Гласът на телефона', desc: 'Синтез на реч от Android' };
export const voices = { list: [PHONE], packs: {} };
export const tts = { ok: null, voices: [] };

export async function loadVoices() {
  try {
    const r = await fetch('voices/index.json', { cache: 'no-store' });
    if (r.ok) {
      const idx = await r.json();
      for (const v of idx) {
        try { const k = await (await fetch(`voices/${v.id}/index.json`, { cache: 'no-store' })).json(); voices.packs[v.id] = new Set(k); voices.list.push(v); } catch {}
      }
    }
  } catch {}
  if (S.voiceId !== 'phone' && !voices.packs[S.voiceId]) S.voiceId = 'phone';
  return voices.list;
}
export async function checkTTS() {
  try { const r = await TextToSpeech.isLanguageSupported({ lang: 'bg-BG' }); tts.ok = !!r.supported; } catch { tts.ok = false; }
  return tts.ok;
}
/** Българските гласове на телефона (напр. офлайн и онлайн вариант на Google). */
export async function loadPhoneVoices() {
  try {
    const { voices: all } = await TextToSpeech.getSupportedVoices();
    tts.voices = all.map((v, idx) => ({ ...v, idx })).filter(v => /^bg/i.test(v.lang || ''));
  } catch { tts.voices = []; }
  return tts.voices;
}
export function phoneVoiceLabel(v, i) {
  const n = (v.name || v.voiceURI || '').toLowerCase();
  if (n.includes('network')) return ['Онлайн глас', 'По-естествен, нужен е интернет'];
  if (n.includes('local')) return ['Офлайн глас', 'Работи и без интернет'];
  return [`Глас ${i + 1}`, v.name || ''];
}
function phoneVoiceIndex() {
  if (!S.ttsVoice) return undefined;
  const v = tts.voices.find(x => (x.voiceURI || x.name) === S.ttsVoice);
  return v ? v.idx : undefined;
}
export function installTTS() { TextToSpeech.openInstall().catch(() => {}); }

const audio = new Audio();
audio.preload = 'auto';
let token = 0;

function playFile(src, my, vol = 1) {
  return new Promise(res => {
    audio.volume = vol;
    if (my !== token) return res();
    audio.onended = audio.onerror = () => res();
    audio.src = src; audio.currentTime = 0;
    audio.play().catch(() => res());
  });
}
function speakTTS(text, my, vol = 1) {
  if (my !== token) return Promise.resolve();
  const voice = phoneVoiceIndex();
  return TextToSpeech.speak({ text, lang: 'bg-BG', rate: S.voiceRate || 1.0, pitch: 1.0, volume: vol, queueStrategy: 0, ...(voice != null ? { voice } : {}) }).catch(() => {});
}

/** Казва едно или няколко изречения едно след друго. Ново извикване прекъсва старото. */
export async function say(texts, opts = {}) {
  if (!S.voice && !opts.force) return;
  const list = [].concat(texts).filter(Boolean).map(t => t.trim());
  if (!list.length) return;
  hush(); const my = ++token;
  const vid = opts.voiceId || S.voiceId, pack = voices.packs[vid];
  for (const t of list) {
    if (my !== token) return;
    const k = phraseKey(t);
    if (pack && pack.has(k)) await playFile(`voices/${vid}/${k}.mp3`, my, opts.volume ?? 1);
    else await speakTTS(t, my, opts.volume ?? 1);
  }
}
export function hush() {
  token++;
  try { audio.pause(); } catch {}
  TextToSpeech.stop().catch(() => {});
}
