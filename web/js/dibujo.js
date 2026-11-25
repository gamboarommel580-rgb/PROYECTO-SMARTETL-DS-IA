// Dibujo en SVG del arbol BST y del grafo. Todo sale de los datos reales que entrega el servidor Java.
"use strict";

const NS = "http://www.w3.org/2000/svg";
function el(nombre, atributos = {}, hijos = []) {
  const e = document.createElementNS(NS, nombre);
  for (const k in atributos) e.setAttribute(k, atributos[k]);
  hijos.forEach(h => e.appendChild(typeof h === "string" ? document.createTextNode(h) : h));
  return e;
}
function marcadores(svg) {
  const defs = el("defs");
  ["", "activa", "ruta"].forEach(c => {
    const m = el("marker", { id: "flecha" + c, viewBox: "0 0 10 10", refX: "9", refY: "5", markerWidth: "7", markerHeight: "7", orient: "auto-start-reverse" });
    m.appendChild(el("path", { d: "M0 0L10 5L0 10z", class: "punta " + c }));
    defs.appendChild(m);
  });
  svg.appendChild(defs);
}

// El dibujo se encoge para caber en pantalla, pero nunca por debajo de un ancho legible (ahi aparece scroll)
function ajustar(svg, ancho) {
  svg.removeAttribute("width");
  svg.removeAttribute("height");
  svg.style.width = "100%";
  svg.style.maxWidth = ancho + "px";
  svg.style.minWidth = Math.min(ancho, 1100) + "px";
  svg.style.height = "auto";
}

// ---------------------------------------------------------------- ARBOL
const A_ANCHO = 104, A_ALTO = 44, A_SEP = 14, A_NIVEL = 82;

function dibujarArbol(contenedor, raiz) {
  contenedor.innerHTML = "";
  if (!raiz) {
    contenedor.innerHTML = '<p class="vacio">El árbol está vacío.</p>';
    return;
  }
  // Posicion horizontal por orden InOrden: cada nodo ocupa su propia columna, asi nunca se pisan
  const nodos = [];
  let columna = 0, profundidad = 0;
  (function colocar(n, nivel) {
    if (!n) return;
    colocar(n.l, nivel + 1);
    nodos.push({ n, nivel, col: columna++ });
    n.pos = nodos[nodos.length - 1];
    profundidad = Math.max(profundidad, nivel);
    colocar(n.r, nivel + 1);
  })(raiz, 0);

  const ancho = columna * (A_ANCHO + A_SEP) + 20;
  const alto = (profundidad + 1) * A_NIVEL + 30;
  const svg = el("svg", { width: Math.max(ancho, 320), height: alto, viewBox: `0 0 ${Math.max(ancho, 320)} ${alto}`, role: "img", "aria-label": "Árbol binario de búsqueda" });
  const x = p => 10 + p.col * (A_ANCHO + A_SEP) + A_ANCHO / 2 + (Math.max(ancho, 320) - ancho) / 2;
  const y = p => 16 + p.nivel * A_NIVEL + A_ALTO / 2;

  const aristas = el("g"), cajas = el("g");
  nodos.forEach(({ n }) => {
    [n.l, n.r].forEach(h => {
      if (!h) return;
      const activa = n.enCamino && h.enCamino;
      aristas.appendChild(el("path", {
        d: `M${x(n.pos)} ${y(n.pos) + A_ALTO / 2} C${x(n.pos)} ${y(n.pos) + A_NIVEL / 2 + 8}, ${x(h.pos)} ${y(h.pos) - A_NIVEL / 2 - 4}, ${x(h.pos)} ${y(h.pos) - A_ALTO / 2}`,
        class: "arista" + (activa ? " activa" : "")
      }));
    });
  });
  nodos.forEach(({ n }) => {
    const g = el("g", { class: "nodo" + (n.enCamino ? " n-camino" : "") + (n.masAbajo ? " n-mas" : ""), transform: `translate(${x(n.pos) - A_ANCHO / 2},${y(n.pos) - A_ALTO / 2})` });
    g.appendChild(el("title", {}, [n.k + " · " + n.nombre + (n.masAbajo ? " (tiene más niveles debajo)" : "")]));
    g.appendChild(el("rect", { class: "n-caja", width: A_ANCHO, height: A_ALTO, rx: 11 }));
    g.appendChild(el("text", { class: "n-texto", x: A_ANCHO / 2, y: 18 }, [n.k]));
    const nombre = n.nombre.length > 16 ? n.nombre.slice(0, 15) + "…" : n.nombre;
    g.appendChild(el("text", { class: "n-sub", x: A_ANCHO / 2, y: 33 }, [nombre]));
    cajas.appendChild(g);
  });
  svg.append(aristas, cajas);
  ajustar(svg, Math.max(ancho, 320));
  contenedor.appendChild(svg);
}

// ---------------------------------------------------------------- GRAFO
const G_ANCHO = 150, G_ALTO = 46, G_COL = 230, G_FILA = 76;

class DibujoGrafo {
  constructor(contenedor, datos) {
    this.contenedor = contenedor;
    this.datos = datos;
    this.nodos = {};
    this.lineas = {};
    this.armar();
  }

  // Capas por camino mas largo, ignorando las aristas que cierran un ciclo (se detectan con un DFS)
  calcularCapas() {
    const ids = this.datos.vertices.map(v => v.id);
    const sal = {};
    ids.forEach(i => (sal[i] = []));
    this.datos.aristas.forEach(a => sal[a.de] && sal[a.de].push(a.a));
    const estado = {}, retroceso = new Set();
    for (const raiz of ids) {
      if (estado[raiz]) continue;
      const pila = [[raiz, 0]];
      estado[raiz] = 1;
      while (pila.length) {
        const tope = pila[pila.length - 1];
        const [v, i] = tope;
        if (i >= sal[v].length) { estado[v] = 2; pila.pop(); continue; }
        tope[1]++;
        const w = sal[v][i];
        if (estado[w] === 1) retroceso.add(v + ">" + w);
        else if (!estado[w]) { estado[w] = 1; pila.push([w, 0]); }
      }
    }
    const capa = {};
    ids.forEach(i => (capa[i] = 0));
    for (let pasada = 0; pasada < ids.length; pasada++) {
      let cambio = false;
      this.datos.aristas.forEach(a => {
        if (retroceso.has(a.de + ">" + a.a)) return;
        if (capa[a.a] < capa[a.de] + 1) { capa[a.a] = capa[a.de] + 1; cambio = true; }
      });
      if (!cambio) break;
    }
    this.retroceso = retroceso;
    return capa;
  }

  armar() {
    const capa = this.calcularCapas();
    const porCapa = [];
    this.datos.vertices.forEach(v => { (porCapa[capa[v.id]] = porCapa[capa[v.id]] || []).push(v); });
    // Orden dentro de la capa: promedio de la posicion de los predecesores (reduce cruces)
    const fila = {};
    porCapa.forEach((lista, c) => {
      if (!lista) return;
      if (c === 0) lista.sort((a, b) => a.id.localeCompare(b.id));
      else {
        const peso = v => {
          const ps = this.datos.aristas.filter(a => a.a === v.id && capa[a.de] < c).map(a => fila[a.de]);
          return ps.length ? ps.reduce((s, p) => s + p, 0) / ps.length : 99;
        };
        lista.sort((a, b) => peso(a) - peso(b) || a.id.localeCompare(b.id));
      }
      lista.forEach((v, i) => (fila[v.id] = i));
    });
    const capas = porCapa.length, maxFilas = Math.max(...porCapa.filter(Boolean).map(l => l.length));
    const ancho = capas * G_COL + 40, alto = maxFilas * G_FILA + 56;
    this.contenedor.innerHTML = "";
    const svg = el("svg", { width: ancho, height: alto, viewBox: `0 0 ${ancho} ${alto}`, role: "img", "aria-label": "Grafo de prerrequisitos" });
    marcadores(svg);
    const pos = {};
    this.datos.vertices.forEach(v => {
      const n = porCapa[capa[v.id]].length;
      const desplazamiento = (maxFilas - n) * G_FILA / 2;
      pos[v.id] = { x: 24 + capa[v.id] * G_COL, y: 36 + desplazamiento + fila[v.id] * G_FILA };
    });
    // Etiquetas de capa
    for (let c = 0; c < capas; c++) {
      svg.appendChild(el("text", { class: "nivel-etq", x: 24 + c * G_COL, y: 18 }, [c === 0 ? "sin prerrequisito" : "capa " + (c + 1)]));
    }
    const gAristas = el("g"), gNodos = el("g");
    this.datos.aristas.forEach(a => {
      const p = pos[a.de], q = pos[a.a];
      if (!p || !q) return;
      let d;
      const atras = this.retroceso.has(a.de + ">" + a.a) || capa[a.a] <= capa[a.de];
      if (atras) {
        // arista que vuelve: sale por arriba y rodea
        const x1 = p.x + G_ANCHO / 2, y1 = p.y, x2 = q.x + G_ANCHO / 2, y2 = q.y;
        const alto2 = Math.min(y1, y2) - 26;
        d = `M${x1} ${y1} C${x1} ${alto2}, ${x2} ${alto2}, ${x2} ${y2}`;
      } else {
        const x1 = p.x + G_ANCHO, y1 = p.y + G_ALTO / 2, x2 = q.x, y2 = q.y + G_ALTO / 2, m = (x2 - x1) / 2;
        d = `M${x1} ${y1} C${x1 + m} ${y1}, ${x2 - m} ${y2}, ${x2 - 2} ${y2}`;
      }
      const l = el("path", { d, class: "arista", "marker-end": "url(#flecha)" });
      this.lineas[a.de + ">" + a.a] = l;
      gAristas.appendChild(l);
    });
    this.datos.vertices.forEach(v => {
      const p = pos[v.id];
      const g = el("g", { class: "nodo", transform: `translate(${p.x},${p.y})`, tabindex: "0" });
      g.appendChild(el("title", {}, [v.id + " · " + v.nombre + " · " + v.creditos + " créditos"]));
      g.appendChild(el("rect", { class: "n-caja", width: G_ANCHO, height: G_ALTO, rx: 11 }));
      g.appendChild(el("text", { class: "n-texto", x: G_ANCHO / 2, y: 19 }, [v.id]));
      const nombre = v.nombre.length > 22 ? v.nombre.slice(0, 21) + "…" : v.nombre;
      g.appendChild(el("text", { class: "n-sub", x: G_ANCHO / 2, y: 34 }, [nombre]));
      this.nodos[v.id] = g;
      gNodos.appendChild(g);
    });
    svg.append(gAristas, gNodos);
    ajustar(svg, ancho);
    this.contenedor.appendChild(svg);
  }

  limpiar() {
    Object.values(this.nodos).forEach(g => g.setAttribute("class", "nodo"));
    Object.values(this.lineas).forEach(l => { l.setAttribute("class", "arista"); l.setAttribute("marker-end", "url(#flecha)"); });
  }

  nodo(id, clase) {
    const g = this.nodos[id];
    if (g) g.setAttribute("class", "nodo " + clase);
  }

  arista(de, a, clase) {
    const l = this.lineas[de + ">" + a];
    if (!l) return;
    l.setAttribute("class", "arista " + clase);
    l.setAttribute("marker-end", "url(#flecha" + clase + ")");
  }

  // Pinta una ruta o un ciclo (lista de ids en orden)
  resaltar(ids, cerrar = false) {
    this.limpiar();
    ids.forEach(i => this.nodo(i, "n-ruta"));
    for (let i = 0; i + 1 < ids.length; i++) this.arista(ids[i], ids[i + 1], "ruta");
    if (cerrar && ids.length > 1) this.arista(ids[ids.length - 1], ids[0], "ruta");
  }
}

// Convierte las lineas de traza del recorrido en estados paso a paso
function pasosDeTraza(traza) {
  const codigo = /[A-Z]{2,}\d{2,}/g;
  const visitados = [], pasos = [];
  const enEspera = new Set();
  traza.forEach(linea => {
    const antes = linea.split("|")[0];
    const resto = (linea.split("|")[1] || "");
    const codigos = antes.match(codigo) || [];
    const paso = { texto: linea, actual: null, aristaDe: null, aristaA: null };
    if (/visitar/i.test(antes) && !/ya visitado/i.test(antes)) {
      paso.actual = codigos[0];
      visitados.push(codigos[0]);
    } else if (/(Encolar|Apilar)/.test(antes) && codigos.length > 1) {
      paso.aristaDe = codigos[1];
      paso.aristaA = codigos[0];
    }
    // contenido actual de la cola o la pila
    enEspera.clear();
    (resto.match(codigo) || []).forEach(c => enEspera.add(c));
    paso.visitados = visitados.slice();
    paso.enEspera = new Set(enEspera);
    pasos.push(paso);
  });
  return pasos;
}
