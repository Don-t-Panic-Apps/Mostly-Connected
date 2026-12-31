// Aggiorna il sito a partire dall'app: numeri, nomi dei mondi, schede di esempio e pagine in inglese. node site/genera-contenuti.mjs
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import * as inglese from './inglese.mjs';
const file = p => new URL(p, import.meta.url), text = p => readFileSync(file(p), 'utf8'), json = p => JSON.parse(text(p));
const texts = dir => Object.fromEntries(['strings', 'strings_content'].flatMap(f => [...text(`../app/src/main/res/${dir}/${f}.xml`).matchAll(/<string name="(\w+)"[^>]*>([^<]*)</g)])
  .map(m => [m[1], m[2].replaceAll('&amp;', '&').replaceAll('&lt;', '<').replaceAll('&gt;', '>')]));
// Quello che c'è nell'app, contato nel suo codice: il sito non può restare indietro.
const KT = '../app/src/main/kotlin/com/dontpanicapps/mostlyconnected/', ENGINE = '../engine/src/main/kotlin/com/dontpanicapps/mostlyconnected/engine/';
const entries = (path, name) => { const body = text(path).match(new RegExp(`enum class ${name}\\b[^{]*\\{([^}]*?)(;|\\n\\})`, 's')); if (!body) throw Error(`Manca ${name}`); return body[1].replace(/\/\*.*?\*\//gs, '').replace(/\((?:[^()]|\([^()]*\))*\)/g, '').split(',').filter(x => x.trim()).length; };
const worlds = json('../content/src/main/resources/campaign.json'), cards = json('../content/src/main/resources/cards.json'), english = json('../content/src/main/resources/cards_en.json');
const numbers = {
  mondi: worlds.length, livelli: worlds.flatMap(w => w.levels).length, schede: cards.length,
  strumenti: entries(`${KT}game/Workshop.kt`, 'LabTool'), algoritmi: entries(`${ENGINE}Steps.kt`, 'Algorithm'), traguardi: entries(`${KT}game/Progress.kt`, 'Achievement'),
};
const inks = Object.fromEntries([...text(`${KT}ui/Scene.kt`).matchAll(/'(\w)' to Color\(0xFF(\w{6})\)/g)].map(m => [m[1], '#' + m[2].toLowerCase()]));

// Le formule delle schede diventano MathML. Stessa grammatica di Formula.kt.
function math(source) {
  const s = source.replaceAll('\\left', '').replaceAll('\\right', ''); let i = 0;
  const safe = t => t.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  const group = () => { if (s[i++] !== '{') throw Error(source); const r = line(); if (s[i++] !== '}') throw Error(source); return `<mrow>${r}</mrow>`; };
  const atom = () => {
    if (s.startsWith('\\frac', i)) { i += 5; return `<mfrac>${group()}${group()}</mfrac>`; }
    if (s.startsWith('\\sum', i)) { i += 4; return '<mo>∑</mo>'; }
    if (s.startsWith('\\t{', i)) { const end = s.indexOf('}', i), t = s.slice(i + 3, end); i = end + 1; return `<mtext>${safe(t)}</mtext>`; }
    if (s[i] === '\\') { i += 2; return `<mo stretchy="false">${s[i - 1]}</mo>`; }
    const number = s.slice(i).match(/^\d+/); if (number) { i += number[0].length; return `<mn>${number[0]}</mn>`; }
    const c = s[i++]; return c === ' ' ? '' : /\p{L}/u.test(c) ? `<mi>${c}</mi>` : `<mo${/[()[\]|]/.test(c) ? ' stretchy="false"' : ''}>${safe(c)}</mo>`;
  };
  const line = () => { let out = ''; while (i < s.length && s[i] !== '}') { const sum = s.startsWith('\\sum', i), base = atom(); let below, above; while (s[i] === '_' || s[i] === '^') if (s[i++] === '_') below = group(); else above = group(); const tag = below && above ? (sum ? 'munderover' : 'msubsup') : below ? (sum ? 'munder' : 'msub') : above ? (sum ? 'mover' : 'msup') : ''; out += tag ? `<${tag}>${base}${below ?? ''}${above ?? ''}</${tag}>` : base; } return out; };
  const out = line(); if (i < s.length) throw Error(source); return out;
}

/** Riempie numeri, mondi e schede in una pagina. Con [language] vuota li svuota. */
const SAMPLE = ['cc', 'thr', 'bet', 'ba', 'mod'];
function fill(page, language) {
  const strings = language && texts(language === 'it' ? 'values-it' : 'values');
  const card = key => {
    const it = cards.find(c => c.metric === key), c = language === 'it' ? it : { ...it, ...english.find(x => x.metric === key) }, m = f => `<math>${math(f)}</math>`;
    const drawing = `<svg viewBox="0 0 160 100" aria-hidden="true"><path d="M0 0h160v100h-160z" fill="${inks[it.ground]}"/>${it.layers.map(([k, d, w]) => `<path d="${d}" ${w ? `fill="none" stroke="${inks[k]}" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"` : `fill="${inks[k]}"`}/>`).join('')}</svg>`;
    return `<button class="carta" aria-pressed="false"><span class="fronte">${drawing}<b>${strings[`tut_${key}_title`]}</b><em>${c.simple}</em></span><span class="retro"><b>${strings[`tut_${key}_title`]}</b><span>${c.definition}</span><math display="block">${math(c.formula)}</math><span class="leg">${c.legend.map(([f, t]) => `${m(f)}<span>${t}</span>`).join('')}</span></span></button>`;
  };
  return page
    .replace(/(<span data-n="(\w+)">)[^<]*/g, (_, tag, k) => { if (!(k in numbers)) throw Error(`Numero ignoto: ${k}`); return tag + (language ? numbers[k] : ''); })
    .replace(/(data-mondi="(\d+)-(\d+)">)[^<]*/g, (_, tag, a, b) => { if (!language) return tag; return tag + worlds.filter(w => w.id >= a && w.id <= b).map(w => strings[`world_${w.id}`]).join(', '); })
    .replace(/(id="mazzo">).*?(?=<\/div>)/s, (_, tag) => tag + (language ? SAMPLE.map(card).join('') : ''));
}
writeFileSync(file('index.html'), fill(text('index.html'), 'it'));
mkdirSync(file('en/apri/'), { recursive: true });

// Le pagine in inglese: stesso codice, testi sostituiti.
const ITALIAN = /[àèéìòù]|\b(il|gli|della|delle|degli|che|con|non|nodo|nodi|archi|livello|livelli|grado|tocca|una?|sono|dei|dal|nel)\b/i;
function translate(from, to, pairs) {
  let s = fill(text(from), '')
    .replace(/<script>\/\* Lingua:.*?<\/script>\n/s, '') // la scelta automatica vale solo per le pagine in italiano
    .replace(/^\s*\/\*[^\n]*\*\/\n/gm, '').replace(/\/\*[^*\n]*[a-z]{3}[^*\n]*\*\//g, '');
  for (const [a, b] of pairs) {
    if (!s.includes(a)) throw Error(`${from}: manca "${a}"`);
    s = s.replaceAll(a, b);
  }
  // Restano in italiano solo il collegamento all'altra lingua e i nomi nel codice.
  const left = s.replace(/<a [^>]*lang="it".*?<\/a>/g, '').replace(/<style>.*?<\/style>/gs, '').replace(/ data-n="\w+"|"\w+":/g, '').match(/>[^<>{}]*[a-zà-ù]{2,}[^<>{}]*<|'[^'\n]*[a-zà-ù]{2,}[^'\n]*'|`[^`\n]*`|"[^"\n]*[a-zà-ù]{2,}[^"\n]*"/g)?.filter(x => ITALIAN.test(x.replace(/\$\{[^}]*\}/g, '')));
  if (left?.length) throw Error(`${to}: resta italiano\n${left.map(x => x.slice(0, 200)).join('\n')}`);
  const note = 'Generato da genera-contenuti.mjs: non modificare a mano.';
  writeFileSync(file(to), fill(s.replace('<head>', `<head><!-- ${note} -->`), 'en'));
}
translate('index.html', 'en/index.html', inglese.home);
translate('privacy.html', 'en/privacy.html', inglese.privacy);
translate('apri/index.html', 'en/apri/index.html', inglese.open);
