// Фонови звуци, генерирани в приложението (без файлове и интернет): дъжд, море, вятър, кафяв шум.
// Таймерът ги заглушава плавно за 15 секунди и ги спира.
import { ac } from './native.js';

export const SOUNDS = [
  { id: 'rain', name: 'Дъжд' },
  { id: 'sea', name: 'Море' },
  { id: 'wind', name: 'Вятър' },
  { id: 'brown', name: 'Кафяв шум' },
];
export const amb = { id: null, vol: 0.6, endAt: 0, listeners: new Set() };
let master = null, nodes = [], endTimer = null;
const emit = () => amb.listeners.forEach(f => f(amb));

function noise(a, kind, sec = 6) {
  const len = a.sampleRate * sec, buf = a.createBuffer(2, len, a.sampleRate);
  for (let ch = 0; ch < 2; ch++) {
    const d = buf.getChannelData(ch); let last = 0, b0 = 0, b1 = 0, b2 = 0;
    for (let i = 0; i < len; i++) {
      const w = Math.random() * 2 - 1;
      if (kind === 'brown') { last = (last + 0.02 * w) / 1.02; d[i] = last * 3.5; }
      else if (kind === 'pink') { b0 = 0.99765 * b0 + w * 0.099046; b1 = 0.963 * b1 + w * 0.2965164; b2 = 0.57 * b2 + w * 1.0526913; d[i] = (b0 + b1 + b2 + w * 0.1848) * 0.11; }
      else d[i] = w * 0.5;
    }
  }
  return buf;
}
function src(a, buf) { const s = a.createBufferSource(); s.buffer = buf; s.loop = true; s.start(); nodes.push(s); return s; }
function lfo(a, freq, depth, target, base) {
  const o = a.createOscillator(), g = a.createGain(); o.frequency.value = freq; g.gain.value = depth; o.connect(g).connect(target); target.value = base; o.start(); nodes.push(o);
}
function build(a, id, out) {
  if (id === 'brown') {
    const s = src(a, noise(a, 'brown')), f = a.createBiquadFilter(); f.type = 'lowpass'; f.frequency.value = 900; s.connect(f).connect(out);
  } else if (id === 'rain') {
    const s = src(a, noise(a, 'pink')), hp = a.createBiquadFilter(), lp = a.createBiquadFilter();
    hp.type = 'highpass'; hp.frequency.value = 500; lp.type = 'lowpass'; lp.frequency.value = 7000;
    const g = a.createGain(); g.gain.value = 0.9; s.connect(hp).connect(lp).connect(g).connect(out);
    const s2 = src(a, noise(a, 'brown')), lp2 = a.createBiquadFilter(), g2 = a.createGain(); lp2.type = 'lowpass'; lp2.frequency.value = 300; g2.gain.value = 0.5; s2.connect(lp2).connect(g2).connect(out);
  } else if (id === 'sea') {
    const s = src(a, noise(a, 'brown')), lp = a.createBiquadFilter(), g = a.createGain(); lp.type = 'lowpass';
    lp.frequency.value = 600; s.connect(lp).connect(g).connect(out);
    lfo(a, 0.09, 0.45, g.gain, 0.55); lfo(a, 0.09, 350, lp.frequency, 650);
  } else if (id === 'wind') {
    const s = src(a, noise(a, 'pink')), bp = a.createBiquadFilter(), g = a.createGain(); bp.type = 'bandpass'; bp.Q.value = 0.8;
    s.connect(bp).connect(g).connect(out); lfo(a, 0.05, 280, bp.frequency, 550); lfo(a, 0.07, 0.35, g.gain, 0.65);
  }
}
export function playAmbient(id) {
  const a = ac(); if (!a) return;
  stopAmbient(true);
  master = a.createGain(); master.gain.setValueAtTime(0, a.currentTime); master.gain.linearRampToValueAtTime(amb.vol, a.currentTime + 3);
  master.connect(a.destination); build(a, id, master); amb.id = id; emit();
}
export function setAmbientVolume(v) { amb.vol = v; const a = ac(); if (master && a) master.gain.setTargetAtTime(v, a.currentTime, 0.2); }
export function stopAmbient(now, fade = 2) {
  clearTimeout(endTimer); amb.endAt = 0;
  const a = ac(), m = master, ns = nodes; master = null; nodes = [];
  if (m && a) {
    const t = a.currentTime; m.gain.cancelScheduledValues(t); m.gain.setValueAtTime(m.gain.value, t); m.gain.linearRampToValueAtTime(0, t + (now ? 0.05 : fade));
    setTimeout(() => { ns.forEach(n => { try { n.stop(); } catch {} }); try { m.disconnect(); } catch {} }, (now ? 0.1 : fade) * 1000 + 100);
  }
  amb.id = null; emit();
}
/** Спира звука след min минути (0 = без таймер), с плавно заглушаване. */
export function ambientTimer(min, onEnd) {
  clearTimeout(endTimer); amb.endAt = 0;
  if (min > 0) {
    amb.endAt = Date.now() + min * 60000;
    endTimer = setTimeout(() => { stopAmbient(false, 15); onEnd && onEnd(); }, min * 60000);
  }
  emit();
}

/* Почти нечуваем шум по време на практика: браузърът не „приспива“ страницата,
   докато от нея излиза звук, затова таймерите и гласът продължават при заключен екран. */
let keep = null;
export function keepAlive(on) {
  const a = ac(); if (!a) return;
  if (on && !keep) {
    const g = a.createGain(); g.gain.value = 0.004; const s = a.createBufferSource(); s.buffer = noise(a, 'brown', 4); s.loop = true;
    const f = a.createBiquadFilter(); f.type = 'lowpass'; f.frequency.value = 200; s.connect(f).connect(g).connect(a.destination); s.start(); keep = { s, g };
  } else if (!on && keep) { try { keep.s.stop(); keep.g.disconnect(); } catch {} keep = null; }
}
