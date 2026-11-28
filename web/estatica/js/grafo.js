// Grafo de prerrequisitos (malla curricular): dirigido, origen -> dependiente
function construir(extra){const t=performance.now(),V=Object.create(null);for(const a of DB.asi)V[a.cod]={a,adj:[],inn:[],m:0,mat:0};
const ed=DB.pre.map(p=>[p.o,p.d]);if(extra&&V.AL301&&V.IS102)ed.push(['AL301','IS102']);let e=0;
for(const[o,d]of ed){V[o].adj.push(V[d]);V[d].inn.push(V[o]);e++}
for(const m of DB.mat)if(m.estado=='ACTIVA'&&V[m.asi])V[m.asi].mat++;return{V,n:DB.asi.length,e,ms:performance.now()-t}}
function hayCiclo(g){for(const k in g.V)g.V[k].c=0;
for(const k in g.V){const s=g.V[k];if(s.c)continue;const st=new Pila;s.c=1;st.push({v:s,i:0});
while(st.n){const fr=st.t.d,v=fr.v;if(fr.i<v.adj.length){const w=v.adj[fr.i++];if(w.c===1){const cy=[];for(let p=st.t;p;p=p.s){cy.push(p.d.v);if(p.d.v===w)break}return cy.reverse()}if(!w.c){w.c=1;st.push({v:w,i:0})}}else{v.c=2;st.pop()}}}return null}
function topo(g){const ind={},q=new Cola,o=[];for(const k in g.V){ind[k]=g.V[k].inn.length;if(!ind[k])q.enq(g.V[k])}let u;while(u=q.deq()){o.push(u);for(const w of u.adj)if(--ind[w.a.cod]===0)q.enq(w)}return o.length==g.n?o:null}
function gview(){const g=G,cy=hayCiclo(g);$('#gk').innerHTML=K('Vértices',g.n,'asignaturas')+K('Aristas',g.e,'prerrequisitos')+K('Tiempo',ms(g.ms),'de construcción')+K('Ciclos',cy?'<span class="err">Sí</span>':'<span class="ok">No</span>',cy?cy.length+' vértices':'la malla es un DAG');
$('#ct').innerHTML='<tr><th>Código</th><th>Asignatura</th><th>Nivel</th><th>Créditos</th><th>Requiere</th><th>Desbloquea</th><th>Matrículas activas</th></tr>'+Object.values(g.V).sort((a,b)=>a.a.nivel-b.a.nivel).map(v=>`<tr><td><b>${v.a.cod}</b></td><td>${esc(v.a.nom)}</td><td>${v.a.nivel}</td><td>${v.a.cred}</td><td>${v.inn.map(x=>x.a.cod).join(', ')||'—'}</td><td>${v.adj.map(x=>x.a.cod).join(', ')||'—'}</td><td>${f(v.mat)}</td></tr>`).join('');HI={};draw(G,HI)}
function draw(g,hi={}){const cv=$('#cv');if(!g||!cv.clientWidth)return;const W=cv.clientWidth,H=cv.clientHeight,d=devicePixelRatio||1;cv.width=W*d;cv.height=H*d;const x=cv.getContext('2d');x.setTransform(d,0,0,d,0,0);
const cs=getComputedStyle(document.documentElement),col=n=>cs.getPropertyValue(n).trim(),vs=Object.values(g.V);if(!vs.length)return;
const lv={},ns=vs.map(v=>v.a.nivel),mn=Math.min(...ns),mx=Math.max(...ns),P=60;vs.forEach(v=>(lv[v.a.nivel]=lv[v.a.nivel]||[]).push(v));
for(const k in lv)lv[k].forEach((v,i)=>{v.x=P+(v.a.nivel-mn)/((mx-mn)||1)*(W-2*P);v.y=40+(H-60)*(i+1)/(lv[k].length+1)});
const R=19,arrow=(u,v,c,w)=>{const a=Math.atan2(v.y-u.y,v.x-u.x),x1=u.x+R*Math.cos(a),y1=u.y+R*Math.sin(a),x2=v.x-R*Math.cos(a),y2=v.y-R*Math.sin(a);x.strokeStyle=x.fillStyle=c;x.lineWidth=w;x.beginPath();x.moveTo(x1,y1);x.lineTo(x2,y2);x.stroke();x.beginPath();x.moveTo(x2,y2);x.lineTo(x2-9*Math.cos(a-.4),y2-9*Math.sin(a-.4));x.lineTo(x2-9*Math.cos(a+.4),y2-9*Math.sin(a+.4));x.fill()};
x.font='11px sans-serif';x.fillStyle=col('--m');for(const k in lv)x.fillText('Nivel '+k,lv[k][0].x-18,18);
for(const v of vs)for(const w of v.adj)arrow(v,w,col('--m'),1.2);
const pa=hi.path||[],cy=hi.cycle||[];for(let i=0;i+1<pa.length;i++)arrow(pa[i],pa[i+1],'#3b82f6',3);for(let i=0;i<cy.length;i++)arrow(cy[i],cy[(i+1)%cy.length],'#f59e0b',3);
VW=[];for(const v of vs){VW.push([v,v.x,v.y]);const vi=hi.vis&&hi.vis.has(v),on=pa.includes(v)||cy.includes(v);x.fillStyle=vi?'#16a34a':on?'#f59e0b':col('--s');x.strokeStyle=on?'#f59e0b':col('--p');x.lineWidth=2;x.beginPath();x.arc(v.x,v.y,R,0,7);x.fill();x.stroke();
x.fillStyle=vi?'#fff':col('--t');x.font='bold 10px sans-serif';x.textAlign='center';x.fillText(v.a.cod,v.x,v.y+3);x.font='9px sans-serif';x.fillStyle=col('--m');x.fillText(v.a.nom.slice(0,16),v.x,v.y+R+11);x.textAlign='left'}}
function recG(){const v=G.V[$('#bo2').value.trim().toUpperCase()],o=$('#ro2');if(!v){o.textContent='Esa asignatura no existe en el grafo.';return}
for(const k in G.V)G.V[k].m=0;const dfs=$('#alg').value=='d',ord=[];
if(dfs){const p=new Pila;p.push([v,0]);let e;while(e=p.pop()){const u=e[0];if(u.m)continue;u.m=1;u.l=e[1];ord.push(u);for(let i=u.adj.length-1;i>=0;i--)if(!u.adj[i].m)p.push([u.adj[i],e[1]+1])}}
else{const q=new Cola;v.m=1;v.l=0;q.enq(v);let u;while(u=q.deq()){ord.push(u);for(const w of u.adj)if(!w.m){w.m=1;w.l=u.l+1;q.enq(w)}}}
o.innerHTML=`<b>${dfs?'DFS (Pila)':'BFS (Cola)'}</b> desde ${v.a.cod}: ${ord.length} asignaturas alcanzables (lo que desbloquea).<br>Orden: ${ord.map(u=>u.a.cod).join(' → ')}`;
let i=0;const vis=new Set;clearInterval(S.tm);S.tm=setInterval(()=>{if(i<ord.length)vis.add(ord[i++]);HI={vis};draw(G,HI);if(i>=ord.length)clearInterval(S.tm)},450)}
function ruta(){const a=G.V[$('#ro').value.trim().toUpperCase()],b=G.V[$('#rd').value.trim().toUpperCase()],o=$('#rut_o');if(!a||!b){o.innerHTML='<span class="err">Código de asignatura no encontrado.</span>';return}
for(const k in G.V){G.V[k].m=0;G.V[k].p=null}a.m=1;const q=new Cola;q.enq(a);let u;while((u=q.deq())&&u!==b)for(const w of u.adj)if(!w.m){w.m=1;w.p=u;q.enq(w)}
if(!b.m){o.textContent='No hay cadena de prerrequisitos entre esas asignaturas.';HI={};draw(G,HI);return}
const P=[];for(let v=b;v;v=v.p)P.unshift(v);HI={path:P};o.innerHTML=P.map(v=>`<span class="pill" title="${esc(v.a.nom)}">${v.a.cod}</span>`).join('→')+` <b>${P.length-1} dependencia(s)</b>`;draw(G,HI)}
function ordenView(){const t=topo(G),o=$('#tp_o');o.innerHTML=t?'Orden válido de cursado (Kahn con Cola):<br>'+t.map(v=>`<span class="pill" title="${esc(v.a.nom)}">${v.a.cod}</span>`).join('→'):'<span class="err">No existe orden: hay un ciclo de prerrequisitos.</span>'}
function ciclo(){const cy=hayCiclo(G),o=$('#cic_o');if(!cy){o.innerHTML='<span class="ok">Sin ciclos: la malla es un grafo acíclico.</span>';HI={};draw(G,HI);return}
HI={cycle:cy};o.innerHTML=cy.map(v=>`<span class="pill">${v.a.cod}</span>`).join('→')+`→<span class="pill">${cy[0].a.cod}</span> <b>dependencia circular de ${cy.length} asignaturas</b>`;draw(G,HI)}
