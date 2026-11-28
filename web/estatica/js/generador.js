// Carga del dataset base y generador de dataset masivo (equivale a herramientas.GeneradorDataset)
function parseCSV(t){const L=t.replace(/\r/g,'').split('\n').filter(x=>x.trim()!=='');L.shift();return L.map(l=>l.split(','))}
function cargarBase(){DS={nombre:'Base',est:parseCSV(BASE.est),asi:parseCSV(BASE.asi),mat:parseCSV(BASE.mat),pre:parseCSV(BASE.pre)}}
function generar(n){let z=20260;const r=m=>{z=(z*1664525+1013904223)>>>0;return (z>>>8)%m};
const NO=['Jose','Maria','Luis','Carlos','Ana','Juan','Karla','Diego','Sofia','Pedro','Lizbeth','Jhon','Daniela','Kevin','Paola','Mateo'],AP=['Guaman','Paucar','Viteri','Gomez','Mera','Cando','Naranjo','Lopez','Toapanta','Chiliquinga','Salazar','Tigse','Mayorga','Yanez'],CA=['Ingenieria de Software','Ingenieria de Software','Tecnologias de la Informacion','Telecomunicaciones'];
const ced=()=>{const d=[Math.floor((1+r(24))/10),(1+r(24))%10,r(6)];for(let i=0;i<6;i++)d.push(r(10));let s=0;d.forEach((x,i)=>{let v=x*(i%2?1:2);if(v>9)v-=9;s+=v});d.push((10-s%10)%10);return d.join('')};
const est=[],ids=[];
for(let i=0;i<n;i++){const id=ced(),nom=NO[r(16)]+' '+NO[r(16)],ape=AP[r(14)]+' '+AP[r(14)],ed=18+r(18),se=1+r(10),pr=(50+r(51))/10;
 if(r(100)<3){const k=r(5);if(k==0&&ids.length)est.push([ids[r(ids.length)],nom,ape,ed,CA[0],se,pr]);else if(k==1)est.push([id,nom,ape,r(2)?5:150,CA[0],se,pr]);else if(k==2)est.push([id,nom,ape,ed,CA[0],se,r(2)?11.5:-1]);else if(k==3)est.push(['ID'+id.slice(2),nom,ape,ed,CA[0],se,pr]);else est.push([id,'',ape,ed,CA[0],se,pr]);continue}
 ids.push(id);est.push([id,nom,ape,ed,CA[r(4)],se,pr])}
const cods=parseCSV(BASE.asi).map(a=>a[0]),per=['2025A','2025B','2026A','2026B'],mat=[];
for(let i=0;i<n*2;i++){const e=r(100)<1?(r(2)?'9999999999':ids[r(ids.length)]):ids[r(ids.length)];mat.push([e,r(200)<1?'ZZ999':cods[r(8)],per[r(4)],r(200)<1?'OTRO':r(5)?'ACTIVA':'RETIRADA'])}
DS={nombre:'Masivo ('+f(n)+' estudiantes)',est:est.map(x=>x.map(String)),asi:parseCSV(BASE.asi),mat,pre:parseCSV(BASE.pre)}}
