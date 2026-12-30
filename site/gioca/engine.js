/* Mostly Connected – motore: metriche, vincoli, risolutore, generatore. Nessuna dipendenza dal DOM.
   Grafo: {n, a, dir, side} con a[i] = maschera di bit dei vicini (nodi 1..n); se dir, dei successori.
   side = maschera dei nodi del lato A in un bipartito, 0 se non c'è partizione. */
(function(root){
const bit=i=>1<<i, pc=x=>{let c=0;while(x){x&=x-1;c++}return c};
const bits=x=>{const r=[];for(let i=0;x>>i;i++)if(x>>i&1)r.push(i);return r};
const mk=(L,E=[])=>{const n=L.n||L,g={n,a:new Array(n+1).fill(0),dir:!!L.dir,side:(L.side||[]).reduce((x,i)=>x|bit(i),0)};for(const[u,v]of E){g.a[u]|=bit(v);if(!g.dir)g.a[v]|=bit(u)}return g};
const flip=(g,u,v)=>{g.a[u]^=bit(v);if(!g.dir)g.a[v]^=bit(u)};
/* coppie ammesse: ordinate se diretto, solo tra i due lati se bipartito */
const allowed=g=>{const r=[];for(let u=1;u<=g.n;u++)for(let v=g.dir?1:u+1;v<=g.n;v++)if(u!==v&&!(g.side&&(g.side>>u&1)===(g.side>>v&1)))r.push([u,v]);return r};
const tot=g=>{if(g.side){const k=pc(g.side);return k*(g.n-k)}return g.n*(g.n-1)/(g.dir?1:2)};
const has=(g,u,v)=>g.a[u]>>v&1;
const edges=g=>{const r=[];for(let u=1;u<=g.n;u++)for(let v=g.dir?1:u+1;v<=g.n;v++)if(has(g,u,v))r.push([u,v]);return r};
const m=g=>{let s=0;for(let i=1;i<=g.n;i++)s+=pc(g.a[i]);return g.dir?s:s/2};
const rev=g=>g.dir?mk(g,edges(g).map(([u,v])=>[v,u])):g;
const und=g=>g.dir?mk(g.n,edges(g)):g;
const deg=(g,v)=>pc(g.a[v]);
/* componente di s; skip = nodo escluso */
const reach=(g,s,skip=0)=>{let seen=bit(s),f=seen,no=skip?bit(skip):0;while(f){let x=0;for(const i of bits(f))x|=g.a[i];f=x&~seen&~no;seen|=f}return seen};
const comps=(g,skip=0)=>{const r=[];let done=skip?bit(skip):0;for(let i=1;i<=g.n;i++)if(!(done>>i&1)){const c=reach(g,i,skip);r.push(c);done|=c}return r};
const dists=(g,s)=>{const d=new Array(g.n+1).fill(Infinity);d[s]=0;let seen=bit(s),f=seen,k=0;while(f){let x=0;for(const i of bits(f))x|=g.a[i];f=x&~seen;seen|=f;k++;for(const i of bits(f))d[i]=k}return d};
const ecc=(g,v)=>Math.max(...dists(g,v).slice(1));
const diam=g=>{let r=0;for(let v=1;v<=g.n;v++){r=Math.max(r,ecc(g,v));if(r===Infinity)break}return r};
/* cammino semplice con esattamente k archi, oppure null */
const simple=(g,u,v,k,seen=bit(u))=>{if(k===0)return u===v?[u]:null;if(u===v)return null;for(const w of bits(g.a[u]&~seen)){if(w===v&&k>1)continue;const p=simple(g,w,v,k-1,seen|bit(w));if(p)return[u,...p]}return null};
const short=(g,u,v)=>{const d=dists(rev(g),v);if(d[u]===Infinity)return null;const p=[u];while(u!==v){u=bits(g.a[u]).find(w=>d[w]===d[u]-1);p.push(u)}return p};
const links=(g,v)=>{let s=0;for(const i of bits(g.a[v]))s+=pc(g.a[i]&g.a[v]);return s/2};
const tri=g=>{let s=0;for(let v=1;v<=g.n;v++)s+=links(g,v);return s/3};
const isBridge=(g,u,v)=>{if(!has(g,u,v))return false;flip(g,u,v);const r=!(reach(g,u)>>v&1);flip(g,u,v);return r};
const bridges=g=>edges(g).filter(([u,v])=>isBridge(g,u,v));
const cuts=g=>{const b=comps(g).length,r=[];for(let v=1;v<=g.n;v++)if(g.a[v]&&comps(g,v).length>b)r.push(v);return r};

/* numero di cammini minimi e unione dei loro archi */
const nsp=(g,u,v)=>{const d=dists(g,u),s=new Array(g.n+1).fill(0);if(d[v]===Infinity)return 0;s[u]=1;for(let k=0;k<d[v];k++)for(let i=1;i<=g.n;i++)if(d[i]===k)for(const w of bits(g.a[i]))if(d[w]===k+1)s[w]+=s[i];return s[v]};
const spE=(g,u,v)=>{const a=dists(g,u),b=dists(g,v);return a[v]===Infinity?[]:edges(g).filter(([x,y])=>a[x]+1+b[y]===a[v]||a[y]+1+b[x]===a[v])};
/* centralità: sempre calcolate dentro la componente del nodo o dell'arco */
const cdegV=g=>{const o={};for(let i=1;i<=g.n;i++){const k=pc(reach(g,i));o[i]=k>1?deg(g,i)/(k-1):0}return o};
const cloV=g=>{const o={};for(let i=1;i<=g.n;i++){let s=0,k=0;for(const x of dists(g,i).slice(1))if(x<Infinity){s+=x;k++}o[i]=s?(k-1)/s:0}return o};
const brandes=g=>{const n=g.n,N=new Array(n+1).fill(0),A={};
 for(let s=1;s<=n;s++){const d=dists(g,s),o=[],sg=new Array(n+1).fill(0),de=new Array(n+1).fill(0);sg[s]=1;for(let k=0;k<n;k++)for(let i=1;i<=n;i++)if(d[i]===k)o.push(i);
  for(const u of o)for(const w of bits(g.a[u]))if(d[w]===d[u]+1)sg[w]+=sg[u];
  for(let i=o.length-1;i>=0;i--){const w=o[i];for(const u of bits(g.a[w]))if(d[u]===d[w]-1){const x=sg[u]/sg[w]*(1+de[w]);de[u]+=x;const K=u<w?u*16+w:w*16+u;A[K]=(A[K]||0)+x/2}if(w!==s)N[w]+=de[w]/2}}
 return{N,A}};
const betV=g=>{const{N}=brandes(g),o={};for(let i=1;i<=g.n;i++){const k=pc(reach(g,i));o[i]=k>2?N[i]/((k-1)*(k-2)/2):0}return o};
const ebetV=g=>{const{A}=brandes(g),o={};for(const[u,v]of edges(g)){const k=pc(reach(g,u));o[u+'-'+v]=A[u*16+v]/(k*(k-1)/2)}return o};
/* diretti */
const sccs=g=>{const R=rev(g),r=[];let done=0;for(let i=1;i<=g.n;i++)if(!(done>>i&1)){const c=reach(g,i)&reach(R,i);r.push(c);done|=c}return r};
const harV=g=>{const o={};for(let i=1;i<=g.n;i++){let s=0;dists(g,i).forEach((x,j)=>{if(j&&j!==i&&x<Infinity)s+=1/x});o[i]=s/(g.n-1)}return o};
/* PageRank con ripartenza 0,15: si risolve il sistema lineare, come nell'app */
const prV=g=>{const n=g.n,D=.85,A=[...Array(n)].map((_,i)=>[...Array(n)].map((_,j)=>i===j?1:0).concat((1-D)/n));for(let j=0;j<n;j++){const k=pc(g.a[j+1]);for(let i=0;i<n;i++)A[i][j]-=k?(g.a[j+1]>>(i+1)&1?D/k:0):D/n}for(let k=0;k<n;k++)for(let i=0;i<n;i++)if(i!==k){const f=A[i][k]/A[k][k];for(let j=k;j<=n;j++)A[i][j]-=f*A[k][j]}const o={};A.forEach((r,i)=>o[i+1]=r[n]/r[i]);return o};
/* massimo su tutta la rete, non sulla componente */
const top=(k,name,V)=>({k,txt:c=>`{${c.a}} ha ${name} più alto`,val:(g,c)=>Math.max(...Object.values(V(g)))-V(g)[c.a],ok:x=>x<1e-9,say:(x,c,g)=>{const o=V(g),d=v=>v.toFixed(2).replace('.',',');return x<1e-9?`${d(o[c.a])}, il più alto`:`${d(o[c.a])}, il massimo è ${d(Math.max(...Object.values(o)))}`},ev:(g,c)=>({n:[c.a],v:V(g)})});
const inV=g=>{const R=rev(g),U=und(g),o={};for(let i=1;i<=g.n;i++){const k=pc(reach(U,i));o[i]=k>1?pc(R.a[i])/(k-1):0}return o};
const recip=g=>edges(g).filter(([u,v])=>has(g,v,u));
/* bipartiti */
const twoCol=g=>{const c=new Array(g.n+1).fill(-1);for(let s=1;s<=g.n;s++)if(c[s]<0){const d=dists(g,s);for(let i=1;i<=g.n;i++)if(d[i]<Infinity)c[i]=d[i]%2}return edges(g).every(([u,v])=>c[u]!==c[v])?c:null};
const squares=g=>{let s=0;for(let u=1;u<=g.n;u++)for(let v=u+1;v<=g.n;v++){const k=pc(g.a[u]&g.a[v]);s+=k*(k-1)/2}return s/2};
const inSq=(g,u,v)=>bits(g.a[u]&~bit(v)).some(w=>pc(g.a[w]&g.a[v])>1);
const projN=(g,a)=>{let x=0;for(const b of bits(g.a[a]))x|=g.a[b];return x&~bit(a)};
const projM=g=>{let s=0;for(const a of bits(g.side))s+=pc(projN(g,a));return s/2};

const gcd=(a,b)=>b?gcd(b,a%b):a;
const frac=(p,q)=>{if(!q||!p)return'0';const d=gcd(p,q);return q/d===1?String(p/d):p/d+'/'+q/d};
const inf=(x,s)=>x===Infinity?s:String(x);
const pathE=p=>p?p.slice(1).map((v,i)=>[p[i],v]):[];
/* archi di un cammino e ordine di attraversamento */
const walk=(g,p)=>{const e=pathE(p),s={};e.forEach(([u,v],i)=>s[g.dir||u<v?u+'-'+v:v+'-'+u]=i+1);return{e,s}};
const pairs=x=>{const b=bits(x),r=[];b.forEach((u,i)=>b.slice(i+1).forEach(v=>r.push([u,v])));return r};
const eq=(x,v)=>Math.abs(x-v)<1e-9;

const dec=x=>x.toFixed(3).replace('.',',').replace(/,?0+$/,'')||'0';
/* confronto max/min dentro la componente. Servono almeno 3 nodi: in una coppia o in un nodo isolato non c'è nulla da confrontare */
const N3='componente con meno di 3 nodi';
const rank=(k,name,V,max,W=g=>g)=>{
 const cmp=(g,c)=>{const C=reach(W(g),c.a);if(pc(C)<3)return null;const o=V(g),v=bits(C).map(i=>o[i]);return{x:o[c.a],b:max?Math.max(...v):Math.min(...v),o}};
 return{k,txt:c=>`{${c.a}} ha la ${name} ${max?'massima':'minima'}`,want:()=>0,val:(g,c)=>{const r=cmp(g,c);return r?Math.abs(r.b-r.x):1},ok:x=>x<1e-9,
  say:(x,c,g)=>{const r=cmp(g,c);return r?(x<1e-9?dec(r.x):`${dec(r.x)}, ${max?'massima':'minima'} ${dec(r.b)}`):N3},
  ev:(g,c)=>{const o=V(g),l={};for(const i of bits(reach(W(g),c.a)))l[i]=dec(o[i]);return{n:[c.a],l}}}};
const rankE=max=>{const cmp=(g,c)=>{if(!has(g,c.a,c.b)||pc(reach(g,c.a))<3)return null;const o=ebetV(g),C=reach(g,c.a),v=Object.keys(o).filter(k=>C>>parseInt(k)&1).map(k=>o[k]);return{x:o[c.a+'-'+c.b],b:max?Math.max(...v):Math.min(...v)}};
 return{k:'ebet',txt:c=>`L'arco {${c.a}}–{${c.b}} ha la betweenness ${max?'massima':'minima'}`,want:()=>0,val:(g,c)=>{const r=cmp(g,c);return r?Math.abs(r.b-r.x):has(g,c.a,c.b)?1:2},ok:x=>x<1e-9,
  say:(x,c,g)=>{const r=cmp(g,c);return r?(x<1e-9?dec(r.x):`${dec(r.x)}, ${max?'massima':'minima'} ${dec(r.b)}`):has(g,c.a,c.b)?N3:'arco assente'},
  ev:(g,c)=>{const o=ebetV(g),le={},C=reach(g,c.a);for(const k in o)if(C>>parseInt(k)&1)le[k]=dec(o[k]);return{n:[c.a,c.b],e:has(g,c.a,c.b)?[[c.a,c.b]]:[],le}}}};

/* Ogni tipo: k = scheda tutorial, txt = testo ({n} = nodo), val = valore, ok, say = valore leggibile, ev = evidenza */
const T={
 edges:{k:'edges',txt:c=>`Archi totali: ${c.v}`,val:m,say:x=>`${x}`,ev:g=>({e:edges(g)})},
 deg:{k:'deg',txt:c=>`Grado di {${c.a}} = ${c.v}`,val:(g,c)=>deg(g,c.a),say:x=>`${x}`,ev:(g,c)=>({n:[c.a],e:bits(g.a[c.a]).map(v=>[c.a,v])})},
 kavg:{k:'kavg',txt:c=>`Grado medio = ${c.q===1?c.p:c.p+'/'+c.q}`,val:g=>2*m(g)/g.n,want:c=>c.p/c.q,say:(x,c,g)=>frac(2*m(g),g.n),ev:g=>({e:edges(g)})},
 harmax:top('har','l’indice armonico',harV),prmax:top('pr','il PageRank',prV),
 dens:{k:'dens',txt:c=>`Densità = ${c.p}/${c.q}`,val:g=>m(g)/tot(g),want:c=>c.p/c.q,say:(x,c,g)=>frac(m(g),tot(g)),ev:g=>({e:edges(g)})},
 comps:{k:'comps',txt:c=>c.v===1?'Il grafo è connesso':`Componenti: ${c.v}`,val:g=>comps(g).length,say:x=>`${x} component${x===1?'e':'i'}`,ev:g=>({g:comps(g).map(bits)})},
 sep:{k:'comps',txt:c=>`{${c.a}} e {${c.b}} in componenti diverse`,val:(g,c)=>reach(g,c.a)>>c.b&1,ok:x=>!x,say:x=>x?'stessa componente':'separati',ev:(g,c)=>({g:comps(g).map(bits)})},
 dist:{k:'dist',txt:c=>`Cammino minimo tra {${c.a}} e {${c.b}}: ${c.v} arc${c.v===1?'o':'hi'}`,val:(g,c)=>dists(g,c.a)[c.b],say:x=>x===Infinity?'non collegati':`${x}`,ev:(g,c)=>({n:[c.a,c.b],...walk(g,short(g,c.a,c.b))})},
 path:{k:'path',txt:c=>`Esiste un cammino tra {${c.a}} e {${c.b}} di ${c.v} archi`,val:(g,c)=>simple(g,c.a,c.b,c.v)?1:0,ok:x=>!!x,say:x=>x?'esiste':'non esiste',ev:(g,c)=>({n:[c.a,c.b],...walk(g,simple(g,c.a,c.b,c.v))})},
 ecc:{k:'ecc',txt:c=>`Eccentricità di {${c.a}} = ${c.v}`,val:(g,c)=>ecc(g,c.a),say:x=>inf(x,'infinita: non connesso'),ev:(g,c)=>{const d=dists(g,c.a),x=ecc(g,c.a),b=d.indexOf(x,1);return x===Infinity?{n:[c.a]}:{n:[c.a,b],...walk(g,short(g,c.a,b))}}},
 diam:{k:'diam',txt:c=>`Diametro = ${c.v}`,val:diam,say:x=>inf(x,'infinito: non connesso'),ev:g=>{const x=diam(g);if(x===Infinity)return{};for(let a=1;a<=g.n;a++){const b=dists(g,a).indexOf(x,1);if(b>0)return{n:[a,b],...walk(g,short(g,a,b))}}return{}}},
 tri:{k:'tri',txt:c=>`Triangoli: ${c.v}`,val:tri,say:x=>`${x}`,ev:g=>({e:edges(g).filter(([u,v])=>g.a[u]&g.a[v])})},
 cc:{k:'cc',txt:c=>`Clustering di {${c.a}} = ${c.q===1?c.p:c.p+'/'+c.q}`,val:(g,c)=>{const d=deg(g,c.a);return d<2?0:links(g,c.a)/(d*(d-1)/2)},want:c=>c.p/c.q,say:(x,c,g)=>{const d=deg(g,c.a);return d<2?'0 (meno di 2 vicini)':frac(links(g,c.a),d*(d-1)/2)},ev:(g,c)=>({n:[c.a],e:pairs(g.a[c.a]).filter(([u,v])=>has(g,u,v))})},
 bridge:{k:'bridge',txt:c=>`L'arco {${c.a}}–{${c.b}} è un ponte`,val:(g,c)=>isBridge(g,c.a,c.b)?1:0,ok:x=>!!x,say:(x,c,g)=>x?'è un ponte':has(g,c.a,c.b)?'non è un ponte':'arco assente',ev:(g,c)=>({n:[c.a,c.b],e:has(g,c.a,c.b)?[[c.a,c.b]]:[]})},
 bridges:{k:'bridge',txt:c=>c.v?`Ponti: ${c.v}`:'Nessun ponte',val:g=>bridges(g).length,say:x=>`${x}`,ev:g=>({e:bridges(g)})},
 cut:{k:'cut',txt:c=>`{${c.a}} è un punto di articolazione`,val:(g,c)=>cuts(g).includes(c.a)?1:0,ok:x=>!!x,say:x=>x?'lo è':'non lo è',ev:(g,c)=>({n:[c.a]})},
 cuts:{k:'cut',txt:c=>`Punti di articolazione: ${c.v}`,val:g=>cuts(g).length,say:x=>`${x}`,ev:g=>({n:cuts(g)})},
 nsp:{k:'nsp',txt:c=>`Cammini minimi diversi tra {${c.a}} e {${c.b}}: ${c.v}`,val:(g,c)=>nsp(g,c.a,c.b),say:x=>`${x}`,ev:(g,c)=>{const e=spE(g,c.a,c.b),d=dists(g,c.a);return{n:[c.a,c.b],e,s:Object.fromEntries(e.map(([u,v])=>[u+'-'+v,Math.min(d[u],d[v])+1]))}}},
 cdegmax:rank('cdeg','centralità di grado',cdegV,true),cdegmin:rank('cdeg','centralità di grado',cdegV,false),
 clomax:rank('clo','closeness',cloV,true),clomin:rank('clo','closeness',cloV,false),
 clo1:{...rank('clo','closeness',cloV,true),txt:c=>`Closeness di {${c.a}} = 1`,want:()=>1,val:(g,c)=>pc(reach(g,c.a))<3?0:cloV(g)[c.a],ok:null,say:(x,c,g)=>pc(reach(g,c.a))<3?N3:dec(x)},
 betmax:rank('bet','betweenness',betV,true),
 bet0:{...rank('bet','betweenness',betV,false),txt:c=>`Betweenness di {${c.a}} = 0`,val:(g,c)=>pc(reach(g,c.a))<3?1:betV(g)[c.a],say:(x,c,g)=>pc(reach(g,c.a))<3?N3:dec(x)},
 ebetmax:rankE(true),ebetmin:rankE(false),
 dout:{k:'dir',txt:c=>`Grado uscente di {${c.a}} = ${c.v}`,val:(g,c)=>deg(g,c.a),say:x=>`${x}`,ev:(g,c)=>({n:[c.a],e:bits(g.a[c.a]).map(v=>[c.a,v])})},
 din:{k:'dir',txt:c=>`Grado entrante di {${c.a}} = ${c.v}`,val:(g,c)=>pc(rev(g).a[c.a]),say:x=>`${x}`,ev:(g,c)=>({n:[c.a],e:edges(g).filter(e=>e[1]===c.a)})},
 dinmax:rank('dir','centralità di grado entrante',inV,true,und),
 ddist:{k:'dpath',txt:c=>`Cammino minimo da {${c.a}} a {${c.b}}: ${c.v} arc${c.v===1?'o':'hi'}`,val:(g,c)=>dists(g,c.a)[c.b],say:x=>x===Infinity?'non raggiungibile':`${x}`,ev:(g,c)=>({n:[c.a,c.b],...walk(g,short(g,c.a,c.b))})},
 dpath:{k:'dpath',txt:c=>`Esiste un cammino da {${c.a}} a {${c.b}} di ${c.v} archi`,val:(g,c)=>simple(g,c.a,c.b,c.v)?1:0,ok:x=>!!x,say:x=>x?'esiste':'non esiste',ev:(g,c)=>({n:[c.a,c.b],...walk(g,simple(g,c.a,c.b,c.v))})},
 nor:{k:'dpath',txt:c=>`Da {${c.a}} non si raggiunge {${c.b}}`,val:(g,c)=>reach(g,c.a)>>c.b&1,ok:x=>!x,say:x=>x?'si raggiunge':'non si raggiunge',ev:(g,c)=>({n:[c.a,c.b],...walk(g,short(g,c.a,c.b))})},
 wcc:{k:'scc',txt:c=>`Componenti debolmente connesse: ${c.v}`,val:g=>comps(und(g)).length,say:x=>`${x}`,ev:g=>({g:comps(und(g)).map(bits)})},
 scc:{k:'scc',txt:c=>`Componenti fortemente connesse: ${c.v}`,val:g=>sccs(g).length,say:x=>`${x}`,ev:g=>({g:sccs(g).map(bits)})},
 same:{k:'scc',txt:c=>`{${c.a}} e {${c.b}} nella stessa componente forte`,val:(g,c)=>reach(g,c.a)>>c.b&reach(g,c.b)>>c.a&1,ok:x=>!!x,say:x=>x?'sì':'no',ev:g=>({g:sccs(g).map(bits)})},
 rec:{k:'rec',txt:c=>`Reciprocità = ${c.q===1?c.p:c.p+'/'+c.q}`,val:g=>m(g)?recip(g).length/m(g):0,want:c=>c.p/c.q,say:(x,c,g)=>frac(recip(g).length,m(g)),ev:g=>({e:recip(g)})},
 dag:{k:'dag',txt:()=>'Nessun ciclo diretto',val:g=>sccs(g).length===g.n?1:0,ok:x=>!!x,say:x=>x?'aciclico':'c’è un ciclo',ev:g=>{const S=sccs(g);return{e:edges(g).filter(([u,v])=>S.some(c=>c>>u&c>>v&1))}}},
 isbip:{k:'bip',txt:()=>'Il grafo è bipartito',val:g=>twoCol(g)?1:0,ok:x=>!!x,say:x=>x?'lo è':'c’è un ciclo dispari',ev:g=>{const c=twoCol(g);return c?{g:[0,1].map(k=>c.map((x,i)=>x===k&&i?i:0).filter(Boolean))}:{}}},
 sq:{k:'sq',txt:c=>`Cicli di 4 archi: ${c.v}`,val:squares,say:x=>`${x}`,ev:g=>({e:edges(g).filter(([u,v])=>inSq(g,u,v))})},
 proj:{k:'proj',txt:c=>`Archi nella proiezione sui tondi: ${c.v}`,val:projM,say:x=>`${x}`,ev:g=>{const p=[];for(const a of bits(g.side))for(const b of bits(projN(g,a)))if(a<b)p.push([a,b]);return{p}}},
 pdeg:{k:'proj',txt:c=>`Grado di {${c.a}} nella proiezione = ${c.v}`,val:(g,c)=>pc(projN(g,c.a)),say:x=>`${x}`,ev:(g,c)=>({n:[c.a],p:bits(projN(g,c.a)).map(b=>[c.a,b])})}
};
const want=c=>T[c.t].want?T[c.t].want(c):c.v;
const check=(g,c)=>{const t=T[c.t],x=t.val(g,c),ok=t.ok?t.ok(x):eq(x,want(c));return{ok,x,say:t.say(x,c,g)}};
const solved=(g,L)=>m(g)<=L.max&&L.c.every(c=>check(g,c).ok);
const text=c=>T[c.t].txt(c);
const refs=c=>[c.a,c.b].filter(Boolean);

/* Generatore pseudocasuale con seme: stesso seme, stesso livello */
const rng=s=>()=>{s|=0;s=s+0x6D2B79F5|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296};

/* Ricottura simulata. not = indice di un vincolo da violare (serve a scoprire i ridondanti) */
const solve=(L,R,iters=4000,not=-1)=>{
 const{n,c}=L,g=mk(L),P=allowed(g),q=1.3*n/2/P.length*(L.dir?1.4:1);
 for(const p of P)if(R()<q)flip(g,...p);
 const cost=()=>{let s=Math.max(0,m(g)-L.max);c.forEach((k,i)=>{const r=check(g,k);if(i===not)s+=r.ok?1:0;else if(!r.ok)s+=1+.3*Math.min(3,Math.abs(r.x-(want(k)??r.x)))});return s};
 let e=cost();
 for(let i=0;i<iters;i++){if(e===0)return{E:edges(g),i};
  const f=[];for(let j=1+(R()*3|0);j--;)f.push(P[R()*P.length|0]);
  f.forEach(p=>flip(g,...p));const w=cost();
  if(w<=e||R()<Math.exp((e-w)/.35))e=w;else f.forEach(p=>flip(g,...p))}
 return null};

/* Grafi "banali": se uno di questi risolve il livello, il livello si scarta */
const trivial=L=>{const N=[...Array(L.n)].map((_,i)=>i+1),g=mk(L),ok=new Set(allowed(g).map(String)),path=N.slice(1).map((v,i)=>[N[i],v]),fit=E=>E.map(([u,v])=>ok.has(u+','+v)?[u,v]:[v,u]).filter(e=>ok.has(String(e)));
 return[[],path,[...path,[L.n,1]],allowed(g),...N.map(h=>N.filter(v=>v!==h).map(v=>[h,v])),...(L.dir?N.map(h=>N.filter(v=>v!==h).map(v=>[v,h])):[])].some(E=>solved(mk(L,fit(E)),L))};

const cand=(t,g,R)=>{const n=g.n;let a=1+(R()*n|0),b=1+(R()*(n-1)|0);if(b>=a)b++;if(T[t].k==='ebet'||t==='bridge'){const E=edges(g);[a,b]=E[R()*E.length|0]}if(t==='pdeg'){const A=bits(g.side);a=A[R()*A.length|0]}
 const v=T[t].val(g,{a,b,v:2});
 switch(t){
  case'dens':{const q=tot(g),d=gcd(m(g),q);return{t,p:m(g)/d,q:q/d}}
  case'cc':{const d=deg(g,a),q=d*(d-1)/2,p=links(g,a);if(d<3)return null;const k=gcd(p,q)||1;return{t,a,p:p/k,q:p?q/k:1}}
  case'sep':return v?null:{t,a,b};
  case'dist':case'ddist':return v<2||v===Infinity?null:{t,a,b,v};
  case'path':case'dpath':{const o=[3,4,5].filter(k=>k<n&&simple(g,a,b,k));return o.length?{t,a,b,v:o[R()*o.length|0]}:null}
  case'bridge':return v?{t,a:Math.min(a,b),b:Math.max(a,b)}:null;
  case'cut':return v?{t,a}:null;
  case'deg':return v?{t,a,v}:null;
  case'ecc':return v===Infinity||v<2?null:{t,a,v};
  case'diam':return v===Infinity||v<2?null:{t,v};
  case'nsp':return v<2?null:{t,a,b,v};
  case'cdegmax':case'cdegmin':case'clomax':case'clomin':case'betmax':case'dinmax':{if(v>1e-9)return null;const o=(t==='dinmax'?inV:T[t].k==='cdeg'?cdegV:T[t].k==='clo'?cloV:betV)(g),z=bits(reach(und(g),a)).map(i=>o[i]);return z.filter(x=>eq(x,o[a])).length<=2?{t,a}:null}
  case'bet0':return v<1e-9&&deg(g,a)>1?{t,a}:null;
  case'clo1':return eq(v,1)?{t,a}:null;
  case'ebetmax':case'ebetmin':return v<1e-9?{t,a,b}:null;
  case'din':case'dout':return{t,a,v};
  case'nor':return v?null:{t,a,b};
  case'same':return v?{t,a:Math.min(a,b),b:Math.max(a,b)}:null;
  case'rec':{const p=recip(g).length,q=m(g);if(!p)return null;const d=gcd(p,q);return{t,p:p/d,q:q/d}}
  case'dag':case'isbip':return v?{t}:null;
  case'sq':case'proj':return v?{t,v}:null;
  case'pdeg':return v?{t,a,v}:null;
  default:return{t,v}}};
const MODE={
 und:['edges','deg','dens','comps','sep','dist','path','nsp','ecc','diam','tri','cc','bridge','bridges','cut','cuts','cdegmax','cdegmin','clomax','clomin','clo1','betmax','bet0','ebetmax','ebetmin'],
 dir:['din','dout','dinmax','dens','ddist','dpath','nor','wcc','scc','same','rec','dag'],
 bip:['deg','dens','comps','dist','path','nsp','diam','sq','proj','pdeg','cdegmax','betmax']};

/* Livello generato: grafo nascosto -> proprietà -> vincoli non ridondanti. kinds = schede ammesse, d = difficoltà da 0, mode = und | dir | bip */
const generate=(seed,d,kinds,mode='und')=>{
 const R=rng(seed),n=Math.min(9,5+(d+1>>1)),k=Math.min(6,3+(d>>1)),types=MODE[mode].filter(t=>kinds.includes(T[t].k)),ks=[...new Set(types.map(t=>T[t].k))];
 let best=null;
 for(let tr=0;tr<14;tr++){
  const lab=[...Array(n)].map((_,i)=>i+1),pm=[...lab];for(let i=n-1;i>0;i--){const j=R()*(i+1)|0;[pm[i],pm[j]]=[pm[j],pm[i]]}
  const base={n};if(mode==='dir')base.dir=true;if(mode==='bip')base.side=lab.slice(0,(n+(R()<.5?1:0))>>1);
  const g=mk(base),P=allowed(g),grp=new Array(n+1).fill(0),cut=mode!=='dir'&&R()<.3?2+(R()*(n-3)|0):0;pm.forEach((v,i)=>grp[v]=i<cut?1:0);
  /* albero casuale in ogni gruppo, poi archi extra */
  for(let i=1;i<n;i++){const v=pm[i],o=P.filter(([x,y])=>(x===v||y===v)&&grp[x]===grp[y]&&pm.indexOf(x===v?y:x)<i);if(o.length)flip(g,...o[R()*o.length|0])}
  const ex=1+(R()*n*(mode==='dir'?1:.7)|0);for(let i=0;i<ex;i++){const e=P[R()*P.length|0];if(!has(g,...e)&&grp[e[0]]===grp[e[1]])flip(g,...e)}
  const L={...base,max:Math.min(tot(g),m(g)+(R()*3|0)),c:[],sol:edges(g)},cnt={};
  for(let i=0;i<120&&L.c.length<k;i++){
   const kd=ks[R()*ks.length|0],tk=types.filter(t=>T[t].k===kd),t=tk[R()*tk.length|0];if((cnt[t]||0)>=(/^(deg|dist|din|dout)$/.test(t)?2:1)||(cnt['k'+kd]||0)>=2)continue;
   if((t==='edges'&&(cnt.dens||R()<.6))||(t==='dens'&&cnt.edges))continue;
   const c=cand(t,g,R);if(!c||L.c.some(x=>x.t===c.t&&x.a===c.a&&(x.b===c.b||t==='deg')))continue;
   L.c.push(c);cnt[t]=(cnt[t]||0)+1;cnt['k'+kd]=(cnt['k'+kd]||0)+1}
  for(let i=L.c.length-1;i>=0;i--)if(!solve(L,R,350,i))L.c.splice(i,1);
  const ok=!trivial(L);
  if(!best||(ok?100:0)+L.c.length>best.s)best={s:(ok?100:0)+L.c.length,L};
  if(ok&&L.c.length>=k-(tr>5?1:0))break}
 const ord=Object.keys(T);best.L.c.sort((x,y)=>ord.indexOf(x.t)-ord.indexOf(y.t));
 return best.L};

root.GS={mk,allowed,tot,MODE,flip,has,edges,m,T,check,solved,text,refs,rng,solve,trivial,generate,bits,comps};
if(typeof module!=='undefined')module.exports=root.GS;
})(globalThis);
