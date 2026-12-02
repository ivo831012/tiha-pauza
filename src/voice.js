// Гласово водене. Ако е избран записан глас (пакет в www/voices/<id>/), се пускат
// готовите аудио файлове; за изречение без запис – и при „Гласът на телефона“ – се ползва
// синтезът на реч на Android.
import { TextToSpeech } from '@capacitor-community/text-to-speech';
import { registerPlugin, Capacitor } from '@capacitor/core';
import { S } from './native.js';

// На Android гласът идва директно от синтеза на Google (собствен модул), независимо от
// синтеза по подразбиране в телефона. В браузър – стандартният синтез.
const GoogleTts = registerPlugin('GoogleTts');
const NATIVE = Capacitor.isNativePlatform();
import { phraseKey } from './phrases.js';
import { EN } from './en.js';

export const PHONE = { id: 'phone', name: 'Гласът на телефона', desc: 'Синтез на реч от Android' };
export const voices = { list: [PHONE], packs: {} };
export const tts = { ok: null, voices: [], google: null };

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
  if (NATIVE) {
    try { const r = await GoogleTts.getInfo(); tts.ok = !!r.bulgarian; tts.google = !!r.google; 
      // „bg-BG-language“ е само псевдоним на гласа по подразбиране – скриваме го, за да няма еднакви варианти
      const all = (r.voices || []).filter(v => !/-language$/i.test(v.name)).map(v => ({ name: v.name, voiceURI: v.name, network: v.network, lang: v.lang || 'bg', country: v.country || '' }));
      const seen = new Set();
      // български: онлайн и офлайн; английски: по един (офлайн) вариант на глас, за да работи и без интернет
      const bg = all.filter(v => v.lang === 'bg').filter(v => { const k = v.network + '|' + v.name.replace(/-(local|network)$/i, ''); if (seen.has(k)) return false; seen.add(k); return true; });
      const en = all.filter(v => v.lang === 'en').sort((a, b) => (a.network === b.network ? 0 : a.network ? 1 : -1)).filter(v => { const k = v.name.replace(/-(local|network)$/i, ''); if (seen.has(k)) return false; seen.add(k); return true; })
        .sort((a, b) => (a.country + a.name).localeCompare(b.country + b.name));
      // Остават само избраните: американски № 6 и британски № 5 (по реда в списъка).
      // Имената им се запомнят при първото зареждане, за да не се разместят при обновление на Google.
      if (!S.enKeep || !S.enKeep.length) {
        const us = en.filter(v => v.country === 'US'), gb = en.filter(v => v.country === 'GB');
        S.enKeep = [us[5], gb[4]].filter(Boolean).map(v => v.name);
        try { localStorage.setItem('tp.set', JSON.stringify(S)); } catch {}
      }
      const keep = en.filter(v => S.enKeep.includes(v.name));
      if (S.ttsVoice && en.some(v => v.name === S.ttsVoice) && !keep.some(v => v.name === S.ttsVoice)) S.ttsVoice = '';
      tts.voices = [...bg, ...keep];
    }
    catch { tts.ok = false; }
    return tts.ok;
  }
  try { const r = await TextToSpeech.isLanguageSupported({ lang: 'bg-BG' }); tts.ok = !!r.supported; } catch { tts.ok = false; }
  return tts.ok;
}
/** Българските гласове на телефона (напр. офлайн и онлайн вариант на Google). */
export async function loadPhoneVoices() {
  if (NATIVE) { await checkTTS(); return tts.voices; }
  try {
    const { voices: all } = await TextToSpeech.getSupportedVoices();
    tts.voices = all.map((v, idx) => ({ ...v, idx })).filter(v => /^bg/i.test(v.lang || ''));
  } catch { tts.voices = []; }
  return tts.voices;
}
export function englishLabel(v) {
  return [`${v.country === 'GB' ? 'Британски' : 'Американски'} английски`, v.network ? 'Онлайн глас' : 'Работи и без интернет'];
}
export function selectedIsEnglish() { const v = tts.voices.find(x => x.name === S.ttsVoice); return !!(v && v.lang === 'en'); }
export function phoneVoiceLabel(v, i) {
  const n = (v.name || v.voiceURI || '').toLowerCase();
  const net = v.network === true || n.includes('network');
  const kind = net ? 'Онлайн глас' : (v.network === false || n.includes('local')) ? 'Офлайн глас' : `Глас ${i + 1}`;
  const same = tts.voices.filter(x => x.lang !== 'en' && (x.network === true || (x.name || '').toLowerCase().includes('network')) === net);
  const nth = same.length > 1 ? ' ' + 'АБВГДЕЖЗ'[same.indexOf(v)] : '';
  return [kind + nth, net ? 'Най-естествен, нужен е интернет' : 'Работи и без интернет'];
}
function phoneVoiceIndex() {
  if (!S.ttsVoice) return undefined;
  const v = tts.voices.find(x => (x.voiceURI || x.name) === S.ttsVoice);
  return v ? v.idx : undefined;
}
export function installTTS() { return NATIVE ? GoogleTts.installVoices() : TextToSpeech.openInstall(); }
export function openTtsSettings() { return NATIVE ? GoogleTts.openSettings() : Promise.reject(new Error('web')); }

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
function speakTTS(text, my, vol = 1, lang = 'bg') {
  if (my !== token) return Promise.resolve();
  if (NATIVE) return GoogleTts.speak({ text, lang, rate: S.voiceRate || 1.0, volume: vol, voice: S.ttsVoice || '' }).catch(() => {});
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
  const english = vid === 'phone' && selectedIsEnglish();
  for (const t of list) {
    if (my !== token) return;
    if (english) { const e = EN.get(t); if (e) await speakTTS(e, my, opts.volume ?? 1, 'en'); continue; }
    const k = phraseKey(t);
    if (pack && pack.has(k)) await playFile(`voices/${vid}/${k}.mp3`, my, opts.volume ?? 1);
    else await speakTTS(t, my, opts.volume ?? 1);
  }
}
export function hush() {
  token++;
  try { audio.pause(); } catch {}
  (NATIVE ? GoogleTts.stop() : TextToSpeech.stop()).catch(() => {});
}
