// Списък с всяко изречение, което гласът може да каже.
// По него scripts/voices.mjs записва аудио файловете на всеки глас.
import { PATTERNS, PHASE, MEDIT, MEDIT_OUTRO, EYES, STRETCH, GROUND, GROUND_SAY, METTA_SAY, SAY } from './content.js';

export function phraseKey(text) {
  let h = 0x811c9dc5;
  for (const ch of text.normalize('NFC').trim()) { h ^= ch.codePointAt(0); h = Math.imul(h, 0x01000193) >>> 0; }
  return h.toString(16).padStart(8, '0');
}

export function allPhrases() {
  const out = new Set();
  const add = t => { if (t) out.add(t.trim()); };
  Object.values(PHASE).forEach(p => add(p + '.'));
  Object.values(MEDIT).forEach(m => { add(m.intro); (m.prompts || []).forEach(add); (m.seq || []).forEach(add); (m.groups || []).forEach(g => g.slice(1).forEach(add)); });
  add(MEDIT_OUTRO);
  EYES.forEach(e => { add(e.n + '.'); add(e.say); e.cues.forEach(c => add(c[2])); });
  STRETCH.forEach(s => { add(s.n + '.'); add(s.how); });
  GROUND.forEach(g => add(g[2])); GROUND_SAY.forEach(add); METTA_SAY.forEach(add);
  Object.values(SAY).forEach(add);
  void PATTERNS;
  return [...out];
}
