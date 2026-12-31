/* Il viaggio: una sola rete di 18 nodi che cambia forma a ogni tappa. I testi stanno nella pagina. */
(() => {
const box = document.getElementById('viaggio'), canvas = document.getElementById('palco'), c = canvas.getContext('2d');
const still = matchMedia('(prefers-reduced-motion:reduce)').matches;
const N = 18, all = [...Array(N).keys()], CREAM = [248, 241, 231], SUN = [240, 163, 91], MINT = [139, 201, 192], RUST = [232, 118, 88], DIM = [92, 140, 137];
const hash = (a, b = 7) => { const x = Math.sin(a * 127.1 + b * 311.7) * 43758.5453; return x - Math.floor(x); };
const key = (a, b) => a < b ? a + '-' + b : b + '-' + a, ends = k => k.split('-').map(Number);
const dist = (p, q) => Math.hypot(p[0] - q[0], p[1] - q[1]);

/* Rete libera: nodi a girasole, ognuno legato ai più vicini. */
const mesh = all.map(i => { const r = Math.sqrt((i + .6) / N), t = i * 2.39996 + .4; return [r * Math.cos(t) + (hash(i) - .5) * .12, r * Math.sin(t) * .95 + (hash(i, 3) - .5) * .12]; });
const near = (pos, k) => { const s = new Set(); all.forEach(i => all.filter(j => j !== i).sort((a, b) => dist(pos[i], pos[a]) - dist(pos[i], pos[b])).slice(0, k).forEach(j => s.add(key(i, j)))); return [...s]; };
const links = near(mesh, 2).concat(['0-3', '1-4', '2-7', '5-13', '6-11']).filter((k, i, l) => l.indexOf(k) === i);
const next = edges => { const g = all.map(() => []); edges.forEach(k => { const [a, b] = ends(k); g[a].push(b); g[b].push(a); }); return g; };
const visit = (g, s) => { const d = Array(N).fill(-1), from = [], q = [s]; d[s] = 0; for (const u of q) for (const v of g[u]) if (d[v] < 0) { d[v] = d[u] + 1; from[v] = u; q.push(v); } return { d, from }; };
const between = (g, out = -1) => { const b = Array(N).fill(0); for (const s of all) { if (s === out) continue; const d = Array(N).fill(-1), n = Array(N).fill(0), p = all.map(() => []), q = [s]; d[s] = 0; n[s] = 1; for (const u of q) for (const v of g[u]) { if (v === out) continue; if (d[v] < 0) { d[v] = d[u] + 1; q.push(v); } if (d[v] === d[u] + 1) { n[v] += n[u]; p[v].push(u); } } const x = Array(N).fill(0); for (const w of q.reverse()) { for (const u of p[w]) x[u] += n[u] / n[w] * (1 + x[w]); if (w !== s) b[w] += x[w]; } } return b; };
const G = next(links), full = between(G), top = full.indexOf(Math.max(...full)), without = between(G, top);
const far = [[17, 14], [15, 12], [16, 13]].map(([a, b]) => { const { d, from } = visit(G, a); if (d[b] < 0) return [a]; const p = [b]; while (p[0] !== a) p.unshift(from[p[0]]); return p; });

/* Frecce: strati da sinistra a destra. */
const cols = [[0], [1, 2, 3], [4, 5, 6, 7, 8], [9, 10, 11, 12, 13], [14, 15, 16], [17]], stream = [];
cols.forEach((l, x) => l.forEach((i, y) => stream[i] = [-1.05 + x * .42, l.length < 2 ? 0 : (y / (l.length - 1) - .5) * (.36 * l.length)]));
const flow = cols.slice(1).flatMap((l, x) => { const s = new Set(), pick = (i, from) => [...from].sort((a, b) => Math.abs(stream[a][1] - stream[i][1]) - Math.abs(stream[b][1] - stream[i][1])); l.forEach(i => s.add(key(pick(i, cols[x])[0], i))); cols[x].forEach(i => pick(i, l).slice(0, l.length > 1 ? 2 : 1).forEach(j => s.add(key(i, j)))); return [...s]; });

const ring = all.map(i => [Math.sin(i / N * 6.2832) * .98, -Math.cos(i / N * 6.2832) * .98]), lattice = all.flatMap(i => [key(i, (i + 1) % N), key(i, (i + 2) % N)]), jumps = ['0-8', '3-14', '6-16', '2-11', '5-12', '9-17'];

const at = (cx, cy, r, i, n) => [cx + r * Math.cos(i / n * 6.2832 + cx * 4), cy + r * Math.sin(i / n * 6.2832 + cx * 4)];
const group = i => i % 3, inside = i => i / 3 | 0, home = [[-.55, -.42], [.6, -.36], [.02, .62]];
const three = all.map(i => at(...home[group(i)], .33, inside(i), 6));
const dense = all.flatMap(i => all.filter(j => j > i && group(i) === group(j) && hash(i, j) < .78).map(j => key(i, j))), bridges = ['0-1', '4-8', '3-11', '15-7'];

const hex = i => { const t = (i % 6) / 6 * 6.2832; return [Math.cos(t), Math.sin(t)]; }, storey = i => i / 6 | 0;
const flat = (x, y, l) => [x * .62 + y * .3, y * .2 + (l - 1) * .66];
const layers = [[[0, 1], [1, 2], [0, 2], [3, 4], [2, 3], [4, 5]], [[0, 5], [5, 4], [1, 4], [1, 2], [2, 3]], [[3, 4], [4, 5], [3, 5], [0, 1], [0, 3], [1, 2]]].flatMap((l, k) => l.map(([a, b]) => key(a + k * 6, b + k * 6)));
const pillars = all.filter(i => i < 12).map(i => key(i, i + 6)), faces = [[0, 1, 2], [15, 16, 17]];

const wave = (x, a, b) => Math.min(1, Math.max(0, (x - a) / (b - a)));
/* Ogni tappa dice dove stanno i nodi, quali archi ci sono e come si vedono al tempo t. */
const SCENES = [
  { e: links, p: i => mesh[i],
    begin(t) { const k = Math.floor(t / 4.4) % far.length; this.way = far[k]; this.step = (t % 4.4) * 1.7; },
    n(i) { const k = this.way.indexOf(i); return k >= 0 && k <= this.step ? [15, SUN] : [11, CREAM]; },
    l(a, b) { const k = this.way.findIndex((x, j) => j && key(x, this.way[j - 1]) === key(a, b)); return k > 0 && k <= this.step + .3 ? [6, SUN, 1] : [2.5, MINT, .55]; } },
  { e: links, p: i => mesh[i],
    begin(t) { const x = t % 6.5; this.gone = x > 3 && x < 5.8; this.b = this.gone ? without : full; this.m = Math.max(...this.b); },
    n(i) { if (this.gone && i === top) return [0, RUST]; const v = this.b[i] / this.m; return [8 + v * 19, v > .999 ? SUN : CREAM]; },
    l(a, b) { return this.gone && (a === top || b === top) ? [2.5, RUST, 0] : [2.5, MINT, .55]; },
    over(S, t, o) { if (!this.gone) return; const [x, y] = S(mesh[top]); c.globalAlpha = o * .8; c.strokeStyle = `rgb(${RUST})`; c.lineWidth = 4; c.beginPath(); c.moveTo(x - 9, y - 9); c.lineTo(x + 9, y + 9); c.moveTo(x + 9, y - 9); c.lineTo(x - 9, y + 9); c.stroke(); } },
  { e: flow, p: i => stream[i], begin() {}, n: i => [i === 0 || i === 17 ? 17 : 11, i === 0 || i === 17 ? SUN : CREAM], l: () => [2.5, MINT, .5],
    over(S, t, o, P) { for (const k of flow) { const [a, b] = ends(k), A = P[a], B = P[b], ang = Math.atan2(B.y - A.y, B.x - A.x); c.save(); c.translate(A.x + (B.x - A.x) * .62, A.y + (B.y - A.y) * .62); c.rotate(ang); c.globalAlpha = o * .8; c.fillStyle = `rgb(${MINT})`; c.beginPath(); c.moveTo(7, 0); c.lineTo(-5, -5); c.lineTo(-5, 5); c.fill(); c.restore(); const u = (t * .45 + hash(a, b)) % 1; c.globalAlpha = o * Math.sin(u * 3.1416); c.fillStyle = `rgb(${SUN})`; c.beginPath(); c.arc(A.x + (B.x - A.x) * u, A.y + (B.y - A.y) * u, 4.5, 0, 7); c.fill(); } } },
  { e: lattice.concat(jumps), p: i => ring[i], begin(t) { this.k = (t % 9) * 1.1 - .6; }, n(i) { return [11, jumps.some((j, x) => x < this.k && ends(j).includes(i)) ? SUN : CREAM]; },
    l(a, b) { const j = jumps.indexOf(key(a, b)); return j < 0 ? [2.5, MINT, .55] : [4, SUN, j < this.k ? 1 : 0]; } },
  { e: dense.concat(bridges), p: i => three[i], begin(t) { this.t = t; }, n(i) { return [12, this.t > .5 + inside(i) * .22 + group(i) * .5 ? [SUN, MINT, CREAM][group(i)] : DIM]; }, l: (a, b) => group(a) === group(b) ? [2.5, [SUN, MINT, CREAM][group(a)], .5] : [2, CREAM, .3] },
  { e: dense.concat(bridges), p: i => three[i],
    begin(t) { const k = Math.floor(t / 7) % 3; this.k = Math.floor((t % 7) / .85); if (this.s !== k) { this.s = k; this.d = visit(next(dense.concat(bridges)), [15, 10, 8][k]).d; } },
    n(i) { const x = this.k - this.d[i]; return x < 0 ? [11, CREAM] : x < 2 ? [16, RUST] : [11, DIM]; },
    l(a, b) { const x = Math.min(this.d[a], this.d[b]); return x === this.k - 1 && this.d[a] !== this.d[b] ? [5, RUST, 1] : [2.5, MINT, .4]; } },
  { e: dense.concat(bridges), begin(t) { this.t = t; this.x = .5 - .5 * Math.cos(t * .75); },
    p(i) { const x = this.x || 0, h = home[group(i)], to = [[-.12, -.38], [.16, -.32], [.02, .66]][group(i)]; return at(h[0] + (to[0] - h[0]) * x, h[1] + (to[1] - h[1]) * x, .33 + (group(i) < 2 ? x * .12 : -x * .05), inside(i), 6); },
    n(i) { return [11, group(i) === 2 ? MINT : this.x > .6 && group(i) === 1 ? SUN : group(i) ? CREAM : SUN]; },
    l(a, b) { const u = (this.t * .55 + hash(a, b)) % 1; return [3.5, CREAM, u < .4 ? .9 * Math.sin(u / .4 * 3.1416) : .05]; },
    over(S, t, o) { const [x, y] = S([0, 0]), r = S([1.12, 0])[0] - x, u = t * .55 * 6.2832 / 4; c.globalAlpha = o * .25; c.strokeStyle = `rgb(${MINT})`; c.lineWidth = 2; c.beginPath(); c.arc(x, y, r, 0, 7); c.stroke(); c.globalAlpha = o; c.fillStyle = `rgb(${SUN})`; c.beginPath(); c.arc(x + r * Math.sin(u), y - r * Math.cos(u), 7, 0, 7); c.fill(); } },
  { e: layers.concat(pillars), p: i => flat(...hex(i), storey(i)), begin() {}, n: i => [10, [SUN, CREAM, MINT][storey(i)]], l: (a, b) => b - a === 6 && storey(a) !== storey(b) ? [1.5, CREAM, .22] : [3, [SUN, CREAM, MINT][storey(a)], .8],
    under(S, t, o, P) { for (const l of [2, 1, 0]) { c.globalAlpha = o * .1; c.fillStyle = `rgb(${CREAM})`; c.beginPath(); [[-1.35, -1.3], [1.35, -1.3], [1.35, 1.3], [-1.35, 1.3]].forEach(([x, y], i) => c[i ? 'lineTo' : 'moveTo'](...S(flat(x, y, l)))); c.fill(); } faces.forEach((f, k) => { c.globalAlpha = o * (.38 + .22 * Math.sin(t * 1.6 + k * 2)); c.fillStyle = `rgb(${k ? MINT : SUN})`; c.beginPath(); f.forEach((i, j) => c[j ? 'lineTo' : 'moveTo'](P[i].x, P[i].y)); c.fill(); }); } },
];

let w = 0, h = 0, now = 0, since = 0, last = 0, on = false, running = false;
const P = all.map(i => ({ x: null, r: 0, c: [...CREAM] })), L = new Map(), shown = SCENES.map((_, i) => i ? 0 : 1);
const S = ([x, y]) => { const k = Math.min(w * .4, h * .42); return [w / 2 + x * k, h / 2 + y * k]; };
const mix = (a, b, q) => a.map((v, i) => v + (b[i] - v) * q), rgb = v => `rgb(${v.map(Math.round)})`;
function frame(time) {
  const dt = Math.min(.05, (time - last) / 1000 || .016), q = still ? 1 : 1 - Math.exp(-dt * 5), t = still ? 2.4 : Math.max(0, (time - since) / 1000), s = SCENES[now], z = Math.min(1, Math.max(.62, Math.min(w, h) / 440)); last = time;
  s.begin(t); shown.forEach((v, i) => shown[i] = v + ((i === now ? 1 : 0) - v) * q);
  all.forEach(i => { const [x, y] = S(s.p(i)), [r, col] = s.n(i), p = P[i]; if (p.x === null) Object.assign(p, { x, y, r }); p.x += (x - p.x) * q; p.y += (y - p.y) * q; p.r += (r * z - p.r) * q * (still ? 1 : 1.3); p.c = mix(p.c, col, q); });
  for (const k of s.e) if (!L.has(k)) L.set(k, { a: 0, w: 2, c: MINT });
  const own = new Set(s.e);
  c.clearRect(0, 0, w, h); if (shown[now] > .02) s.under?.(S, t, shown[now], P);
  c.lineCap = 'round';
  for (const [k, e] of L) { const [a, b] = ends(k), [lw, col, o] = own.has(k) ? s.l(a, b) : [e.w, e.c, 0]; e.a += (o - e.a) * q; e.w += (lw * z - e.w) * q; e.c = mix(e.c, col, q); if (e.a < .01) { if (!own.has(k)) L.delete(k); continue; } c.globalAlpha = e.a; c.strokeStyle = rgb(e.c); c.lineWidth = e.w; c.beginPath(); c.moveTo(P[a].x, P[a].y); c.lineTo(P[b].x, P[b].y); c.stroke(); }
  if (shown[now] > .02) s.over?.(S, t, shown[now], P);
  c.globalAlpha = 1; for (const p of P) if (p.r > .5) { c.fillStyle = rgb(p.c); c.beginPath(); c.arc(p.x, p.y, p.r, 0, 7); c.fill(); }
}
const loop = t => { if (!on || document.hidden) { running = false; return; } frame(t); requestAnimationFrame(loop); };
const wake = () => { if (still) frame(performance.now()); else if (on && !running) { running = true; last = performance.now(); requestAnimationFrame(loop); } };
new ResizeObserver(() => { const r = Math.min(2, devicePixelRatio || 1); w = canvas.clientWidth; h = canvas.clientHeight; canvas.width = w * r; canvas.height = h * r; c.setTransform(r, 0, 0, r, 0, 0); P.forEach(p => p.x = null); frame(performance.now()); }).observe(canvas);
new IntersectionObserver(e => { on = e.at(-1).isIntersecting; wake(); }).observe(canvas);
document.addEventListener('visibilitychange', wake);

/* I mondi in fila: ogni gruppo di punti apre la sua tappa, ed Ed ci cammina sopra. */
const steps = [...box.querySelectorAll('[data-da]')], range = s => [+s.dataset.da, +s.dataset.a], total = range(steps.at(-1))[1], path = document.getElementById('fila');
path.insertAdjacentHTML('beforeend', steps.map(s => { const [a, b] = range(s); return `<button style="flex:${b - a + 1}" aria-label="${s.querySelector('h3').textContent}">${'<i></i>'.repeat(b - a + 1)}</button>`; }).join(''));
const groups = [...path.querySelectorAll('button')], dots = [...path.querySelectorAll('i')], who = document.getElementById('passo'), ed = mascotte(who, 'hello'); let timer = 0;
function show(k) {
  now = (k + steps.length) % steps.length; since = performance.now(); const [a, b] = range(steps[now]);
  steps.forEach((s, i) => s.classList.toggle('ora', i === now)); groups.forEach((g, i) => { g.classList.toggle('ora', i === now); g.setAttribute('aria-current', i === now ? 'step' : 'false'); });
  dots.forEach((d, i) => d.classList.toggle('si', i < b)); who.style.left = (a + b - 1) / 2 / total * 100 + '%';
  ed.mood(['hello', 'think', 'point', 'think', 'happy', 'sad', 'hello', 'happy'][now]); wake();
}
/* Avanza da solo finché nessuno sceglie. */
const pick = k => { document.getElementById('tappe').setAttribute('aria-live', 'polite'); clearInterval(timer); timer = -1; show(k); };
groups.forEach((g, i) => g.onclick = () => pick(i)); document.getElementById('prima').onclick = () => pick(now - 1); document.getElementById('dopo').onclick = () => pick(now + 1);
let x0 = null; box.addEventListener('touchstart', e => x0 = e.touches[0].clientX, { passive: true }); box.addEventListener('touchend', e => { const d = e.changedTouches[0].clientX - x0; if (x0 !== null && Math.abs(d) > 60) pick(now + (d < 0 ? 1 : -1)); x0 = null; }, { passive: true });
if (!still) new IntersectionObserver(e => { if (timer < 0) return; clearInterval(timer); timer = e.at(-1).isIntersecting ? setInterval(() => { if (!document.hidden && !box.querySelector('.viaggio').matches(':hover,:focus-within')) show(now + 1); }, 6500) : 0; }, { threshold: .4 }).observe(box);
show(0);
})();
