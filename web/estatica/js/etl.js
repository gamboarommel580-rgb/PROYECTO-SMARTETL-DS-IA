// ETL: Extract (Cola) -> Transform (Lista valida + Pila de errores, indices BST) -> Load
const EXP={DUPLICADO:'el identificador ya estaba aceptado; el índice BST lo detecta en O(log n)',IDENTIFICADOR_INCORRECTO:'el ID no tiene 10 dígitos',CAMPO_OBLIGATORIO:'llegó un campo obligatorio vacío',RANGO_EDAD:'la edad está fuera de 16 a 80',RANGO_PROMEDIO:'el promedio está fuera de 0 a 10',RANGO_SEMESTRE:'el semestre está fuera de 1 a 12',REFERENCIA_INCONSISTENTE:'apunta a un estudiante o una asignatura que no existe',ESTADO_INVALIDO:'solo se aceptan ACTIVA o RETIRADA',PERIODO_INVALIDO:'el formato esperado es 2026A',FORMATO_NUMERICO:'un dato numérico no se pudo leer',DATOS_INCOMPLETOS:'faltan columnas en la fila',AUTORREFERENCIA:'una asignatura no puede ser prerrequisito de sí misma',RANGO_INVALIDO:'el nivel debe ir de 1 a 10 y los créditos ser mayores que 0'};
function etl(){const t=performance.now(),ix=new BST,cx=new BST,mk=new BST,rk=new BST,er=new Pila,mo={},o={est:new Lista,asi:new Lista,mat:new Lista,pre:new Lista};let tot=0;
const bad=(a,id,m,d)=>{er.push({a,id,m,d});mo[m]=(mo[m]||0)+1};
const nm=s=>(s==null?'':String(s).trim().replace(/\s+/g,' ')),nn=s=>nm(s).toLowerCase().replace(/(^|\s)\S/g,c=>c.toUpperCase());
const I=s=>/^-?\d+$/.test(String(s).trim()),D=s=>/^-?\d+(\.\d+)?$/.test(String(s).trim());
const run=(rows,fn)=>{const q=new Cola;rows.forEach(r=>q.enq(r));let r;while(r=q.deq()){tot++;fn(r)}};
run(DS.est,c=>{const A='estudiantes.csv';if(c.length<7)return bad(A,'?','DATOS_INCOMPLETOS','Se requieren 7 campos');const id=nm(c[0]);
if(!/^\d{10}$/.test(id))return bad(A,id,'IDENTIFICADOR_INCORRECTO','Se requieren 10 dígitos');
const no=nn(c[1]),ap=nn(c[2]),ca=nm(c[4]);if(!no||!ap||!ca)return bad(A,id,'CAMPO_OBLIGATORIO','Campo vacío');
if(!I(c[3])||!I(c[5])||!D(c[6]))return bad(A,id,'FORMATO_NUMERICO','Dato numérico inválido');const ed=+c[3],se=+c[5],pr=+c[6];
if(ed<16||ed>80)return bad(A,id,'RANGO_EDAD','Edad permitida: 16..80');if(se<1||se>12)return bad(A,id,'RANGO_SEMESTRE','Semestre permitido: 1..12');
if(!(pr>=0&&pr<=10))return bad(A,id,'RANGO_PROMEDIO','Promedio permitido: 0..10');if(ix.find(id)[0])return bad(A,id,'DUPLICADO','ID repetido');
ix.ins(id,1);o.est.add({id,nom:no,ape:ap,edad:ed,car:ca,sem:se,prom:pr,ak:(ap+' '+no).toLowerCase()})});
run(DS.asi,c=>{const A='asignaturas.csv';if(c.length<4)return bad(A,'?','DATOS_INCOMPLETOS','Se requieren 4 campos');const cod=nm(c[0]),no=nm(c[1]);
if(!cod||!no)return bad(A,cod,'CAMPO_OBLIGATORIO','Campo vacío');if(!I(c[2])||!I(c[3]))return bad(A,cod,'FORMATO_NUMERICO','Dato numérico inválido');
const nv=+c[2],cr=+c[3];if(nv<1||nv>10||cr<1)return bad(A,cod,'RANGO_INVALIDO','Nivel 1..10 y créditos > 0');
if(cx.find(cod)[0])return bad(A,cod,'DUPLICADO','Código repetido');cx.ins(cod,1);o.asi.add({cod,nom:no,nivel:nv,cred:cr})});
run(DS.mat,c=>{const A='matriculas.csv';if(c.length<4)return bad(A,'?','DATOS_INCOMPLETOS','Se requieren 4 campos');const e=nm(c[0]),a=nm(c[1]),p=nm(c[2]),es=nm(c[3]).toUpperCase();
if(!ix.find(e)[0]||!cx.find(a)[0])return bad(A,e,'REFERENCIA_INCONSISTENTE','Estudiante o asignatura inexistente');
if(!/^\d{4}[AB]$/.test(p))return bad(A,e,'PERIODO_INVALIDO','Formato esperado: 2026A');if(es!=='ACTIVA'&&es!=='RETIRADA')return bad(A,e,'ESTADO_INVALIDO','Estado no reconocido');
const k=e+'|'+a+'|'+p;if(mk.find(k)[0])return bad(A,e,'DUPLICADO','Matrícula repetida');mk.ins(k,1);o.mat.add({est:e,asi:a,per:p,estado:es})});
run(DS.pre,c=>{const A='prerrequisitos.csv';if(c.length<2)return bad(A,'?','DATOS_INCOMPLETOS','Se requieren 2 campos');const a=nm(c[0]),b=nm(c[1]);
if(!cx.find(a)[0]||!cx.find(b)[0])return bad(A,a,'REFERENCIA_INCONSISTENTE','Asignatura inexistente');if(a===b)return bad(A,a,'AUTORREFERENCIA','Se apunta a sí misma');
const k=a+'|'+b;if(rk.find(k)[0])return bad(A,a,'DUPLICADO','Relación repetida');rk.ins(k,1);o.pre.add({o:a,d:b})});
DB={est:o.est.arr(),asi:o.asi.arr(),mat:o.mat.arr(),pre:o.pre.arr(),er,mo,tot,ms:performance.now()-t};DB.val=DB.est.length+DB.asi.length+DB.mat.length+DB.pre.length;S={}}
function etlView(){const d=DB;$('#ek').innerHTML=K('Registros procesados',f(d.tot),'4 archivos')+K('Válidos',f(d.val),f(d.est.length)+' est. · '+d.asi.length+' asig. · '+f(d.mat.length)+' mat. · '+d.pre.length+' prer.')+K('Errores en la pila',f(d.er.n),(d.tot?d.er.n/d.tot*100:0).toFixed(1)+' %')+K('Tiempo',ms(d.ms),'Extract + Transform');
const mx=Math.max(1,...Object.values(d.mo));$('#eb').innerHTML=Object.entries(d.mo).sort((a,b)=>b[1]-a[1]).map(([k,v])=>`<div>${k} <b>${f(v)}</b><div class="bar" style="width:${v/mx*100}%"></div></div>`).join('')||'<span class="ok">Sin errores</span>';
$('#et').innerHTML='<tr><th>#</th><th>Archivo</th><th>ID</th><th>Motivo</th><th>Detalle</th></tr>'+d.er.top(12).map((e,i)=>`<tr><td>${i+1}</td><td>${e.a}</td><td>${esc(e.id)}</td><td class="err">${e.m}</td><td>${esc(e.d)}</td></tr>`).join('');
$('#st').textContent=DS.nombre+' · validado'}
function load(){const d=DB,csv=(h,a)=>h+'\n'+a.join('\n');
return{est:csv('id,nombres,apellidos,edad,carrera,semestre,promedio',d.est.map(e=>[e.id,e.nom,e.ape,e.edad,e.car,e.sem,e.prom.toFixed(2)].join(','))),
err:d.er.top(1e9).map(e=>`[${e.a}] ${e.id} ${e.m}: ${e.d}`).join('\n'),
rep:`REPORTE ETL (${DS.nombre})\nRegistros procesados: ${d.tot}\nVálidos: ${d.val} (estudiantes ${d.est.length}, asignaturas ${d.asi.length}, matrículas ${d.mat.length}, prerrequisitos ${d.pre.length})\nErrores: ${d.er.n}\n`+Object.entries(d.mo).map(([k,v])=>`  ${k}: ${v}`).join('\n')}}
/* Datos crudos */
function datosView(){const q=$('#df').value.toLowerCase(),o=[];for(const r of DS.est){if(!q||r.join(' ').toLowerCase().includes(q)){o.push(r);if(o.length>=40)break}}
$('#dk').innerHTML=K('Dataset',DS.nombre)+K('Estudiantes crudos',f(DS.est.length))+K('Asignaturas',f(DS.asi.length))+K('Matrículas',f(DS.mat.length))+K('Prerrequisitos',f(DS.pre.length));
$('#dt').innerHTML='<tr><th>ID</th><th>Nombres</th><th>Apellidos</th><th>Edad</th><th>Carrera</th><th>Sem.</th><th>Prom.</th></tr>'+o.map(r=>'<tr>'+r.map((c,i)=>`<td${(i==0&&!/^\d{10}$/.test(c))||(i==1&&!c.trim())||(i==3&&(c<16||c>80))||(i==6&&(c<0||c>10))?' class="err"':''}>${esc(c)||'∅'}</td>`).join('')+'</tr>').join('')}
