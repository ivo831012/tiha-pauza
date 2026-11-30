// Проби на гласове от ElevenLabs: едно и също изречение с различни гласове,
// за да се избере кой да влезе в приложението. Резултатът е в папка samples/.
import { mkdirSync, writeFileSync } from 'node:fs';

const KEY = process.env.ELEVENLABS_API_KEY;
if (!KEY) { console.error('Липсва ELEVENLABS_API_KEY'); process.exit(1); }
const TEXT = 'Седни удобно и затвори очи. Остави дишането да бъде естествено. Вдишай… задръж… и издишай бавно.';
const MAX = parseInt(process.env.MAX_VOICES || '14', 10);
const H = { 'xi-api-key': KEY };

// Режим „варианти“: VARIANTS='[{"name":"...","voice":"id","model":"...","text":"...","settings":{...}}]'
if (process.env.VARIANTS) {
  mkdirSync('samples', { recursive: true });
  const vs = JSON.parse(process.env.VARIANTS); let k = 0;
  for (const v of vs) {
    const res = await fetch(`https://api.elevenlabs.io/v1/text-to-speech/${v.voice}?output_format=mp3_44100_64`, {
      method: 'POST', headers: { ...H, 'Content-Type': 'application/json' },
      body: JSON.stringify({ text: v.text || TEXT, model_id: v.model || 'eleven_multilingual_v2', voice_settings: v.settings || {} }),
    });
    if (!res.ok) { console.error(`✗ ${v.name}: ${res.status} ${await res.text()}`); continue; }
    k++; const file = `v${String(k).padStart(2, '0')}-${v.name}.mp3`;
    writeFileSync(`samples/${file}`, Buffer.from(await res.arrayBuffer())); console.log('✓', file);
  }
  if (!k) process.exit(1);
  process.exit(0);
}
const r = await fetch('https://api.elevenlabs.io/v1/voices', { headers: H });
if (!r.ok) { console.error('Списъкът с гласове не се зареди:', r.status, await r.text()); process.exit(1); }
const all = (await r.json()).voices || [];
// първо гласовете от акаунта (напр. добавени от библиотеката), после основните
const mine = all.filter(v => v.category !== 'premade');
const pre = all.filter(v => v.category === 'premade');
const pick = [...mine, ...pre.filter(v => (v.labels?.gender) === 'female').slice(0, 6), ...pre.filter(v => (v.labels?.gender) === 'male').slice(0, 5)].slice(0, MAX);

mkdirSync('samples', { recursive: true });
const list = [];
let n = 0;
for (const v of pick) {
  const res = await fetch(`https://api.elevenlabs.io/v1/text-to-speech/${v.voice_id}?output_format=mp3_44100_64`, {
    method: 'POST', headers: { ...H, 'Content-Type': 'application/json' },
    body: JSON.stringify({ text: TEXT, model_id: 'eleven_multilingual_v2', voice_settings: { stability: 0.6, similarity_boost: 0.75, style: 0.15, speed: 0.92 } }),
  });
  const gender = v.labels?.gender === 'female' ? 'jena' : v.labels?.gender === 'male' ? 'maj' : 'glas';
  if (!res.ok) { console.error(`✗ ${v.name}: ${res.status} ${await res.text()}`); continue; }
  n++;
  const slug = v.name.normalize('NFKD').replace(/[^\w]+/g, '-').replace(/^-|-$/g, '') || 'voice';
  const file = `${String(n).padStart(2, '0')}-${gender}-${slug}.mp3`;
  writeFileSync(`samples/${file}`, Buffer.from(await res.arrayBuffer()));
  list.push({ n, file, name: v.name, id: v.voice_id, gender: v.labels?.gender || '', accent: v.labels?.accent || '', category: v.category });
  console.log(`✓ ${n}. ${v.name} (${v.labels?.gender || '?'}) ${v.voice_id}`);
}
writeFileSync('samples/voices.json', JSON.stringify(list, null, 1));
if (!n) process.exit(1);
