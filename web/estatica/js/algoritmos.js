// Ordenamiento (burbuja, inserción, selección, mezcla), búsquedas, BST y recorridos
const CMP={id:(a,b)=>a.id<b.id?-1:a.id>b.id?1:0,ape:(a,b)=>a.ak<b.ak?-1:a.ak>b.ak?1:0,prom:(a,b)=>b.prom-a.prom};
const ALG={b:'Burbuja',i:'Inserción',s:'Selección',m:'Mezcla (Merge Sort)'};
function sortRun(al,cmp,src){const a=src.slice(),n=a.length,t=performance.now();let c=0,m=0;
if(al=='b'){for(let i=0;i<n-1;i++){let w=0;for(let j=0;j<n-1-i;j++){c++;if(cmp(a[j],a[j+1])>0){const x=a[j];a[j]=a[j+1];a[j+1]=x;m++;w=1}}if(!w)break}}
else if(al=='i'){for(let i=1;i<n;i++){const x=a[i];let j=i-1;while(j>=0){c++;if(cmp(a[j],x)>0){a[j+1]=a[j];m++;j--}else break}a[j+1]=x}}
else if(al=='s'){for(let i=0;i<n-1;i++){let k=i;for(let j=i+1;j<n;j++){c++;if(cmp(a[j],a[k])<0)k=j}if(k!=i){const x=a[i];a[i]=a[k];a[k]=x;m++}}}
else{const tmp=new Array(n),mg=(lo,hi)=>{if(hi-lo<2)return;const md=(lo+hi)>>1;mg(lo,md);mg(md,hi);let i=lo,j=md,k=lo;while(i<md&&j<hi){c++;tmp[k++]=cmp(a[i],a[j])<=0?a[i++]:a[j++];m++}while(i<md){tmp[k++]=a[i++];m++}while(j<hi){tmp[k++]=a[j++];m++}for(k=lo;k<hi;k++)a[k]=tmp[k]};mg(0,n)}
return{a,c,m,t:performance.now()-t}}
function ord(cmp){const n=Math.min(+$('#on').value||DB.est.length,DB.est.length),key=CMP[$('#ok').value],src=DB.est.slice(0,n),al=$('#oa').value,o=$('#oo');
if(!n){o.textContent='No hay estudiantes válidos.';return}
if(!cmp&&al!='m'&&n>20000){o.innerHTML='<span class="err">Con '+f(n)+' registros un algoritmo O(n²) tardaría demasiado. Usa Mezcla (O(n log n)) o reduce el tamaño.</span>';return}
o.textContent='Calculando…';
setTimeout(()=>{if(cmp){const ks=n>20000?['m']:['b','i','s','m'],R={};ks.forEach(k=>R[k]=sortRun(k,key,src));S.ord={n,R};const mx=x=>Math.max(1,...ks.map(k=>R[k][x]));
const bar=(l,x)=>`<h3>${l}</h3>`+ks.map(k=>`${ALG[k]} <b>${x=='t'?ms(R[k][x]):f(R[k][x])}</b><div class="bar${k=='m'?' o':''}" style="width:${Math.max(1,R[k][x]/mx(x)*100)}%"></div>`).join('');
$('#ok2').innerHTML=ks.map(k=>K(ALG[k],f(R[k].c),'comparaciones · '+ms(R[k].t))).join('');
o.innerHTML=bar('Comparaciones','c')+bar('Movimientos','m')+bar('Tiempo','t')+`<p>Con ${f(n)} estudiantes${n>20000?' solo se compara Mezcla (los O(n²) tardarían minutos)':': Mezcla hace '+(R.b.c/R.m.c).toFixed(0)+'× menos comparaciones que Burbuja'}.</p>`}
else{const r=sortRun(al,key,src);S.ord={n,R:{[al]:r}};$('#ok2').innerHTML=K('Comparaciones',f(r.c),ALG[al])+K('Movimientos',f(r.m),'intercambios / copias')+K('Tiempo',ms(r.t),f(n)+' estudiantes');
o.innerHTML='<h3>Primeros 15 después de ordenar</h3><div class="tw"><table><tr><th>ID</th><th>Apellidos</th><th>Nombres</th><th>Sem.</th><th>Promedio</th></tr>'+r.a.slice(0,15).map(e=>`<tr><td>${e.id}</td><td>${esc(e.ape)}</td><td>${esc(e.nom)}</td><td>${e.sem}</td><td>${e.prom.toFixed(2)}</td></tr>`).join('')+'</table></div>'}},20)}
function trees(){if(S.t)return S.t;const E=DB.est,a=new BST,b=new BST;E.slice(0,1500).map(x=>x.id).sort().forEach(k=>a.ins(k,1));E.forEach(x=>b.ins(x.id,x));return S.t={a,b,ha:a.height(),hb:b.height()}}
function buscar(){if(!DB.est.length)return;const c=$('#q').value.trim(),T=trees(),arr=S.so||(S.so=DB.est.slice().sort(CMP.id));
const seq=()=>{let n=0;for(const e of DB.est){n++;if(e.id===c)return[e,n]}return[null,n]};
const bin=()=>{let l=0,h=arr.length-1,n=0;while(l<=h){n++;const m=(l+h)>>1;if(arr[m].id===c)return[arr[m],n];arr[m].id<c?l=m+1:h=m-1}return[null,n]};
const bs=()=>{const[p,n]=T.b.find(c);return[p&&p.d,n]};
$('#qt').innerHTML='<tr><th>Método</th><th>Resultado</th><th>Comparaciones</th><th>Tiempo/op</th></tr>'+[['Secuencial O(n)',seq],['Binaria O(log n)',bin],['BST por ID',bs]].map(([n,fn])=>{const t=performance.now();let r;for(let i=0;i<200;i++)r=fn();return`<tr><td>${n}</td><td>${r[0]?esc(r[0].nom+' '+r[0].ape):'No encontrado'}</td><td>${f(r[1])}</td><td>${((performance.now()-t)/200*1000).toFixed(2)} µs</td></tr>`}).join('')}
function tree(r,D){const ns=[];(function w(x,d){if(!x||d>D)return;w(x.l,d+1);x.o={d,i:ns.length};ns.push(x);w(x.r,d+1)})(r,0);
const W=420,H=34+D*46,X=o=>(o.i+.5)/ns.length*W,Y=o=>20+o.d*46;let s=`<svg viewBox="0 0 ${W} ${H}" width="100%">`;
for(const x of ns)for(const c of[x.l,x.r])if(c&&c.o&&ns.includes(c))s+=`<line x1="${X(x.o)}" y1="${Y(x.o)}" x2="${X(c.o)}" y2="${Y(c.o)}" stroke="var(--m)"/>`;
for(const x of ns)s+=`<circle cx="${X(x.o)}" cy="${Y(x.o)}" r="13" fill="var(--s)" stroke="var(--p)"/><text x="${X(x.o)}" y="${Y(x.o)+3}" font-size="8" text-anchor="middle" fill="var(--t)">${String(x.k).slice(-4)}</text>`;return s+'</svg>'}
function bstView(){if(!DB.est.length)return;const T=trees(),L=n=>Math.ceil(Math.log2(n+1)),dg=T.hb>2*L(T.b.n);
$('#bo').innerHTML=`<div class="card"><h3>BST por ID ascendente (${f(T.a.n)} estudiantes)</h3>${tree(T.a.r,5)}<p>Altura <b>${f(T.ha)}</b>: al llegar ordenados, cada ID cuelga a la derecha del anterior y el árbol degenera en una lista. Se muestran los primeros niveles.</p></div><div class="card"><h3>BST por ID en orden de llegada (${f(T.b.n)} estudiantes)</h3>${tree(T.b.r,3)}<p>Altura <b>${f(T.hb)}</b> (ideal ${L(T.b.n)}). ${dg?'Estos IDs llegan casi ordenados y el árbol se degenera.':'Los IDs llegan mezclados, así que el árbol queda equilibrado: ~'+Math.round(Math.log2(T.b.n)*1.39)+' comparaciones por búsqueda.'}</p></div>`}
function trvView(){if(!DB.est.length)return;const T=trees().b,N={in:'Inorden (izq, raíz, der)',pre:'Preorden (raíz, izq, der)',post:'Postorden (izq, der, raíz)',niv:'Por niveles (Cola)'};let h='';
for(const k in N){const a=T.rec(k);h+=`<div class="card"><h3>${N[k]}</h3><div class="out">${a.slice(0,10).join(' · ')}${a.length>10?' …':''}</div><small class="m">${f(a.length)} nodos${k=='in'?(a.every((x,i)=>!i||a[i-1]<x)?' · <span class="ok">salen ordenados ✓</span>':' · NO ordenados'):''}</small></div>`}
$('#trvo').innerHTML='<div class="two">'+h+'</div>'}
