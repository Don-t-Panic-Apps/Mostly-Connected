/* Ed per il web: stesse pose e stessi movimenti dell'app (ui/Ed.kt). Unità = raggio del corpo.
   mascotte(svg) -> {mood(nome), look(x, y)}; x e y in coordinate dello schermo. */
(function(root){
const P={idle:[-1.5,.35,1.5,.35,0,0,0,.5,1],hello:[-1.5,.4,1.45,-1.15,0,.3,0,.9,1],happy:[-1.35,-1.3,1.35,-1.3,-.15,0,0,1,.15],think:[-1.35,.75,.45,.68,0,.5,-.9,.05,1],sad:[-1.15,1,1.15,1,.22,0,.7,-.6,.6],point:[-1.4,.6,1.75,-.25,0,.9,-.1,.6,1]};
const still=root.matchMedia&&matchMedia('(prefers-reduced-motion:reduce)').matches,all=new Set();
const oval=(x,y,a,b,f)=>`<ellipse cx="${x}" cy="${y}" rx="${a}" ry="${b}" fill="${f}"/>`;
const line=(d,c,w)=>`<path d="${d}" fill="none" stroke="${c}" stroke-width="${w}" stroke-linecap="round"/>`;
function draw(e,t){
 const[lx,ly,rx,ry,dr,gx0,gy0,sm,ld]=e.v,h=e.m==='happy',w=n=>Math.sin(2*Math.PI*n*t/12),jump=h&&!still?Math.abs(w(9))*.38:0,br=still?0:w(5)*.035,wv=e.m==='hello'&&!still?w(18)*.2:0;
 const gx=e.g?e.g[0]:gx0,gy=e.g?e.g[1]:gy0,u=t%12,lid=[2.1,6.7,9.4].some(b=>u>b&&u<b+.13)&&!still?.08:ld,by=dr+br-jump,G=1.62;let o=oval(0,G+.1,.95-jump*.4,.12,'rgb(0 0 0/.12)');
 const arm=(ax,ay,x,y,sag,r,bow=0)=>line(`M${ax} ${ay+by}Q${(ax+x)/2+bow} ${(ay+by+y)/2+sag} ${x} ${y}`,'var(--ink)',.15)+`<circle cx="${x}" cy="${y}" r="${r}" fill="var(--main)"/>`;
 o+=arm(-.45,.75,-.55,G-.12-jump*.7,0,.23)+arm(.45,.75,.55,G-.12-jump*.7,0,.23)+arm(-.85,.1,lx,ly+br-jump*.8,.28,.25);const front=rx<1;if(!front)o+=arm(.85,.1,rx+wv,ry-br-jump*.8,.28,.25);
 const st=1+jump*.12-Math.max(0,dr+br)*.25,W=1/st,F='#2e2825';o+=oval(0,by,W,st,'var(--sun)')+line(`M${-.75*W} ${by-.2}A.78 .78 0 0 1 ${-.2*W} ${by-.75*st}`,'rgb(255 255 255/.4)',.1);
 for(const s of[-1,1]){const x=s*.33+gx*.1,y=by-.14+gy*.1;o+=lid<.3?line(`M${x-.14} ${y+.06}q.14-.2.28 0`,F,.085):oval(x,y,.13,.2*lid,F)+`<circle cx="${x+.045+gx*.02}" cy="${y-.09*lid}" r=".045" fill="#fff"/>`}
 const mx=gx*.07,my=by+.3+gy*.04;o+=line(`M${mx-.2} ${my-sm*.05}Q${mx} ${my+sm*.3} ${mx+.2} ${my-sm*.05}`,F,.085);if(front)o+=arm(.97,.2,rx,ry-jump*.8,.5,.23,.75);e.s.innerHTML=o}
let last=0,run=false;
function tick(n){const dt=Math.min(.05,(n-last)/1000||.016);last=n;let live=false;for(const e of all)if(e.on){live=true;for(let i=0;i<9;i++){e.d[i]+=((P[e.m][i]-e.v[i])*260-e.d[i]*16)*dt;e.v[i]+=e.d[i]*dt}if(e.t)e.g=(e.g||[0,0]).map((x,i)=>x+(e.t[i]-x)*Math.min(1,dt*10));draw(e,n/1000)}run=live&&!document.hidden;if(run)requestAnimationFrame(tick)}
const wake=()=>{if(!run&&!still){run=true;last=performance.now();requestAnimationFrame(tick)}};
root.mascotte=(s,m='idle')=>{s.setAttribute('viewBox','-2.15 -2.25 4.3 4.3');s.setAttribute('aria-hidden','true');const e={s,m,v:[...P[m]],d:Array(9).fill(0),on:true};all.add(e);draw(e,.1);
 if(root.IntersectionObserver)new IntersectionObserver(x=>{e.on=x.at(-1).isIntersecting;if(e.on)wake()}).observe(s);wake();
 return{mood(k){if(e.m===k)return;e.m=k;if(still){e.v=[...P[k]];draw(e,.1)}else wake()},look(x,y){if(x==null){e.t=e.g=null;return}const r=s.getBoundingClientRect(),a=x-r.left-r.width/2,b=y-r.top-r.height/2,l=Math.hypot(a,b)||1,k=Math.min(1,l/160);e.t=[a/l*k,b/l*k];wake()}}};
document.addEventListener('visibilitychange',()=>{if(!document.hidden)wake()});
/* Il logo: sette nodi di una griglia 3x3 collegati a M, due rimasti fuori. Quasi tutto è connesso. */
root.logo=(s,anim)=>{const at=([x,y])=>[7+x*18,7+y*18],p=[[0,2],[0,1],[0,0],[1,1],[2,0],[2,1],[2,2]].map(at);s.setAttribute('viewBox','0 0 50 50');s.setAttribute('aria-hidden','true');s.innerHTML=`<path d="M${p.join('L')}" pathLength="1" class="${anim?'lp':''}" fill="none" stroke="var(--ink)" stroke-width="3.200" stroke-linecap="round" stroke-linejoin="round"/>`+p.map(([x,y],i)=>`<circle cx="${x}" cy="${y}" r="${i===3?7.2:4.8}" fill="var(--${i===3?'sun':'main'})" class="${anim?'ln':''}" style="animation-delay:${i*140}ms;transform-origin:${x}px ${y}px"/>`).join('')+[[1,0],[1,2]].map(at).map(([x,y])=>`<circle cx="${x}" cy="${y}" r="3.4" fill="var(--ink)" opacity=".3"/>`).join('')};
})(globalThis);
