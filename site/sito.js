/* Rompicapo, misure, schede e schermate della pagina principale. I testi stanno nella pagina, in #testi. */
(() => {
const $ = i => document.getElementById(i), T = JSON.parse($('testi').textContent), still = matchMedia('(prefers-reduced-motion:reduce)').matches;
const chip = t => t.replace(/\{(\d+)\}/g, '<span class="nd">$1</span>');
logo($('logo'), true); const ed = mascotte($('ed'), 'hello'); mascotte($('saluto'), 'hello');
addEventListener('pointermove', e => { if (e.pointerType === 'mouse') ed.look(e.clientX, e.clientY); }, { passive: true });

/* Misure su reti piccole. g[i] è l'insieme dei vicini del nodo i; il nodo 0 non esiste. */
const from = (g, s, out) => { const d = { [s]: 0 }, q = [s]; for (const u of q) for (const v of g[u]) if (v !== out && !(v in d)) { d[v] = d[u] + 1; q.push(v); } return d; };
const nodes = g => g.map((_, i) => i).slice(1), size = g => nodes(g).reduce((n, i) => n + g[i].size, 0) / 2;
const pairs = l => l.flatMap((a, i) => l.slice(i + 1).map(b => [a, b])), closed = (g, i) => pairs([...g[i]]).filter(([a, b]) => g[a].has(b)).length;
const triangles = g => nodes(g).reduce((n, i) => n + closed(g, i), 0) / 3, reach = (g, s, out) => Object.keys(from(g, s, out)).length;
const routes = (g, s, t) => { const d = from(g, s), n = { [s]: 1 }; for (const v of Object.keys(d).map(Number).sort((a, b) => d[a] - d[b])) if (v !== s) n[v] = [...g[v]].filter(u => d[u] === d[v] - 1).reduce((k, u) => k + n[u], 0); return [d[t], n[t] || 0]; };
/* Come nell'app: la closeness si calcola dentro la componente, la betweenness è divisa per le coppie. */
const MEASURES = [
  (g, i) => g[i].size,
  (g, i) => { const d = Object.values(from(g, i)); return d.length > 1 ? (d.length - 1) / d.reduce((a, b) => a + b) : 0; },
  (g, i) => { const c = Object.keys(from(g, i)).map(Number), o = c.filter(x => x !== i); let b = 0; for (const [s, t] of pairs(o)) { const [d, n] = routes(g, s, t), [a, x] = routes(g, s, i), [e, y] = routes(g, i, t); if (a + e === d) b += x * y / n; } return o.length > 1 ? b / (o.length * (o.length - 1) / 2) : 0; },
  (g, i) => g[i].size > 1 ? closed(g, i) / (g[i].size * (g[i].size - 1) / 2) : 0,
];
globalThis.misure = (n, edges) => { const g = make(n, edges); return MEASURES.map(f => nodes(g).map(i => f(g, i))); };
const make = (n, edges) => { const g = Array.from({ length: n + 1 }, () => new Set()); edges.forEach(([a, b]) => { g[a].add(b); g[b].add(a); }); return g; };
const flip = (g, a, b) => { if (g[a].has(b)) { g[a].delete(b); g[b].delete(a); } else { g[a].add(b); g[b].add(a); } };

/* Una rete toccabile: [paint] dice colore e grandezza di ogni nodo. */
function net(svg, at, edges, paint) {
  let g = make(at.length, edges), s = 0, fresh = '';
  const draw = () => {
    const focus = svg.contains(document.activeElement) && document.activeElement.dataset.n, look = paint(g, s);
    svg.innerHTML = nodes(g).flatMap(a => [...g[a]].filter(b => b > a).map(b => `<path class="${fresh === a + '-' + b ? 'new' : ''}" d="M${at[a - 1]}L${at[b - 1]}" stroke="var(--ink)" stroke-width="4" stroke-linecap="round"/>`)).join('')
      + at.map(([x, y], i) => { const o = look(i + 1); return `<g data-n="${i + 1}" tabindex="0" role="button" aria-label="${T.nodo} ${i + 1}${o.say ? ', ' + o.say : ''}"><circle cx="${x}" cy="${y}" r="34" fill="transparent"/>${s === i + 1 ? `<circle cx="${x}" cy="${y}" r="${o.r + 8}" fill="none" stroke="var(--sun)" stroke-width="5"/>` : ''}<circle cx="${x}" cy="${y}" r="${o.r}" fill="${o.fill}" stroke="var(--main)" stroke-width="2.5"/><text x="${x}" y="${y + 6}" fill="${o.ink}">${i + 1}</text></g>`; }).join('');
    if (focus) svg.querySelector(`[data-n="${focus}"]`)?.focus();
  };
  const tap = e => { const k = +e.target.closest('[data-n]')?.dataset.n; if (!k) return; fresh = ''; if (!s) s = k; else { if (s !== k) { flip(g, s, k); fresh = Math.min(s, k) + '-' + Math.max(s, k); } s = 0; } draw(); };
  svg.onclick = tap; svg.onkeydown = e => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); tap(e); } };
  draw(); return { draw, set(l) { g = make(at.length, l); s = 0; fresh = ''; draw(); } };
}

const joined = g => reach(g, 1) === g.length - 1;
const GAMES = [
  { e: [[1, 2], [1, 6]], r: [g => size(g) <= 6, joined, g => g[1].size === 3, g => triangles(g) === 1] },
  { e: [[1, 2], [4, 5]], r: [g => size(g) <= 6, joined, g => g[2].size === 3, g => from(g, 1)[4] === 4] },
  { e: [[1, 2], [4, 5]], r: [g => size(g) <= 8, joined, g => triangles(g) === 2, g => joined(g) && reach(g, 1, 4) < 5] },
];
let round = 0, best = 0;
const game = net($('gioco'), [[200, 34], [345, 96], [312, 232], [200, 268], [88, 232], [55, 96]], GAMES[0].e, (g, s) => {
  const ok = GAMES[round].r.map(f => f(g)), n = ok.filter(Boolean).length, win = n === ok.length, end = round === GAMES.length - 1;
  $('regole').innerHTML = T.giochi[round].map((t, i) => `<li class="${ok[i] ? 'ok' : ''}"><i>${ok[i] ? '✓' : ''}</i><span>${chip(t)}</span></li>`).join('');
  ed.mood(win ? 'happy' : !ok[0] ? 'sad' : s ? 'point' : n > best ? 'hello' : 'idle'); best = n; $('altro').hidden = !win || end;
  $('say').textContent = win ? end ? T.dice.fine : T.dice.fatto : !ok[0] ? T.dice.troppi : s ? T.dice.ora.replace('#', s) : n === ok.length - 1 ? T.dice.una : T.dice.via;
  return () => ({ r: 23, fill: win ? 'var(--main)' : 'var(--paper)', ink: win ? 'var(--on)' : 'var(--ink)' });
});
$('altro').onclick = () => { round++; best = 0; game.set(GAMES[round].e); $('gioco').querySelector('g').focus({ preventScroll: true }); };

let m = 2; const num = x => x.toLocaleString(T.decimali, { maximumFractionDigits: 2 });
const board = net($('rete'), [[62, 60], [62, 250], [150, 155], [215, 75], [285, 175], [350, 75], [350, 275]], [[1, 2], [1, 3], [2, 3], [3, 4], [4, 5], [5, 6], [5, 7], [6, 7]], g => {
  const x = nodes(g).map(i => MEASURES[m](g, i)), max = Math.max(...x), first = nodes(g).filter(i => max > 0 && x[i - 1] > max - 1e-9);
  $('esito').innerHTML = T.misure[m][1] + `<b>${(first.length > 1 ? T.testa[1] : first.length ? T.testa[0] : T.testa[2]).replace('#', first.join(', '))}</b>`;
  return i => { const v = x[i - 1], top = first.includes(i); return { r: 19 + (max ? v / max : 0) * 15, fill: top ? 'var(--sun)' : 'var(--paper)', ink: top ? '#2e2825' : 'var(--ink)', say: num(v) }; };
});
const tabs = $('misure'); tabs.innerHTML = T.misure.map(([n], i) => `<button role="tab" aria-selected="${i === m}">${n}</button>`).join('');
const measure = i => { m = i; [...tabs.children].forEach((b, k) => b.setAttribute('aria-selected', k === m)); board.draw(); };
tabs.onclick = e => { const i = [...tabs.children].indexOf(e.target); if (i >= 0) measure(i); };
tabs.onkeydown = e => { const d = { ArrowRight: 1, ArrowLeft: -1 }[e.key]; if (!d) return; const i = (m + d + tabs.children.length) % tabs.children.length; measure(i); tabs.children[i].focus(); };

/* Schermate: scorrono da sole finché nessuno sceglie una voce. */
const items = [...$('lista').querySelectorAll('button')], photo = $('foto'), src = b => photo.getAttribute('src').replace(/((?:it|en)-)\w+(?=\.webp)/, '$1' + b.dataset.s); let open = 0, timer = 0;
const small = matchMedia('(max-width:860px)'), phone = photo.parentElement, column = phone.parentElement;
/* Sul telefono la schermata sta dentro la voce aperta: altrove non si vedrebbe cambiare. */
const place = () => (small.matches ? items[open].nextElementSibling : column).append(phone);
small.addEventListener('change', place); place();
const show = i => { open = i; if (small.matches) place(); items.forEach((b, k) => b.setAttribute('aria-expanded', k === i)); const im = new Image(); im.onload = im.onerror = () => { if (open !== i) return; photo.src = im.src; photo.classList.remove('nuova'); void photo.offsetWidth; photo.classList.add('nuova'); }; im.src = src(items[i]); };
$('lista').onclick = e => { const i = items.indexOf(e.target.closest('button')); if (i < 0) return; clearInterval(timer); timer = -1; show(i); if (small.matches) setTimeout(() => items[i].scrollIntoView({ block: 'start' }), 370); };
if (!still && !small.matches) new IntersectionObserver(e => { if (timer < 0) return; clearInterval(timer); timer = e.at(-1).isIntersecting ? setInterval(() => { if (!document.hidden && !$('lista').matches(':hover,:focus-within')) show((open + 1) % items.length); }, 5000) : 0; }, { threshold: .35 }).observe($('lista'));

/* Mazzo di schede. */
const cards = [...$('mazzo').children];
const stack = () => cards.forEach((c, i) => { c.dataset.p = Math.min(i, 3); c.tabIndex = i ? -1 : 0; if (i) c.setAttribute('aria-hidden', 'true'); else c.removeAttribute('aria-hidden'); });
const turn = () => { const b = cards[0].classList.toggle('girata'); cards[0].setAttribute('aria-pressed', b); };
$('mazzo').onclick = $('gira').onclick = turn; stack();
$('avanti').onclick = () => { const c = cards.shift(); cards.push(c); c.classList.remove('girata'); c.setAttribute('aria-pressed', false); c.classList.add('via'); stack(); setTimeout(() => c.classList.remove('via'), 450); };

/* "Come si installa?" apre la sua risposta. */
const help = () => { if (location.hash === '#installare') $('installare').open = true; }; addEventListener('hashchange', help); help();
document.addEventListener('click', e => { const a = e.target.closest('[data-l]'); if (!a) return; try { localStorage.setItem('lingua', a.dataset.l); } catch {} });
})();
