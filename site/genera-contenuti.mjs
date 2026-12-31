// Riscrive livelli e schede della versione web a partire dall'app, e le pagine in inglese: node site/genera-contenuti.mjs
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import * as inglese from './inglese.mjs';
const file = p => new URL(p, import.meta.url), text = p => readFileSync(file(p), 'utf8'), json = p => JSON.parse(text(p));
const texts = dir => Object.fromEntries(['strings', 'strings_content'].flatMap(f => [...text(`../app/src/main/res/${dir}/${f}.xml`).matchAll(/<string name="(\w+)"[^>]*>([^<]*)</g)])
  .map(m => [m[1], m[2].replaceAll('&amp;', '&').replaceAll('&lt;', '<').replaceAll('&gt;', '>')]));
const head = '/* Generato da genera-contenuti.mjs: non modificare a mano. */\n';
const shape = o => ({ n: o.nodes, ...(o.directed && { dir: true }), ...(o.sideA && { side: o.sideA }) });

// Nel browser ci sono i sei mondi in cui si costruisce soltanto.
const WEB = [1, 2, 4, 5, 11, 13];
const world = Object.fromEntries([...text('../engine/src/main/kotlin/com/dontpanicapps/mostlyconnected/engine/Constraint.kt').matchAll(/[A-Z_]+\("(\w+)", (\d+)\)/g)].map(m => [m[1], WEB.indexOf(+m[2])]));
const swap = (s, from, to) => { if (!(from instanceof RegExp ? from.test(s) : s.includes(from))) throw Error(`Testo cambiato: ${from}`); return s.replace(from, to); };

// Nel browser i nodi si collegano toccandoli e si spostano trascinandoli. Il mondo dei cicli non c'è, quindi la parola va spiegata.
const web = {
  it: s => ({
    edges: swap(s.tut_edges_text, /Trascina da un nodo.*?Tieni premuto un nodo per spostarlo/, 'Tocca due nodi per tendere un elastico tra loro. Ritoccali, o tocca l’elastico, per toglierlo. Trascina un nodo per spostarlo'),
    bridge: swap(s.tut_bridge_text, 'Gli archi di un ciclo', 'Gli archi di un ciclo, cioè di un giro chiuso,'),
  }),
  en: s => ({
    edges: swap(s.tut_edges_text, /Drag from one node.*?Hold a node to move it/, 'Tap two nodes to stretch an elastic between them. Tap them again, or tap the elastic, to remove it. Drag a node to move it'),
    bridge: swap(s.tut_bridge_text, 'The edges of a cycle', 'The edges of a cycle, that is of a closed loop,'),
  }),
};

function contents(language, dir, folder) {
  const strings = texts(dir), own = web[language](strings);
  const worlds = json('../content/src/main/resources/campaign.json').filter(w => WEB.includes(w.id)).map(w => ({
    name: strings[`world_${w.id}`], about: strings[`world_${w.id}_about`],
    l: w.levels.map(l => ({ ...shape(l), max: l.maxEdges, c: l.constraints, sol: l.solution })),
  }));
  writeFileSync(file(`${folder}/levels.js`), head + 'globalThis.WORLDS=' + JSON.stringify(worlds).replaceAll('{"n":', '\n{"n":') + ';\n');
  const cards = Object.fromEntries(json('../content/src/main/resources/tutorials.json').filter(t => world[t.metric] >= 0).map(t => [t.metric, {
    h: strings[`tut_${t.metric}_title`], p: own[t.metric] ?? strings[`tut_${t.metric}_text`], ...shape(t), E: t.edges, c: t.goal,
    live: strings[`tut_${t.metric}_live`], goal: strings[`tut_${t.metric}_goal`], w: world[t.metric],
  }]));
  writeFileSync(file(`${folder}/tutorials.js`), head + 'globalThis.TUT=' + JSON.stringify(cards).replaceAll('},"', '},\n"') + ';\n');
}
mkdirSync(file('en/gioca/'), { recursive: true });
mkdirSync(file('en/apri/'), { recursive: true });
contents('it', 'values-it', 'gioca');
contents('en', 'values', 'en/gioca');

// Le pagine in inglese: stesso codice, testi sostituiti.
const ITALIAN = /[àèéìòù]|\b(il|gli|della|delle|degli|che|con|non|nodo|nodi|archi|livello|livelli|grado|tocca|una?|sono|dei|dal|nel)\b/i;
function translate(from, to, pairs) {
  let s = text(from)
    .replace(/<script>\/\* Lingua:.*?<\/script>\n/s, '') // la scelta automatica vale solo per le pagine in italiano
    .replace(/^\s*\/\*[^\n]*\*\/\n/gm, '').replace(/\/\*[^*\n]*[a-z]{3}[^*\n]*\*\//g, '');
  for (const [a, b] of pairs) {
    if (!s.includes(a)) throw Error(`${from}: manca "${a}"`);
    s = s.replaceAll(a, b);
  }
  // Restano in italiano solo il collegamento all'altra lingua e i nomi nel codice.
  const left = s.replace(/<a [^>]*lang="it".*?<\/a>/g, '').replace(/<style>.*?<\/style>/gs, '').match(/>[^<>{}]*[a-zà-ù]{2,}[^<>{}]*<|'[^'\n]*[a-zà-ù]{2,}[^'\n]*'|`[^`\n]*`|"[^"\n]*[a-zà-ù]{2,}[^"\n]*"/g)?.filter(x => ITALIAN.test(x.replace(/\$\{[^}]*\}/g, '')));
  if (left?.length) throw Error(`${to}: resta italiano\n${left.map(x => x.slice(0, 200)).join('\n')}`);
  const note = 'Generato da genera-contenuti.mjs: non modificare a mano.';
  writeFileSync(file(to), to.endsWith('.js') ? `/* ${note} */\n${s}` : s.replace('<head>', `<head><!-- ${note} -->`));
}
translate('index.html', 'en/index.html', inglese.home);
translate('privacy.html', 'en/privacy.html', inglese.privacy);
translate('apri/index.html', 'en/apri/index.html', inglese.open);
translate('gioca/index.html', 'en/gioca/index.html', inglese.game);
translate('gioca/engine.js', 'en/gioca/engine.js', inglese.engine);
