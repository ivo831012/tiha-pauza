// Анимации за дишане, рисувани върху <canvas>. Всяка получава състоянието на дъха
// (b: 0 = празни дробове, 1 = пълни; i/f: текуща фаза и колко от нея е минало).

export const ANIMS = [
  { id: 'flower', name: 'Цвете', desc: 'Венчелистчета, които се разтварят' },
  { id: 'shape', name: 'Форма', desc: 'Светлина обикаля фигура, всяка страна е фаза' },
  { id: 'wave', name: 'Вълна', desc: 'Мека вълна се надига и спада' },
  { id: 'blob', name: 'Жива капка', desc: 'Течна форма, която се издува' },
];

const hexA = (h, a) => {
  h = h.trim();
  if (h.startsWith('rgb')) return h.replace(/rgba?\(([^)]+)\)/, (_, x) => `rgba(${x.split(',').slice(0, 3).join(',')},${a})`);
  const n = parseInt(h.slice(1), 16); return `rgba(${n >> 16},${(n >> 8) & 255},${n & 255},${a})`;
};

function colors() {
  const cs = getComputedStyle(document.documentElement);
  const v = k => cs.getPropertyValue(k).trim() || '#999999';
  const bg = v('--bg'), n = bg.startsWith('#') ? parseInt(bg.slice(1), 16) : 0, light = ((n >> 16) * 0.3 + ((n >> 8) & 255) * 0.59 + (n & 255) * 0.11) > 150;
  return { accent: v('--accent'), accent2: v('--accent2'), muted: v('--muted'), ink: v('--ink'), line: v('--muted'), light };
}

export function createBreathCanvas(canvas, getState, getKind) {
  const g = canvas.getContext('2d');
  let W = 0, H = 0, raf = 0, col = colors(), t0 = performance.now(), alive = true;
  const fit = () => {
    const r = canvas.getBoundingClientRect(), d = Math.min(window.devicePixelRatio || 1, 2.5);
    W = Math.max(1, Math.round(r.width * d)); H = Math.max(1, Math.round(r.height * d));
    if (canvas.width !== W) canvas.width = W; if (canvas.height !== H) canvas.height = H;
  };
  const draw = {
    flower(t, s) {
      const cx = W / 2, cy = H / 2, u = W / 480, n = 8, open = 0.3 + 0.7 * s.b, rot = t * 0.06 + s.b * 0.4;
      g.globalCompositeOperation = col.light ? 'multiply' : 'lighter';
      for (let i = 0; i < n; i++) {
        g.save(); g.translate(cx, cy); g.rotate(rot + (i * 2 * Math.PI) / n); g.translate(0, -78 * open * u);
        g.beginPath(); g.ellipse(0, 0, (30 + 22 * open) * u, (56 + 78 * open) * u, 0, 0, Math.PI * 2);
        g.fillStyle = hexA(col.accent, 0.15); g.fill(); g.restore();
      }
      g.globalCompositeOperation = 'source-over';
      const r = (12 + 12 * s.b) * u, gr = g.createRadialGradient(cx, cy, 0, cx, cy, r * 3);
      gr.addColorStop(0, hexA(col.accent2, 0.9)); gr.addColorStop(1, hexA(col.accent, 0));
      g.fillStyle = gr; g.beginPath(); g.arc(cx, cy, r * 3, 0, Math.PI * 2); g.fill();
      g.fillStyle = col.accent2; g.beginPath(); g.arc(cx, cy, r, 0, Math.PI * 2); g.fill();
    },
    shape(t, s) {
      const u = W / 480, cx = W / 2, cy = H / 2, R = 170 * u, n = s.phases.length;
      const pts = [];
      if (n >= 3) for (let k = 0; k < n; k++) { const a = Math.PI * 0.5 + Math.PI / n + (k * 2 * Math.PI) / n; pts.push([cx + Math.cos(a) * R, cy + Math.sin(a) * R]); }
      g.lineCap = 'round'; g.lineJoin = 'round';
      let px, py;
      if (n >= 3) {
        g.lineWidth = 2.5 * u; g.strokeStyle = hexA(col.muted, 0.3); g.beginPath(); pts.forEach((p, k) => (k ? g.lineTo(...p) : g.moveTo(...p))); g.closePath(); g.stroke();
        if (s.running) {
          g.strokeStyle = hexA(col.accent, 0.35); g.lineWidth = 3 * u; g.beginPath(); g.moveTo(...pts[0]);
          for (let k = 1; k <= s.i; k++) g.lineTo(...pts[k % n]); g.stroke();
        }
        const a = pts[s.i % n], b = pts[(s.i + 1) % n]; px = a[0] + (b[0] - a[0]) * s.f; py = a[1] + (b[1] - a[1]) * s.f;
        if (s.running) { g.strokeStyle = col.accent; g.lineWidth = 5 * u; g.beginPath(); g.moveTo(...a); g.lineTo(px, py); g.stroke(); }
      } else {
        // два етапа: вдишване по лявата половина нагоре, издишване по дясната надолу
        g.lineWidth = 2.5 * u; g.strokeStyle = hexA(col.muted, 0.3); g.beginPath(); g.arc(cx, cy, R, 0, Math.PI * 2); g.stroke();
        const start = Math.PI / 2, ang = start + (s.i === 0 ? s.f : 1 + s.f) * Math.PI;
        px = cx + Math.cos(ang) * R; py = cy + Math.sin(ang) * R;
        if (s.running) { g.strokeStyle = col.accent; g.lineWidth = 5 * u; g.beginPath(); g.arc(cx, cy, R, start + (s.i === 0 ? 0 : Math.PI), ang); g.stroke(); }
      }
      if (!s.running) { const p = n >= 3 ? pts[0] : [cx, cy + R]; px = p[0]; py = p[1]; }
      const gr = g.createRadialGradient(px, py, 0, px, py, 48 * u); gr.addColorStop(0, hexA(col.accent2, 0.9)); gr.addColorStop(1, hexA(col.accent, 0));
      g.fillStyle = gr; g.beginPath(); g.arc(px, py, 48 * u, 0, Math.PI * 2); g.fill();
      g.fillStyle = col.accent2; g.beginPath(); g.arc(px, py, 9 * u, 0, Math.PI * 2); g.fill();
    },
    wave(t, s) {
      const u = W / 480, base = H * 0.8 - H * 0.55 * s.b;
      for (let L = 2; L >= 0; L--) {
        g.beginPath(); g.moveTo(0, H);
        for (let x = 0; x <= W; x += 6 * u) g.lineTo(x, base + L * 24 * u + Math.sin(x / (70 * u) + t * (0.6 + L * 0.25) + L) * (9 + L * 4) * u);
        g.lineTo(W, H); g.closePath(); g.fillStyle = hexA(L === 0 ? col.accent2 : col.accent, L === 0 ? 0.32 : 0.18); g.fill();
      }
      g.beginPath();
      for (let x = 0; x <= W; x += 6 * u) { const y = base + Math.sin(x / (70 * u) + t * 0.6) * 9 * u; x ? g.lineTo(x, y) : g.moveTo(x, y); }
      g.strokeStyle = col.accent2; g.lineWidth = 2.5 * u; g.stroke();
    },
    blob(t, s) {
      const u = W / 480, cx = W / 2, cy = H / 2, R = (70 + 115 * s.b) * u;
      const ring = (r, k) => {
        g.beginPath();
        for (let i = 0; i <= 120; i++) {
          const a = (i / 120) * Math.PI * 2, d = 1 + 0.07 * Math.sin(3 * a + t * 0.9 + k) + 0.05 * Math.sin(5 * a - t * 0.7 + k * 2) + 0.03 * Math.sin(7 * a + t * 1.3);
          const x = cx + Math.cos(a) * r * d, y = cy + Math.sin(a) * r * d; i ? g.lineTo(x, y) : g.moveTo(x, y);
        }
        g.closePath();
      };
      ring(R * 1.25, 1); g.fillStyle = hexA(col.accent, 0.12); g.fill();
      ring(R, 0); const gr = g.createRadialGradient(cx - R * 0.3, cy - R * 0.35, R * 0.1, cx, cy, R * 1.1);
      gr.addColorStop(0, col.accent2); gr.addColorStop(1, col.accent); g.fillStyle = gr; g.fill();
    },
  };
  function frame(now) {
    if (!alive) return;
    if (canvas.isConnected && canvas.offsetParent !== null) {
      fit(); g.clearRect(0, 0, W, H);
      const t = (now - t0) / 1000, s = getState(t);
      (draw[getKind()] || draw.flower)(t, s);
    }
    raf = requestAnimationFrame(frame);
  }
  raf = requestAnimationFrame(frame);
  return { recolor() { col = colors(); }, destroy() { alive = false; cancelAnimationFrame(raf); } };
}

// Малък преглед в настройките: анимацията диша сама в ритъм 4-4-4-4.
export function demoState(t) {
  const ph = [['in', 4], ['hold', 4], ['out', 4], ['hold', 4]], c = t % 16, i = Math.floor(c / 4), f = (c - i * 4) / 4;
  const e = x => (x < 0.5 ? 2 * x * x : 1 - Math.pow(-2 * x + 2, 2) / 2);
  return { b: i === 0 ? e(f) : i === 1 ? 1 : i === 2 ? 1 - e(f) : 0, i, f, phases: ph, running: true };
}
