// Riscrive gioca/levels.js a partire dai livelli dell'app: node site/genera-livelli.mjs
import { readFileSync, writeFileSync } from 'node:fs';
const read = p => JSON.parse(readFileSync(new URL(p, import.meta.url)));
const names = [
  ['Basi', 'Archi, grado, densità, componenti'],
  ['Cammini', 'Cammino minimo e cammino qualsiasi, eccentricità, diametro'],
  ['Struttura', 'Triangoli, clustering, ponti, articolazioni'],
  ['Centralità', 'Grado, closeness, betweenness di nodi e archi'],
  ['Diretti', 'Gradi entranti e uscenti, cammini orientati, componenti forti, reciprocità'],
  ['Bipartiti', 'Due insiemi, quadrati, proiezioni'],
];
const level = l => ({ n: l.nodes, ...(l.directed && { dir: true }), ...(l.sideA && { side: l.sideA }), max: l.maxEdges, c: l.constraints, sol: l.solution });
const worlds = read('../content/src/main/resources/campaign.json').map((w, i) => ({ name: names[i][0], about: names[i][1], l: w.levels.map(level) }));
writeFileSync(new URL('gioca/levels.js', import.meta.url), '/* Generato da genera-livelli.mjs: non modificare a mano. */\nglobalThis.WORLDS=' + JSON.stringify(worlds, null, 0).replaceAll('{"n":', '\n{"n":') + ';\n');
