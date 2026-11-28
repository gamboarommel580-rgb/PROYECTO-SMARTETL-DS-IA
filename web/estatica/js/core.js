// Utilidades y estado global
const $=s=>document.querySelector(s),$$=s=>[...document.querySelectorAll(s)];
const f=n=>Math.round(n).toLocaleString('es-EC'),ms=n=>n.toLocaleString('es-EC',{maximumFractionDigits:1})+' ms';
const esc=s=>String(s).replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
const K=(l,v,s='')=>`<div class="k"><small>${l}</small><b>${v}</b><small>${s}</small></div>`;
let DS,DB,S={},G,HI={},VW=[],tg=0;
function descargar(n,t){const a=document.createElement('a');a.href=URL.createObjectURL(new Blob([t],{type:'text/plain;charset=utf-8'}));a.download=n;a.click()}
