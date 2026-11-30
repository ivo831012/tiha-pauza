// Записва всяко изречение на приложението с качествени гласове (Azure или ElevenLabs)
// и ги слага в www/voices/<глас>/<ключ>.mp3. Пуска се от GitHub Actions („Гласове“)
// или локално:  AZURE_SPEECH_KEY=... AZURE_SPEECH_REGION=westeurope node scripts/voices.mjs
//
// voices.config.json – кои гласове да има в приложението.
// voices.fixes.json  – поправки на ударения: { "оригинален текст": "текст, както да се прочете" }.
//   Пример: { "Задръж.": "Задрьж." }. Записва се наново само поправеното изречение.
import { readFileSync, writeFileSync, mkdirSync, existsSync } from 'node:fs';
import { allPhrases, phraseKey } from '../src/phrases.js';

const cfg = JSON.parse(readFileSync('voices.config.json', 'utf8'));
const fixes = existsSync('voices.fixes.json') ? JSON.parse(readFileSync('voices.fixes.json', 'utf8')) : {};
const only = process.argv.slice(2);
const phrases = allPhrases();
const xml = s => s.replace(/[<>&'"]/g, c => ({ '<': '&lt;', '>': '&gt;', '&': '&amp;', "'": '&apos;', '"': '&quot;' }[c]));

async function azure(v, text) {
  const key = process.env.AZURE_SPEECH_KEY, region = process.env.AZURE_SPEECH_REGION || 'westeurope';
  if (!key) throw new Error('нужен е AZURE_SPEECH_KEY');
  const ssml = `<speak version="1.0" xml:lang="bg-BG"><voice name="${v.voice}"><prosody rate="${v.rate || '-8%'}">${xml(text)}</prosody></voice></speak>`;
  const r = await fetch(`https://${region}.tts.speech.microsoft.com/cognitiveservices/v1`, {
    method: 'POST',
    headers: { 'Ocp-Apim-Subscription-Key': key, 'Content-Type': 'application/ssml+xml', 'X-Microsoft-OutputFormat': 'audio-24khz-48kbitrate-mono-mp3', 'User-Agent': 'tiha-pauza' },
    body: ssml,
  });
  if (!r.ok) throw new Error(`Azure ${r.status}: ${await r.text()}`);
  return Buffer.from(await r.arrayBuffer());
}
async function eleven(v, text) {
  const key = process.env.ELEVENLABS_API_KEY;
  if (!key) throw new Error('нужен е ELEVENLABS_API_KEY');
  const r = await fetch(`https://api.elevenlabs.io/v1/text-to-speech/${v.voice}?output_format=mp3_44100_64`, {
    method: 'POST',
    headers: { 'xi-api-key': key, 'Content-Type': 'application/json' },
    body: JSON.stringify({ text: v.prefix ? `${v.prefix} ${text}` : text, model_id: v.model || 'eleven_multilingual_v2', voice_settings: v.settings || { stability: v.stability ?? 0.6, similarity_boost: 0.75, style: v.style ?? 0.15, speed: v.speed || 0.92 } }),
  });
  if (!r.ok) throw new Error(`ElevenLabs ${r.status}: ${await r.text()}`);
  return Buffer.from(await r.arrayBuffer());
}
const engines = { azure, elevenlabs: eleven };

const index = [];
for (const v of cfg) {
  if (only.length && !only.includes(v.id)) { if (existsSync(`www/voices/${v.id}/index.json`)) index.push(v); continue; }
  const dir = `www/voices/${v.id}`; mkdirSync(dir, { recursive: true });
  const keys = []; let made = 0, failed = 0;
  // настройките на гласа влизат в печата, за да се запише всичко наново при смяна на скорост и т.н.
  const params = JSON.stringify({ speed: v.speed, rate: v.rate, stability: v.stability, model: v.model, prefix: v.prefix, settings: v.settings });
  for (const text of phrases) {
    const spoken = fixes[text] || text;
    const k = phraseKey(text), file = `${dir}/${k}.mp3`, stamp = `${dir}/${k}.txt`, want = spoken + '\n' + params;
    const fresh = existsSync(file) && existsSync(stamp) && readFileSync(stamp, 'utf8') === want;
    if (!fresh && failed <= 5) {
      try { writeFileSync(file, await engines[v.engine](v, spoken)); writeFileSync(stamp, want); made++; }
      catch (e) { console.error(`✗ ${v.id}: ${text}\n  ${e.message}`); failed++; }
    }
    if (existsSync(file)) keys.push(k);
  }
  console.log(`${v.id}: ${keys.length}/${phrases.length} изречения (${made} нови, ${failed} грешки)`);
  if (keys.length) { writeFileSync(`${dir}/index.json`, JSON.stringify(keys)); index.push({ id: v.id, name: v.name, desc: v.desc }); }
}
writeFileSync('www/voices/index.json', JSON.stringify(index.map(({ id, name, desc }) => ({ id, name, desc })), null, 1) + '\n');
console.log(`Гласове в приложението: ${index.map(v => v.name).join(', ') || 'няма'}`);
