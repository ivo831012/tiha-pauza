// Записва изреченията на новото (нативно) приложение с гласа на Калина (Azure)
// в native/app/src/main/assets/voices/kalina/<ключ>.mp3. Пуска се от GitHub Actions
// („Глас Калина за новото приложение“). Ключът е същият като Voice.key() в приложението.
import { readFileSync, writeFileSync, mkdirSync, existsSync, readdirSync, unlinkSync } from 'node:fs';

const ROOT = 'native/app/src/main';
const OUT = `${ROOT}/assets/voices/kalina`;
const STAMP = 'native/voices-kalina.json';      // какво е записано и с какви настройки
const VOICE = 'bg-BG-KalinaNeural', RATE = process.env.RATE || '-8%';
const fixes = existsSync('voices.fixes.json') ? JSON.parse(readFileSync('voices.fixes.json', 'utf8')) : {};

export function key(text) {
  let h = 0x811c9dc5;
  for (const ch of text.normalize('NFC').trim()) { h ^= ch.codePointAt(0); h = Math.imul(h, 0x01000193) >>> 0; }
  return h.toString(16).padStart(8, '0');
}

// 1) всички изговаряни текстове от content.json (без справките и английския)
const SKIP = new Set(['INFO', 'EN', 'TIPS', 'BOLT_LEVELS', 'MOODS', 'PROGRAM', 'REVIEW_Q', 'SCALE']);
const c = JSON.parse(readFileSync(`${ROOT}/assets/content.json`, 'utf8'));
const set = new Set();
const add = t => { t = (t || '').trim(); if (t && t.length < 600 && /[а-яА-Я]/.test(t)) set.add(t); };
const walk = x => typeof x === 'string' ? add(x) : Array.isArray(x) ? x.forEach(walk) : x && typeof x === 'object' ? Object.values(x).forEach(walk) : 0;
for (const [k, v] of Object.entries(c)) if (!SKIP.has(k)) walk(k === 'PATTERNS' ? [] : v);
// имената се казват с точка („Врат.“, „Вдишай.“)
for (const t of [...set]) if (t.length <= 40 && !/[.!?…:]$/.test(t)) set.add(t + '.');
for (const t of Object.values(c.PHASE || {})) { add(t); add(t + '.'); }
// 2) изречения, написани направо в кода: Voice.say("…")
const src = d => readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? src(`${d}/${e.name}`) : e.name.endsWith('.kt') ? [`${d}/${e.name}`] : []);
for (const f of src(`${ROOT}/java`)) for (const m of readFileSync(f, 'utf8').matchAll(/Voice\.say\("([^"$\\]+)"/g)) add(m[1]);

const xml = s => s.replace(/[<>&'"]/g, ch => ({ '<': '&lt;', '>': '&gt;', '&': '&amp;', "'": '&apos;', '"': '&quot;' }[ch]));
async function tts(text) {
  const k = process.env.AZURE_SPEECH_KEY, region = process.env.AZURE_SPEECH_REGION || 'westeurope';
  if (!k) throw new Error('нужен е AZURE_SPEECH_KEY');
  const ssml = `<speak version="1.0" xml:lang="bg-BG"><voice name="${VOICE}"><prosody rate="${RATE}">${xml(text)}</prosody></voice></speak>`;
  for (let i = 0; ; i++) {
    const r = await fetch(`https://${region}.tts.speech.microsoft.com/cognitiveservices/v1`, {
      method: 'POST', body: ssml,
      headers: { 'Ocp-Apim-Subscription-Key': k, 'Content-Type': 'application/ssml+xml', 'X-Microsoft-OutputFormat': 'audio-24khz-48kbitrate-mono-mp3', 'User-Agent': 'tiha-pauza' },
    });
    if (r.ok) return Buffer.from(await r.arrayBuffer());
    if (r.status === 429 && i < 5) { await new Promise(res => setTimeout(res, 3000 * (i + 1))); continue; }
    throw new Error(`Azure ${r.status}: ${await r.text()}`);
  }
}

if (process.env.DRY) { console.log(set.size, [...set].join('').length); [...set].slice(0, 400).forEach(t => console.log(' ', t.slice(0, 70))); process.exit(0); }
mkdirSync(OUT, { recursive: true });
const stamp = existsSync(STAMP) ? JSON.parse(readFileSync(STAMP, 'utf8')) : {};
const next = {}; let made = 0, failed = 0;
for (const text of [...set].sort()) {
  const k = key(text), spoken = fixes[text] || text, want = `${spoken}|${RATE}`, file = `${OUT}/${k}.mp3`;
  if (stamp[k] === want && existsSync(file)) { next[k] = want; continue; }
  if (failed > 5) continue;
  try { writeFileSync(file, await tts(spoken)); next[k] = want; made++; }
  catch (e) { console.error(`✗ ${text}\n  ${e.message}`); failed++; }
}
// махаме записи на изречения, които вече ги няма
for (const f of readdirSync(OUT)) { const k = f.replace(/\.mp3$/, ''); if (f.endsWith('.mp3') && !next[k]) unlinkSync(`${OUT}/${f}`); }
writeFileSync(`${OUT}/index.json`, JSON.stringify(Object.keys(next).sort()));
writeFileSync(STAMP, JSON.stringify(next, null, 1) + '\n');
console.log(`Калина: ${Object.keys(next).length}/${set.size} изречения (${made} нови, ${failed} грешки)`);
if (failed && !Object.keys(next).length) process.exit(1);
