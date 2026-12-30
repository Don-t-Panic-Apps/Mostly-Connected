// Riscrive livelli e schede della versione web a partire dall'app: node site/genera-contenuti.mjs
import { readFileSync, writeFileSync } from 'node:fs';
const file = p => new URL(p, import.meta.url), text = p => readFileSync(file(p), 'utf8'), json = p => JSON.parse(text(p));
const strings = Object.fromEntries(['strings', 'strings_content'].flatMap(f => [...text(`../app/src/main/res/values/${f}.xml`).matchAll(/<string name="(\w+)"[^>]*>([^<]*)</g)])
  .map(m => [m[1], m[2].replaceAll('&amp;', '&').replaceAll('&lt;', '<').replaceAll('&gt;', '>')]));
const head = '/* Generato da genera-contenuti.mjs: non modificare a mano. */\n';
const shape = o => ({ n: o.nodes, ...(o.directed && { dir: true }), ...(o.sideA && { side: o.sideA }) });

// Nel browser ci sono i sei mondi in cui si costruisce soltanto.
const WEB = [1, 2, 4, 5, 9, 10];
const worlds = json('../content/src/main/resources/campaign.json').filter(w => WEB.includes(w.id)).map(w => ({
  name: strings[`world_${w.id}`], about: strings[`world_${w.id}_about`],
  l: w.levels.map(l => ({ ...shape(l), max: l.maxEdges, c: l.constraints, sol: l.solution })),
}));
writeFileSync(file('gioca/levels.js'), head + 'globalThis.WORLDS=' + JSON.stringify(worlds).replaceAll('{"n":', '\n{"n":') + ';\n');

const world = Object.fromEntries([...text('../engine/src/main/kotlin/com/dontpanicapps/mostlyconnected/engine/Constraint.kt').matchAll(/[A-Z_]+\("(\w+)", (\d+)\)/g)].map(m => [m[1], WEB.indexOf(+m[2])]));
// Nel browser i nodi si collegano toccandoli e si spostano trascinandoli.
const web = { edges: strings.tut_edges_text.replace(/Trascina da un nodo.*?Tieni premuto un nodo per spostarlo/, 'Tocca due nodi per tendere un elastico tra loro. Ritoccali, o tocca l’elastico, per toglierlo. Trascina un nodo per spostarlo'),
  // Qui il mondo dei cicli non c'è, quindi la parola va spiegata.
  bridge: strings.tut_bridge_text.replace('Gli archi di un ciclo', 'Gli archi di un ciclo, cioè di un giro chiuso,') };
const cards = Object.fromEntries(json('../content/src/main/resources/tutorials.json').filter(t => world[t.metric] >= 0).map(t => [t.metric, {
  h: strings[`tut_${t.metric}_title`], p: web[t.metric] ?? strings[`tut_${t.metric}_text`], ...shape(t), E: t.edges, c: t.goal,
  live: strings[`tut_${t.metric}_live`], goal: strings[`tut_${t.metric}_goal`], w: world[t.metric],
}]));
writeFileSync(file('gioca/tutorials.js'), head + 'globalThis.TUT=' + JSON.stringify(cards).replaceAll('},"', '},\n"') + ';\n');
