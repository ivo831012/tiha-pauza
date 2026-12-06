// Записва изреченията на новото (нативно) приложение с гласа на Калина (Azure)
// в native/app/src/main/assets/voices/kalina/<ключ>.mp3. Пуска се от GitHub Actions
// („Глас Калина за новото приложение“). Ключът е същият като Voice.key() в приложението.
import { readFileSync, writeFileSync, mkdirSync, existsSync, readdirSync, unlinkSync } from 'node:fs';

const ROOT = 'native/app/src/main';
const OUT = `${ROOT}/assets/voices/kalina`;
const STAMP = 'native/voices-kalina.json';      // какво е записано и с какви настройки
const VOICE = 'bg-BG-KalinaNeural', RATE = process.env.RATE || '-8%';
// поправки: цялото изречение → как да се прочете (цифри с думи и т.н.)
const fixes = existsSync('native/voice-fixes.json') ? JSON.parse(readFileSync('native/voice-fixes.json', 'utf8')) : {};
// „най-ясно“ се слива – казва се „най ясно“
const speak = t => (fixes[t] || t).replace(/(?<![а-яА-Я])([Нн]ай)-/g, '$1 ');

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
// описанията (desc) само се четат на екрана
const noDesc = x => Array.isArray(x) ? x.map(noDesc) : x && typeof x === 'object' ? Object.fromEntries(Object.entries(x).filter(([k]) => k !== 'desc').map(([k, v]) => [k, noDesc(v)])) : x;
for (const [k, v] of Object.entries(c)) if (!SKIP.has(k)) walk(k === 'PATTERNS' ? [] : noDesc(v));
// имената се казват с точка („Врат.“, „Вдишай.“)
for (const t of [...set]) if (t.length <= 40 && !/[.!?…:]$/.test(t)) set.add(t + '.');
for (const t of Object.values(c.PHASE || {})) { add(t); add(t + '.'); }
// 2) изречения, написани направо в кода: Voice.say("…")
const src = d => readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? src(`${d}/${e.name}`) : e.name.endsWith('.kt') ? [`${d}/${e.name}`] : []);
for (const f of src(`${ROOT}/java`)) for (const m of readFileSync(f, 'utf8').matchAll(/Voice\.say\("([^"$\\]+)"/g)) add(m[1]);

// Ударения: native/voice-stress.json – думи с главна ударена гласна („седнИ“).
// MODE: "ipa" (произношение чрез <phoneme>) или "acute" (знак за ударение след гласната).
const STRESS = existsSync('native/voice-stress.json') ? Object.keys(JSON.parse(readFileSync('native/voice-stress.json', 'utf8'))) : [];
const MODE = process.env.STRESS || (existsSync('native/voice-stress-mode.txt') ? readFileSync('native/voice-stress-mode.txt', 'utf8').trim() : 'ipa');
const IPA = { а: 'a', б: 'b', в: 'v', г: 'g', д: 'd', е: 'ɛ', ж: 'ʒ', з: 'z', и: 'i', й: 'j', к: 'k', л: 'l', м: 'm', н: 'n', о: 'ɔ', п: 'p', р: 'r', с: 's', т: 't', у: 'u', ф: 'f', х: 'x', ц: 't͡s', ч: 't͡ʃ', ш: 'ʃ', щ: 'ʃt', ъ: 'ɤ', ь: 'j', ю: 'ju', я: 'ja' };
const VOW = 'аеиоуъюя';
function ipa(word, at) {          // at = индекс на ударената гласна
  let start = at; while (start > 0 && !VOW.includes(word[start - 1]) && start > at - 1) start--;
  return [...word].map((ch, i) => (i === start ? 'ˈ' : '') + (IPA[ch] ?? ch)).join('');
}
const RULES = STRESS.map(w => { const at = [...w].findIndex(ch => ch !== ch.toLowerCase()); return { low: w.toLowerCase(), at }; }).filter(r => r.at >= 0);
function stressed(text, mode = MODE) {
  let out = xml(text);
  for (const { low, at } of RULES) {
    out = out.replace(new RegExp(`(?<![а-яА-Я])(${low})(?![а-яА-Я])`, 'giu'), m => {
      if (mode === 'acute') return m.slice(0, at + 1) + '\u0301' + m.slice(at + 1);
      if (mode === 'ipa') return `<phoneme alphabet="ipa" ph="${ipa(m.toLowerCase(), at)}">${m}</phoneme>`;
      return m;
    });
  }
  return out;
}
const xml = s => s.replace(/[<>&'"]/g, ch => ({ '<': '&lt;', '>': '&gt;', '&': '&amp;', "'": '&apos;', '"': '&quot;' }[ch]));
async function tts(text, mode, raw) {
  const k = process.env.AZURE_SPEECH_KEY, region = process.env.AZURE_SPEECH_REGION || 'westeurope';
  if (!k) throw new Error('нужен е AZURE_SPEECH_KEY');
  const ssml = `<speak version="1.0" xml:lang="bg-BG"><voice name="${VOICE}"><prosody rate="${RATE}">${raw ?? stressed(text, mode)}</prosody></voice></speak>`;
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

if (process.env.SAMPLES) {
  // проба: native/voice-test-plan.json = [{ t: "изречение", v: { "1": "SSML", ... } }]
  const dir = 'native/voice-tests'; mkdirSync(dir, { recursive: true });
  for (const f of readdirSync(dir)) unlinkSync(`${dir}/${f}`);
  const plan = JSON.parse(readFileSync('native/voice-test-plan.json', 'utf8'));
  for (const [i, p] of plan.entries()) for (const [k, ssml] of Object.entries(p.v)) {
    try { writeFileSync(`${dir}/${i + 1}-${k}.mp3`, await tts('', null, ssml)); console.log('✓', i + 1, k); }
    catch (e) { console.error('✗', i + 1, k, e.message); }
  }
  writeFileSync(`${dir}/list.json`, JSON.stringify(plan));
  process.exit(0);
}
if (process.env.DRY) { console.log(set.size, [...set].join('').length); [...set].slice(0, 400).forEach(t => console.log(' ', t.slice(0, 70))); process.exit(0); }
mkdirSync(OUT, { recursive: true });
const stamp = existsSync(STAMP) ? JSON.parse(readFileSync(STAMP, 'utf8')) : {};
const next = {}; let made = 0, failed = 0;
for (const text of [...set].sort()) {
  const k = key(text), spoken = speak(text), want = `${stressed(spoken)}|${RATE}`, file = `${OUT}/${k}.mp3`;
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
