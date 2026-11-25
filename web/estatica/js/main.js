// Arranque y eventos
function wire(nav){const c=$('#'+nav.dataset.c);nav.onclick=e=>{const b=e.target.closest('button');if(!b)return;[...nav.children].forEach(x=>x.classList.toggle('on',x===b));[...c.children].forEach(p=>p.classList.contains('pane')&&p.classList.toggle('on',p.id===b.dataset.t));if(b.dataset.t=='grafo')setTimeout(()=>draw(G,HI),0)};nav.firstElementChild.click()}
function aplicar(){etl();etlView();datosView();G=construir($('#cx').checked);gview();['#ok2','#oo','#qt','#bo','#trvo','#ro2','#rut_o','#tp_o','#cic_o','#io'].forEach(s=>$(s).innerHTML='');
const m=DB.est[DB.est.length>>1];$('#q').value=m?m.id:''}
function leer(fs){Promise.all([...fs].map(x=>x.text().then(t=>[x.name.toLowerCase(),parseCSV(t)]))).then(a=>{const g=k=>(a.find(x=>x[0].includes(k))||[0,[]])[1];DS={nombre:'CSV propio',est:g('estud'),asi:g('asign'),mat:g('matric'),pre:g('prerr')};aplicar()})}
$$('nav[data-c]').forEach(wire);
$('#th').onclick=()=>{const r=document.documentElement;r.dataset.theme=(r.dataset.theme||(matchMedia('(prefers-color-scheme:dark)').matches?'dark':'light'))=='dark'?'light':'dark';draw(G,HI)};
$('#dbase').onclick=()=>{cargarBase();aplicar()};$('#dmas').onclick=()=>{$('#st').textContent='Generando…';setTimeout(()=>{generar(+$('#dn').value);aplicar()},30)};$('#dfile').onchange=e=>leer(e.target.files);
$('#etlb').onclick=()=>{etl();etlView()};$('#df').oninput=datosView;
$('#d1').onclick=()=>descargar('estudiantes_limpios.csv',load().est);$('#d2').onclick=()=>descargar('errores_etl.txt',load().err);$('#d3').onclick=()=>descargar('reporte_etl.txt',load().rep);
$('#ob').onclick=()=>ord(0);$('#oc').onclick=()=>ord(1);$('#qb').onclick=buscar;$('#bb').onclick=bstView;$('#tb').onclick=trvView;
$('#cx').onchange=()=>{G=construir($('#cx').checked);gview()};$('#rb').onclick=()=>{recG();S[$('#alg').value=='d'?'dfs':'bfs']=$('#ro2').textContent.split('Orden: ')[1]?.split(' → ')};$('#rtb').onclick=ruta;$('#tpb').onclick=ordenView;$('#cb').onclick=ciclo;
$$('[data-i]').forEach(b=>b.onclick=()=>{const t=IA[b.dataset.i]();$('#io').textContent=t;if(b.dataset.i!='mer')$('#mm').innerHTML=''});
$('#rep').onclick=()=>{const T=trees();$('#rt').value=`# Reporte SmartETL-DS (${DS.nombre})\n\n- Registros: ${f(DB.tot)} · válidos ${f(DB.val)} · errores ${f(DB.er.n)}\n- ETL: ${ms(DB.ms)}\n- BST por ID: altura ${f(T.ha)} (ascendente) y ${f(T.hb)} (orden de llegada)\n- Grafo: ${G.n} vértices, ${G.e} aristas, ${hayCiclo(G)?'con ciclo':'sin ciclos'}\n\n## Errores\n${Object.entries(DB.mo).map(([k,v])=>'- '+k+': '+f(v)).join('\n')}\n\n## Flujograma\n\`\`\`mermaid\n${MM.etl()}\n\`\`\`\n`;$('#dlg').showModal()};
$('#rdl').onclick=()=>descargar('reporte_smartetl.md',$('#rt').value);
const cv=$('#cv'),tip=$('#tip'),near=e=>{const r=cv.getBoundingClientRect(),x=e.clientX-r.left,y=e.clientY-r.top;let b=null,d=500;for(const p of VW){const k=(p[1]-x)**2+(p[2]-y)**2;if(k<d){d=k;b=p[0]}}return b};
cv.onmousemove=e=>{const v=near(e);tip.style.display=v?'block':'none';if(v){tip.style.left=e.clientX+12+'px';tip.style.top=e.clientY+12+'px';tip.textContent=`${v.a.cod} · ${v.a.nom} · nivel ${v.a.nivel} · ${v.a.cred} créditos`}};cv.onmouseleave=()=>tip.style.display='none';
cv.onclick=e=>{const v=near(e);if(v){$(tg?'#rd':'#ro').value=v.a.cod;$('#bo2').value=v.a.cod;tg^=1}};addEventListener('resize',()=>draw(G,HI));
setTimeout(()=>{cargarBase();aplicar()},30);
