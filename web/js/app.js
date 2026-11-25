// Logica de las vistas. Cada calculo lo hace el programa Java; aqui solo se pide y se dibuja.
"use strict";

const TITULOS = {
  inicio: "Inicio", etl: "Proceso ETL", busqueda: "Búsqueda y ordenamiento", arbol: "Árbol BST",
  grafo: "Grafo · BFS y DFS", ia: "IA y flujogramas", reporte: "Reporte PDF"
};
const estado = { etlListo: false, masivo: false, estudiantes: 0, limiteCuadratico: 20000, ultimoEtl: null, vista: "inicio" };
let grafoDibujo = null, grafoDatos = null, animacion = null;

// ---------------------------------------------------------------- navegacion
function irA(vista) {
  if (!TITULOS[vista]) vista = "inicio";
  estado.vista = vista;
  $$(".vista").forEach(v => v.classList.toggle("activa", v.id === "v-" + vista));
  $$("#menu a").forEach(a => a.classList.toggle("activo", a.dataset.vista === vista));
  $("#tituloVista").textContent = TITULOS[vista];
  document.body.classList.remove("menu-abierto");
  window.scrollTo(0, 0);
  if (vista === "arbol") cargarArbol();
  if (vista === "grafo") cargarGrafo();
  if (vista === "ia") cargarDiagramas();
  if (vista === "reporte") cargarSalida();
  if (vista === "etl") pintarEtl();
  if (vista === "inicio") pintarInicio();
}

// ---------------------------------------------------------------- estado general
async function refrescarEstado(mensaje) {
  const r = await api("estado");
  if (!r.ok) return;
  Object.assign(estado, { etlListo: r.etlListo, masivo: r.masivo, estudiantes: r.estudiantes, limiteCuadratico: r.limiteCuadratico });
  $$("#selDataset button").forEach(b => b.classList.toggle("activo", (b.dataset.modo === "masivo") === r.masivo));
  const chip = $("#chipEtl");
  chip.textContent = r.etlListo ? "ETL listo · " + fmt(r.estudiantes) + " estudiantes" : "ETL pendiente";
  chip.classList.toggle("ok", r.etlListo);
  $("#estadoIa").innerHTML = '<i class="' + (r.iaApi ? "api" : "") + '"></i>' + (r.iaApi ? "IA: " + esc(r.proveedor) + " · " + esc(r.modelo) : "IA: modo local");
  $("#estadoIa").title = r.iaDescripcion;
  const ci = $("#chipIa");
  ci.textContent = r.iaApi ? r.proveedor + " · " + r.modelo : "modo local";
  ci.title = r.iaDescripcion;
  ci.classList.toggle("api", r.iaApi);
  $("#carpetaDatos").textContent = r.carpeta + "/";
  if (mensaje && r.mensaje) aviso(r.mensaje);
  ajustarOrdenamiento();
}

function ajustarOrdenamiento() {
  const grande = estado.estudiantes > estado.limiteCuadratico;
  $$("#selAlg option").forEach(o => { o.disabled = grande && o.value !== "4"; });
  if (grande) $("#selAlg").value = "4";
}

async function cambiarDataset(modo) {
  const masivo = modo === "masivo";
  if (masivo === estado.masivo) return;
  const r = await api("dataset", { post: true, params: { modo }, texto: "Cambiando de datos…" });
  estado.ultimoEtl = null;
  grafoDatos = null;
  limpiarVistas();
  await refrescarEstado(true);
  if (!r.ok) return;
  aviso(masivo ? "Datos masivos activos (80 000). Ejecuta el ETL." : "Datos base activos. Ejecuta el ETL.", "ok");
  irA(estado.vista);
}

function limpiarVistas() {
  ["#etlResultado", "#resBuscar", "#resOrdenar", "#resArbol", "#resRecorrido", "#resRuta", "#resCiclo", "#resPdf"].forEach(s => ($(s).innerHTML = ""));
  $("#lienzoArbol").innerHTML = '<p class="vacio">Ejecuta el ETL para construir el árbol.</p>';
  $("#lienzoGrafo").innerHTML = '<p class="vacio">Ejecuta el ETL para construir el grafo.</p>';
  $("#galeria").innerHTML = '<p class="vacio">Ejecuta el ETL para generar los flujogramas.</p>';
  $("#pestanasDiagramas").innerHTML = "";
  $("#descDiagrama").textContent = "";
  $("#kpisArbol").innerHTML = "";
  $("#kpisGrafo").innerHTML = "";
  detenerAnimacion(true);
}

// ---------------------------------------------------------------- inicio y ETL
const kpi = (titulo, valor, nota = "", clase = "") =>
  `<div class="kpi ${clase}"><small>${esc(titulo)}</small><b>${esc(valor)}</b><span>${esc(nota)}</span></div>`;

function pintarInicio() {
  const e = estado.ultimoEtl;
  $("#kpisInicio").innerHTML = e
    ? kpi("Procesados", fmt(e.procesados), "registros leídos") + kpi("Válidos", fmt(e.validos), "van a la lista", "bueno")
      + kpi("Errores", fmt(e.errores), "van a la pila", e.errores ? "malo" : "") + kpi("Estudiantes", fmt(e.estudiantes), "en el BST")
      + kpi("Asignaturas", fmt(e.asignaturas), fmt(e.prerrequisitos) + " prerrequisitos") + kpi("Tiempo ETL", fmtMs(e.ms), "extract + transform + load")
    : kpi("Datos", estado.masivo ? "80 000" : "17", estado.masivo ? "modo masivo" : "modo base") + kpi("ETL", "pendiente", "pulsa Ejecutar ETL");
  $("#pipelineInicio").innerHTML = pipelineHtml(e);
}

function pipelineHtml(e) {
  const hecho = e ? "hecho" : "";
  return `<div class="paso ${hecho}"><small>1 · Extract</small><b>Cola</b><span>${e ? fmt(e.procesados) + " filas encoladas" : "lee los 4 CSV"}</span></div>
    <div class="paso ${hecho}"><small>2 · Transform</small><b>Lista + Pila</b><span>${e ? fmt(e.validos) + " válidos · " + fmt(e.errores) + " errores" : "valida cada registro"}</span></div>
    <div class="paso ${hecho}"><small>3 · Load</small><b>BST + Grafo</b><span>${e ? "índices y prerrequisitos" : "construye las estructuras"}</span></div>
    <div class="paso ${hecho}"><small>4 · IA</small><b>Explica y dibuja</b><span>flujogramas y texto</span></div>
    <div class="paso ${hecho}"><small>5 · Salida</small><b>CSV + PDF</b><span>carpeta output/</span></div>`;
}

async function ejecutarEtl() {
  const r = await api("etl", { post: true, texto: estado.masivo ? "Ejecutando ETL con 80 000 registros…" : "Ejecutando ETL…" });
  if (!r.ok) { aviso(r.error || "El ETL falló", "mal"); return; }
  estado.ultimoEtl = r;
  grafoDatos = null;
  await refrescarEstado();
  aviso("ETL terminado en " + fmtMs(r.ms), "ok");
  if (estado.vista === "inicio") irA("etl"); else irA(estado.vista);
}

function pintarEtl() {
  const e = estado.ultimoEtl;
  $("#pipelineEtl").innerHTML = pipelineHtml(e);
  const caja = $("#etlResultado");
  if (!e) { caja.innerHTML = '<div class="tarjeta"><p class="vacio">Todavía no se ejecutó el ETL con estos datos.</p></div>'; return; }
  const max = Math.max(1, ...e.motivos.map(m => m.cantidad));
  const barras = e.motivos.length
    ? e.motivos.map(m => `<div class="barra-fila"><span>${esc(m.motivo)}</span><span class="pista"><span class="relleno" style="width:${Math.max(3, m.cantidad / max * 100)}%"></span></span><b>${fmt(m.cantidad)}</b></div>`).join("")
    : '<p class="suave">No hubo errores.</p>';
  const filas = e.pila.map(p => `<tr><td>${esc(p.fuente)}</td><td>${esc(p.id)}</td><td>${esc(p.motivo)}</td><td>${esc(p.detalle)}</td></tr>`).join("");
  caja.innerHTML = `
    <div class="rejilla kpis">${kpi("Procesados", fmt(e.procesados)) + kpi("Válidos", fmt(e.validos), "", "bueno") + kpi("Errores", fmt(e.errores), "", e.errores ? "malo" : "")
      + kpi("Estudiantes", fmt(e.estudiantes)) + kpi("Matrículas", fmt(e.matriculas)) + kpi("Tiempo", fmtMs(e.ms))}</div>
    <div class="dos">
      <div class="tarjeta"><h3>Errores por motivo</h3><p class="suave">Estadística guardada en una lista enlazada.</p><div class="barras">${barras}</div></div>
      <div class="tarjeta"><h3>Tope de la pila de errores</h3><p class="suave">Los últimos en entrar son los primeros en salir (LIFO). Se muestran hasta 12.</p>
        ${filas ? `<div class="tabla-marco"><table><thead><tr><th>Fuente</th><th>ID</th><th>Motivo</th><th>Detalle</th></tr></thead><tbody>${filas}</tbody></table></div>` : '<p class="vacio">Pila vacía.</p>'}</div>
    </div>
    <div class="tarjeta"><h3>Resumen del programa</h3><pre class="consola">${esc(e.resumen)}</pre></div>`;
}

// ---------------------------------------------------------------- busqueda y orden
function necesitaEtl(r) {
  if (r && r.sinEtl) { aviso("Primero ejecuta el ETL.", "mal"); return true; }
  return false;
}

async function buscar(id) {
  const r = await api("buscar", { params: { id } });
  const sal = $("#resBuscar");
  if (necesitaEtl(r)) return;
  if (!r.ok) { sal.innerHTML = `<div class="caja mal">${esc(r.texto || r.error)}</div>`; return; }
  if (!r.encontrado) {
    sal.innerHTML = `<div class="caja mal"><b>No existe</b> un estudiante con ID ${esc(id)}. Se recorrieron ${fmt(r.secuencial)} elementos para comprobarlo.</div>`;
    return;
  }
  const e = r.estudiante, max = Math.max(r.secuencial, r.binaria, r.arbol, 1);
  const barra = (n, v) => `<div class="barra-fila"><span>${n}</span><span class="pista"><span class="relleno" style="width:${Math.max(3, v / max * 100)}%"></span></span><b>${fmt(v)}</b></div>`;
  sal.innerHTML = `<div class="caja ok"><b>${esc(e.nombres)} ${esc(e.apellidos)}</b><br><span class="suave">${esc(e.carrera)} · semestre ${esc(e.semestre)} · promedio ${esc(e.promedio)} · ${esc(e.edad)} años</span></div>
    <p class="suave" style="margin-top:12px">Comparaciones necesarias (entre ${fmt(r.total)} estudiantes):</p>
    <div class="barras">${barra("Secuencial", r.secuencial)}${barra("Binaria", r.binaria)}${barra("Árbol BST", r.arbol)}</div>`;
}

async function ordenar() {
  const r = await api("ordenar", { params: { alg: $("#selAlg").value, crit: $("#selCrit").value, n: 10 }, texto: "Ordenando…" });
  const sal = $("#resOrdenar");
  if (necesitaEtl(r)) return;
  if (!r.ok) { sal.innerHTML = `<div class="caja mal">${esc(r.error)}</div>`; return; }
  const s = r.estadisticas;
  const asig = r.tipo === "asignaturas";
  const filas = r.filas.map(f => asig
    ? `<tr><td>${esc(f.codigo)}</td><td>${esc(f.nombre)}</td><td class="num">${esc(f.nivel)}</td></tr>`
    : `<tr><td>${esc(f.id)}</td><td>${esc(f.apellidos)} ${esc(f.nombres)}</td><td class="num">${esc(f.promedio)}</td></tr>`).join("");
  const cabecera = asig ? "<th>Código</th><th>Asignatura</th><th>Nivel</th>" : "<th>ID</th><th>Estudiante</th><th>Prom.</th>";
  sal.innerHTML = `<div class="rejilla kpis" style="margin:10px 0">${kpi("Comparaciones", fmt(s.comparaciones)) + kpi("Movimientos", fmt(s.movimientos)) + kpi("Tiempo", fmtMs(s.ms), s.algoritmo)}</div>
    <p class="suave">Primeros 10 de ${fmt(s.elementos)}:</p><div class="tabla-marco"><table><thead><tr>${cabecera}</tr></thead><tbody>${filas}</tbody></table></div>`;
}

async function comparar() {
  const r = await api("comparar", { texto: "Comparando algoritmos (puede tardar unos segundos)…" });
  const pre = $("#resComparar");
  pre.hidden = false;
  pre.textContent = r.ok ? r.texto : r.error;
}

// ---------------------------------------------------------------- arbol
async function cargarArbol(camino = "") {
  const r = await api("arbol", { params: { niveles: $("#selNiveles").value, camino } });
  if (r.sinEtl) return;
  if (!r.ok) { aviso(r.error || "No se pudo leer el árbol", "mal"); return; }
  $("#kpisArbol").innerHTML = kpi("Nodos", fmt(r.nodos)) + kpi("Hojas", fmt(r.hojas)) + kpi("Altura", r.altura, "mínima posible: " + r.alturaMinima)
    + kpi("Mostrando", r.niveles + " niveles", r.cortado ? "el árbol es más profundo" : "árbol completo");
  dibujarArbol($("#lienzoArbol"), r.raiz);
}

async function buscarEnArbol() {
  const id = $("#inArbolId").value.trim();
  await cargarArbol(id);
  const r = await api("buscar", { params: { id } });
  const sal = $("#resArbol");
  if (necesitaEtl(r)) return;
  if (r.encontrado) {
    sal.innerHTML = `<div class="caja ok"><b>${esc(r.estudiante.nombres)} ${esc(r.estudiante.apellidos)}</b> encontrado en ${r.camino.length} pasos: <code>${esc(r.camino.join(" → "))}</code></div>`;
  } else {
    sal.innerHTML = `<div class="caja mal">No existe el ID ${esc(id)}.</div>`;
  }
}

async function eliminarDelArbol() {
  const id = $("#inArbolId").value.trim();
  if (!id) return;
  if (!confirm("¿Eliminar el estudiante " + id + " del árbol?")) return;
  const r = await api("arbol/eliminar", { post: true, params: { id } });
  $("#resArbol").innerHTML = `<div class="caja ${r.ok ? "ok" : "mal"}">${esc(r.texto || r.error)}</div>`;
  await cargarArbol();
}

async function insertarEstudiante(ev) {
  ev.preventDefault();
  const datos = Object.fromEntries(new FormData(ev.target).entries());
  const r = await api("arbol/insertar", { post: true, params: datos });
  $("#resArbol").innerHTML = `<div class="caja ${r.ok ? "ok" : "mal"}">${esc(r.texto || r.error)}</div>`;
  if (r.ok) { $("#inArbolId").value = datos.id; await cargarArbol(datos.id); }
}

async function recorrido(tipo) {
  const r = await api("arbol/recorrido", { params: { tipo, n: 30 } });
  if (necesitaEtl(r)) return;
  $("#resRecorrido").innerHTML = `<div class="caja info"><b>${esc(r.nombre)}</b> · ${fmt(r.total)} nodos<br>
    <code style="display:block;margin-top:8px;line-height:1.9;white-space:normal">${r.ids.map(esc).join(" · ")}${r.total > r.ids.length ? " …" : ""}</code></div>`;
}

// ---------------------------------------------------------------- grafo
async function cargarGrafo() {
  const prueba = $("#chkCiclo").checked;
  const r = await api("grafo", { params: { prueba: prueba ? 1 : 0 } });
  if (r.sinEtl) return;
  if (!r.ok) { aviso(r.error || "No se pudo leer el grafo", "mal"); return; }
  detenerAnimacion(true);
  grafoDatos = r;
  grafoDibujo = new DibujoGrafo($("#lienzoGrafo"), r);
  const ids = r.vertices.map(v => v.id);
  const opciones = ids.map(i => `<option>${esc(i)}</option>`).join("");
  ["#selOrigen", "#selRutaA", "#selRutaB"].forEach(s => { const previo = $(s).value; $(s).innerHTML = opciones; if (ids.includes(previo)) $(s).value = previo; });
  if (!ids.includes($("#selRutaB").value) || $("#selRutaB").value === $("#selRutaA").value) $("#selRutaB").value = ids[ids.length - 1];
  $("#kpisGrafo").innerHTML = kpi("Vértices", r.vertices.length, "asignaturas") + kpi("Aristas", r.aristas.length, "prerrequisitos")
    + kpi("Ciclo", r.ciclo.length ? "sí" : "no", r.ciclo.length ? "hay prerrequisitos circulares" : "es un DAG", r.ciclo.length ? "malo" : "bueno");
  $("#resCiclo").innerHTML = r.ciclo.length
    ? `<div class="caja mal"><b>Ciclo detectado:</b> <code>${esc(r.ciclo.join(" → "))} → ${esc(r.ciclo[0])}</code></div>`
    : '<div class="caja ok">No hay ciclos: se puede cursar en algún orden válido.</div>';
  if (r.ciclo.length) grafoDibujo.resaltar(r.ciclo, true);
  $("#controlAnim").hidden = true;
  $("#traza").innerHTML = "";
}

async function correrRecorrido(alg) {
  if (!grafoDatos) { aviso("Primero ejecuta el ETL.", "mal"); return; }
  const r = await api("recorrido", { params: { alg, origen: $("#selOrigen").value } });
  if (!r.ok) { aviso(r.texto || r.error, "mal"); return; }
  detenerAnimacion(true);
  const pasos = pasosDeTraza(r.traza);
  animacion = { pasos, i: -1, timer: null, alg: r.algoritmo };
  $("#traza").innerHTML = r.traza.map((t, k) => `<li data-k="${k}">${esc(t)}</li>`).join("");
  const rango = $("#rangoPaso");
  rango.max = pasos.length - 1;
  rango.value = 0;
  $("#controlAnim").hidden = false;
  irAlPaso(0);
  reproducir();
}

function irAlPaso(k) {
  if (!animacion) return;
  k = Math.max(0, Math.min(animacion.pasos.length - 1, k));
  animacion.i = k;
  const p = animacion.pasos[k];
  grafoDibujo.limpiar();
  p.visitados.forEach(v => grafoDibujo.nodo(v, "n-visto"));
  p.enEspera.forEach(v => grafoDibujo.nodo(v, "n-cola"));
  if (p.actual) grafoDibujo.nodo(p.actual, "n-actual");
  if (p.aristaDe) {
    grafoDibujo.arista(p.aristaDe, p.aristaA, "activa");
    grafoDibujo.nodo(p.aristaDe, "n-visto");
  }
  $("#rangoPaso").value = k;
  $("#textoPaso").textContent = "paso " + (k + 1) + " de " + animacion.pasos.length;
  $$("#traza li").forEach((li, n) => { li.className = n === k ? "ahora" : n < k ? "hecho" : ""; });
  const act = $("#traza li.ahora");
  if (act) act.scrollIntoView({ block: "nearest" });
}

function reproducir() {
  if (!animacion) return;
  if (animacion.i >= animacion.pasos.length - 1) irAlPaso(0);
  cambiarIcono($("#btnPlay"), "pausa");
  animacion.timer = setInterval(() => {
    if (animacion.i >= animacion.pasos.length - 1) { pausar(); return; }
    irAlPaso(animacion.i + 1);
  }, 700);
}
function pausar() {
  if (animacion && animacion.timer) { clearInterval(animacion.timer); animacion.timer = null; }
  cambiarIcono($("#btnPlay"), "play");
}
function detenerAnimacion(borrar) {
  pausar();
  if (borrar) { animacion = null; }
}

async function buscarRuta() {
  const r = await api("ruta", { params: { origen: $("#selRutaA").value, destino: $("#selRutaB").value } });
  if (necesitaEtl(r)) return;
  if (!r.ok) { $("#resRuta").innerHTML = `<div class="caja mal">${esc(r.texto || r.error)}</div>`; return; }
  detenerAnimacion(true);
  $("#controlAnim").hidden = true;
  if (r.existe) {
    grafoDibujo.resaltar(r.camino);
    $("#resRuta").innerHTML = `<div class="caja ok"><b>${r.camino.length - 1} saltos:</b> <code>${esc(r.camino.join(" → "))}</code></div>`;
  } else {
    grafoDibujo.limpiar();
    $("#resRuta").innerHTML = '<div class="caja mal">No hay ruta entre esas dos asignaturas.</div>';
  }
}

// ---------------------------------------------------------------- IA y diagramas
async function pedirIa(tipo) {
  const caja = $("#textoIa");
  const r = await api("ia", { params: { tipo }, texto: "Consultando a la IA…" });
  if (necesitaEtl(r)) return;
  if (!r.ok) { caja.textContent = r.error; return; }
  caja.innerHTML = esc(r.texto) + `<span class="origen">Origen: ${esc(r.origen)}${r.api ? "" : " (explicación generada localmente con los mismos datos)"}</span>`;
}

let diagramas = [], diagramaActual = 0;
async function cargarDiagramas() {
  if (!estado.etlListo) return;
  const r = await api("diagramas", { texto: "Dibujando flujogramas…" });
  if (!r.ok) return;
  diagramas = r.diagramas;
  $("#pestanasDiagramas").innerHTML = diagramas.map((d, i) => `<button role="tab" data-i="${i}">${esc(d.titulo)}</button>`).join("");
  mostrarDiagrama(Math.min(diagramaActual, diagramas.length - 1));
}
function mostrarDiagrama(i) {
  diagramaActual = i;
  const d = diagramas[i];
  if (!d) return;
  $$("#pestanasDiagramas button").forEach((b, k) => b.classList.toggle("activo", k === i));
  $("#descDiagrama").textContent = d.descripcion;
  const marca = Date.now();
  $("#galeria").innerHTML = Array.from({ length: d.bloques }, (_, b) =>
    `<img loading="lazy" alt="${esc(d.titulo)} (parte ${b + 1})" src="/api/diagrama?nombre=${encodeURIComponent(d.nombre)}&bloque=${b}&t=${marca}">`).join("");
}

// ---------------------------------------------------------------- PDF
async function generarPdf() {
  const r = await api("pdf", { post: true, texto: "Generando el PDF con todos los gráficos…" });
  const sal = $("#resPdf");
  if (!r.ok) { sal.innerHTML = `<div class="caja mal">${esc(r.texto || r.error)}</div>`; return; }
  await refrescarEstado();
  sal.innerHTML = `<div class="caja ok"><b>PDF listo</b> · ${fmtBytes(r.bytes)} · ${fmtMs(r.ms)}<br>
    Guardado en <code>${esc(r.absoluta)}</code>
    <div class="fila"><a class="btn primario" href="/api/pdf" target="_blank" rel="noopener">Ver PDF</a>
    <button class="btn" id="btnCarpeta2">Abrir carpeta</button></div></div>`;
  $("#btnCarpeta2").addEventListener("click", abrirCarpeta);
  pintarIconos(sal);
  cargarSalida();
}
async function abrirCarpeta() {
  const r = await api("abrir-carpeta", { post: true });
  aviso(r.texto || r.error, r.ok ? "ok" : "mal", 6000);
}
async function cargarSalida() {
  const r = await api("salida");
  if (!r.ok) return;
  $("#listaSalida").innerHTML = r.archivos.length
    ? `<div class="tabla-marco"><table><thead><tr><th>Archivo</th><th>Tamaño</th></tr></thead><tbody>${r.archivos.map(a =>
      `<tr><td>${a.ruta.endsWith(".pdf") ? `<a href="/api/pdf" target="_blank" rel="noopener">${esc(a.ruta)}</a>` : esc(a.ruta)}</td><td class="num">${fmtBytes(a.bytes)}</td></tr>`).join("")}</tbody></table></div>`
    : '<p class="suave">Todavía no hay archivos.</p>';
}

// ---------------------------------------------------------------- arranque
function iniciar() {
  temaInicial();
  pintarIconos();
  $("#arteHeroe").innerHTML = `<svg viewBox="0 0 320 200" role="presentation"><g fill="none" stroke="currentColor" stroke-width="2" style="color:var(--marca-2)">
    <path d="M160 34L90 96M160 34L230 96M90 96L55 160M90 96L125 160M230 96L195 160M230 96L265 160"/></g>
    <g class="nodo"><rect class="n-caja" x="128" y="14" width="64" height="32" rx="9"/><rect class="n-caja" x="58" y="78" width="64" height="32" rx="9"/><rect class="n-caja" x="198" y="78" width="64" height="32" rx="9"/>
    <rect class="n-caja" x="23" y="144" width="64" height="32" rx="9"/><rect class="n-caja" x="93" y="144" width="64" height="32" rx="9"/><rect class="n-caja" x="163" y="144" width="64" height="32" rx="9"/><rect class="n-caja" x="233" y="144" width="64" height="32" rx="9"/></g></svg>`;

  $("#btnTema").addEventListener("click", () => aplicarTema(document.documentElement.dataset.tema === "oscuro" ? "claro" : "oscuro"));
  $("#btnMenu").addEventListener("click", () => document.body.classList.add("menu-abierto"));
  $("#velo").addEventListener("click", () => document.body.classList.remove("menu-abierto"));
  $$("#selDataset button").forEach(b => b.addEventListener("click", () => cambiarDataset(b.dataset.modo)));
  $("#btnInicioEtl").addEventListener("click", ejecutarEtl);
  $("#btnEtl").addEventListener("click", ejecutarEtl);

  $("#formBuscar").addEventListener("submit", e => { e.preventDefault(); buscar($("#inBuscar").value.trim()); });
  $("#btnAzar").addEventListener("click", async () => {
    const r = await api("lista", { params: { n: 100 } });
    if (necesitaEtl(r) || !r.ok) return;
    $("#inBuscar").value = r.filas[Math.floor(Math.random() * r.filas.length)].id;
    buscar($("#inBuscar").value);
  });
  $("#formOrdenar").addEventListener("submit", e => { e.preventDefault(); ordenar(); });
  $("#btnComparar").addEventListener("click", comparar);

  $("#selNiveles").addEventListener("change", () => cargarArbol());
  $("#formArbolBuscar").addEventListener("submit", e => { e.preventDefault(); buscarEnArbol(); });
  $("#btnArbolEliminar").addEventListener("click", eliminarDelArbol);
  $("#formInsertar").addEventListener("submit", insertarEstudiante);
  $$("[data-recorrido]").forEach(b => b.addEventListener("click", () => recorrido(b.dataset.recorrido)));

  $("#chkCiclo").addEventListener("change", cargarGrafo);
  $$("[data-alg]").forEach(b => b.addEventListener("click", () => correrRecorrido(b.dataset.alg)));
  $("#btnPlay").addEventListener("click", () => (animacion && animacion.timer ? pausar() : reproducir()));
  $("#btnAtras").addEventListener("click", () => { pausar(); animacion && irAlPaso(animacion.i - 1); });
  $("#btnAdelante").addEventListener("click", () => { pausar(); animacion && irAlPaso(animacion.i + 1); });
  $("#rangoPaso").addEventListener("input", e => { pausar(); irAlPaso(+e.target.value); });
  $("#btnRuta").addEventListener("click", buscarRuta);

  $$("[data-ia]").forEach(b => b.addEventListener("click", () => pedirIa(b.dataset.ia)));
  $("#pestanasDiagramas").addEventListener("click", e => { const b = e.target.closest("button"); if (b) mostrarDiagrama(+b.dataset.i); });
  $("#galeria").addEventListener("click", e => {
    if (e.target.tagName !== "IMG") return;
    $("#visorImg").src = e.target.src;
    $("#visor").classList.remove("oculto");
  });
  $("#cerrarVisor").addEventListener("click", () => $("#visor").classList.add("oculto"));
  $("#visor").addEventListener("click", e => { if (e.target.id === "visor") $("#visor").classList.add("oculto"); });
  document.addEventListener("keydown", e => { if (e.key === "Escape") $("#visor").classList.add("oculto"); });

  $("#btnPdf").addEventListener("click", generarPdf);
  $("#btnCarpeta").addEventListener("click", abrirCarpeta);

  window.addEventListener("hashchange", () => irA(location.hash.slice(1)));
  refrescarEstado().then(() => irA(location.hash.slice(1) || "inicio"));
}
document.addEventListener("DOMContentLoaded", iniciar);
