// Utilidades de la interfaz: llamadas a la API, avisos, cargando, iconos y formato.
"use strict";

const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => Array.from(r.querySelectorAll(s));

// Escapa texto antes de ponerlo en innerHTML (los datos vienen de CSV, no son de confianza)
function esc(t) {
  return String(t ?? "").replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

const fmt = n => Number(n).toLocaleString("es-EC");
const fmtMs = ms => (ms < 1 ? "<1 ms" : ms < 1000 ? ms.toFixed(ms < 10 ? 1 : 0) + " ms" : (ms / 1000).toFixed(2) + " s");
const fmtBytes = b => (b < 1024 ? b + " B" : b < 1048576 ? (b / 1024).toFixed(1) + " KB" : (b / 1048576).toFixed(2) + " MB");

// ---- API ----
let ocupado = 0;
async function api(ruta, opciones = {}) {
  const { post = false, texto = null, params = {} } = opciones;
  const q = new URLSearchParams(params).toString();
  const url = "/api/" + ruta + (q ? "?" + q : "");
  if (texto) cargando(true, texto);
  try {
    const r = await fetch(url, post ? { method: "POST", headers: { "X-SmartETL": "1" } } : {});
    const tipo = r.headers.get("Content-Type") || "";
    if (!tipo.includes("json")) {
      throw new Error("Respuesta inesperada (" + r.status + ")");
    }
    return await r.json();
  } catch (e) {
    aviso("No se pudo hablar con el programa Java: " + e.message, "mal");
    return { ok: false, error: e.message };
  } finally {
    if (texto) cargando(false);
  }
}

function cargando(si, texto) {
  ocupado = Math.max(0, ocupado + (si ? 1 : -1));
  const caja = $("#cargando");
  if (texto) $("#cargandoTexto").textContent = texto;
  caja.classList.toggle("oculto", ocupado === 0);
}

function aviso(texto, tipo = "info", ms = 4200) {
  const d = document.createElement("div");
  d.className = "aviso " + tipo;
  d.textContent = texto;
  $("#avisos").appendChild(d);
  setTimeout(() => d.remove(), ms);
}

// ---- Iconos (trazos simples, heredan el color del texto) ----
const ICONOS = {
  casa: '<path d="M3 11l9-8 9 8M5 10v10h14V10"/>',
  flujo: '<rect x="3" y="4" width="6" height="5" rx="1"/><rect x="15" y="4" width="6" height="5" rx="1"/><rect x="9" y="15" width="6" height="5" rx="1"/><path d="M9 6.5h6M6 9v3h12V9M12 12v3"/>',
  lupa: '<circle cx="11" cy="11" r="6"/><path d="M20 20l-4.5-4.5"/>',
  arbol: '<circle cx="12" cy="5" r="2.2"/><circle cx="6" cy="19" r="2.2"/><circle cx="18" cy="19" r="2.2"/><circle cx="9" cy="12" r="2"/><path d="M11 6.8L9.8 10M10.5 13.6L7 17M13 6.8l4 10.4"/>',
  grafo: '<circle cx="5" cy="6" r="2.2"/><circle cx="19" cy="6" r="2.2"/><circle cx="12" cy="18" r="2.2"/><path d="M7 6h10M6.2 8l4.6 8M17.8 8l-4.6 8"/>',
  chispa: '<path d="M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9zM18 16l.8 2.2L21 19l-2.2.8L18 22l-.8-2.2L15 19l2.2-.8z"/>',
  pdf: '<path d="M6 2h8l5 5v15H6z"/><path d="M14 2v5h5M9 14h6M9 18h6"/>',
  menu: '<path d="M4 7h16M4 12h16M4 17h16"/>',
  tema: '<path d="M20 14.5A8 8 0 019.5 4 8 8 0 1020 14.5z"/>',
  play: '<path d="M7 4l13 8-13 8z" fill="currentColor"/>',
  pausa: '<path d="M7 4h4v16H7zM13 4h4v16h-4z" fill="currentColor"/>',
  atras: '<path d="M19 5v14L8 12zM5 5v14" />',
  adelante: '<path d="M5 5v14l11-7zM19 5v14" />',
  barras: '<path d="M5 20V10M12 20V4M19 20v-7"/>',
  carpeta: '<path d="M3 6h7l2 2h9v11H3z"/>',
  alerta: '<path d="M12 3l10 18H2zM12 10v5M12 18v.5"/>',
  cerrar: '<path d="M5 5l14 14M19 5L5 19"/>'
};

function pintarIconos(raiz = document) {
  $$("i[data-icono]", raiz).forEach(el => {
    const d = ICONOS[el.dataset.icono];
    if (!d) return;
    const s = document.createElementNS("http://www.w3.org/2000/svg", "svg");
    s.setAttribute("viewBox", "0 0 24 24");
    s.setAttribute("fill", "none");
    s.setAttribute("stroke", "currentColor");
    s.setAttribute("stroke-width", "1.8");
    s.setAttribute("stroke-linecap", "round");
    s.setAttribute("stroke-linejoin", "round");
    s.setAttribute("aria-hidden", "true");
    s.innerHTML = d;
    el.replaceWith(s);
  });
}

// Pone un icono nuevo dentro de un boton que ya tiene svg
function cambiarIcono(boton, nombre) {
  const vacio = document.createElement("i");
  vacio.dataset.icono = nombre;
  const viejo = boton.querySelector("svg");
  if (viejo) viejo.replaceWith(vacio); else boton.prepend(vacio);
  pintarIconos(boton);
}

// ---- Tema ----
function aplicarTema(t) {
  document.documentElement.dataset.tema = t;
  try { localStorage.setItem("smartetl-tema", t); } catch (e) { /* sin almacenamiento, no pasa nada */ }
}
function temaInicial() {
  let t = null;
  try { t = localStorage.getItem("smartetl-tema"); } catch (e) { /* ignorar */ }
  if (!t) t = matchMedia("(prefers-color-scheme: dark)").matches ? "oscuro" : "claro";
  aplicarTema(t);
}

// Revision de funciones auxiliares de interfaz web.
