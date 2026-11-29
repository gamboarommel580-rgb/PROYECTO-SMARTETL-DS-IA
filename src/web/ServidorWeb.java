package web;

import algoritmos.BFS;
import algoritmos.ComparacionAlgoritmos;
import algoritmos.CriteriosOrden;
import algoritmos.DFS;
import algoritmos.ResultadoRecorrido;
import app.DiagramasProyecto;
import app.ReportePdf;
import app.SistemaSmartETL;
import estructuras.ArbolBST;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.ListaSecuencial;
import estructuras.Nodo;
import estructuras.NodoArbol;
import estructuras.Pila;
import estructuras.Vertice;
import etl.Transform;
import ia.AnalizadorIA;
import ia.Diagrama;
import ia.RenderMermaid;
import model.Asignatura;
import model.ConteoError;
import model.ErrorETL;
import model.Estudiante;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;

/**
 * Interfaz web local. Es un servidor HTTP del propio JDK (sin librerias ni frameworks) que:
 *  - entrega los archivos de la carpeta web/ (HTML, CSS y JavaScript), y
 *  - responde a /api/... con JSON calculado por el codigo Java real del proyecto
 *    (el mismo ETL, BST, grafo, BFS/DFS e IA que usan la consola y la ventana Swing).
 *
 * Solo escucha en 127.0.0.1 (nadie mas en la red puede entrar) y atiende una peticion a la
 * vez, porque SistemaSmartETL guarda estado y no esta pensado para varios hilos.
 */
public class ServidorWeb {

    private static final Path CARPETA_WEB = Path.of("web");
    private static final String CABECERA_API = "X-SmartETL";

    private final SistemaSmartETL sistema;
    private HttpServer servidor;
    private java.util.concurrent.ExecutorService hilo;
    private int puerto;

    /** Diagramas ya dibujados; se rehacen cuando cambian los datos. */
    private ListaSecuencial<Diagrama> diagramas;
    private ListaSecuencial<ListaSecuencial<BufferedImage>> imagenesDiagramas;

    public ServidorWeb(SistemaSmartETL sistema) {
        this.sistema = sistema;
    }

    /**
     * Arranca el servidor en el primer puerto libre desde el indicado y devuelve la URL.
     * Con 0 el sistema operativo elige un puerto libre (lo usan las pruebas).
     */
    public String iniciar(int puertoInicial) throws IOException {
        if (puertoInicial < 0 || puertoInicial > 65535) {
            throw new IOException("Puerto fuera del rango 0-65535: " + puertoInicial);
        }
        if (!Files.isDirectory(CARPETA_WEB)) {
            throw new IOException("No se encontro la carpeta web/. Ejecute el programa desde la raiz del proyecto.");
        }
        IOException ultimo = null;
        for (int p = puertoInicial; p <= 65535 && p < puertoInicial + 20; p++) {
            try {
                servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), p), 0);
                puerto = servidor.getAddress().getPort();
                break;
            } catch (IOException e) {
                ultimo = e;
            }
        }
        if (servidor == null) {
            throw new IOException("No hay un puerto libre: " + (ultimo != null ? ultimo.getMessage() : ""));
        }
        servidor.createContext("/", this::atender);
        hilo = Executors.newSingleThreadExecutor();
        servidor.setExecutor(hilo);
        servidor.start();
        return "http://localhost:" + puerto + "/";
    }

    public void detener() {
        if (servidor != null) {
            servidor.stop(0);
        }
        if (hilo != null) {
            hilo.shutdownNow();
        }
    }

    // ------------------------------------------------------------------
    // Atencion de peticiones
    // ------------------------------------------------------------------

    private void atender(HttpExchange ex) throws IOException {
        try {
            String host = ex.getRequestHeaders().getFirst("Host");
            if (host == null || !(host.equals("localhost:" + puerto) || host.equals("127.0.0.1:" + puerto))) {
                enviar(ex, 403, "text/plain; charset=utf-8", "Host no permitido".getBytes(StandardCharsets.UTF_8));
                return;
            }
            String ruta = ex.getRequestURI().getPath();
            if (ruta.startsWith("/api/")) {
                // Las operaciones que cambian datos exigen una cabecera propia: otro sitio web no puede
                // enviarla sin pedir permiso (CORS), asi nadie puede disparar un ETL desde otra pagina.
                if (ex.getRequestMethod().equals("POST") && ex.getRequestHeaders().getFirst(CABECERA_API) == null) {
                    enviar(ex, 403, "text/plain; charset=utf-8", "Falta la cabecera".getBytes(StandardCharsets.UTF_8));
                    return;
                }
                api(ex, ruta, ex.getRequestURI().getRawQuery());
            } else {
                archivoEstatico(ex, ruta);
            }
        } catch (PeticionInvalida e) {
            json(ex, 400, resultado(false, e.getMessage()));
        } catch (RuntimeException | IOException e) {
            errorInterno(ex, e);
        } finally {
            ex.close();
        }
    }

    /** Parametro de la URL que no se puede leer (por ejemplo %zz): es culpa de la peticion, no del servidor. */
    private static class PeticionInvalida extends RuntimeException {
        PeticionInvalida(String mensaje) {
            super(mensaje);
        }
    }

    /** Responde 500 si todavia se puede; si el cliente ya se fue, no hay nada que enviar. */
    private static void errorInterno(HttpExchange ex, Exception e) {
        try {
            json(ex, 500, new JsonSalida().objeto().campo("ok", false)
                    .campo("error", "Error interno: " + e).finObjeto().toString());
        } catch (IOException | RuntimeException ignorada) {
            // la respuesta ya habia empezado o la conexion se cerro
        }
    }

    private void archivoEstatico(HttpExchange ex, String ruta) throws IOException {
        String metodo = ex.getRequestMethod();
        if (!metodo.equals("GET") && !metodo.equals("HEAD")) {
            ex.getResponseHeaders().set("Allow", "GET, HEAD");
            enviar(ex, 405, "text/plain; charset=utf-8", "Metodo no permitido".getBytes(StandardCharsets.UTF_8));
            return;
        }
        if (ruta.equals("/")) {
            ruta = "/index.html";
        }
        Path archivo;
        try {
            archivo = CARPETA_WEB.resolve(ruta.substring(1)).normalize();
        } catch (java.nio.file.InvalidPathException e) {
            archivo = null;   // caracteres que Windows no admite en rutas (<, >, :, byte nulo...)
        }
        if (archivo == null || !archivo.startsWith(CARPETA_WEB) || !Files.isRegularFile(archivo)) {
            enviar(ex, 404, "text/plain; charset=utf-8", "No encontrado".getBytes(StandardCharsets.UTF_8));
            return;
        }
        enviar(ex, 200, tipoContenido(archivo.getFileName().toString()), Files.readAllBytes(archivo));
    }

    private static String tipoContenido(String nombre) {
        String n = nombre.toLowerCase();
        if (n.endsWith(".html")) {
            return "text/html; charset=utf-8";
        } else if (n.endsWith(".css")) {
            return "text/css; charset=utf-8";
        } else if (n.endsWith(".js")) {
            return "text/javascript; charset=utf-8";
        } else if (n.endsWith(".svg")) {
            return "image/svg+xml";
        } else if (n.endsWith(".png")) {
            return "image/png";
        } else if (n.endsWith(".json")) {
            return "application/json; charset=utf-8";
        }
        return "application/octet-stream";
    }

    private static void enviar(HttpExchange ex, int codigo, String tipo, byte[] datos) throws IOException {
        ex.getResponseHeaders().set("Content-Type", tipo);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        // HEAD pide solo las cabeceras: se responde sin cuerpo
        boolean sinCuerpo = datos.length == 0 || ex.getRequestMethod().equals("HEAD");
        ex.sendResponseHeaders(codigo, sinCuerpo ? -1 : datos.length);
        if (!sinCuerpo) {
            try (OutputStream salida = ex.getResponseBody()) {
                salida.write(datos);
            }
        }
    }

    private static void json(HttpExchange ex, int codigo, String cuerpo) throws IOException {
        enviar(ex, codigo, "application/json; charset=utf-8", cuerpo.getBytes(StandardCharsets.UTF_8));
    }

    private static String param(String consulta, String nombre, String defecto) {
        if (consulta == null) {
            return defecto;
        }
        for (String par : consulta.split("&")) {
            int igual = par.indexOf('=');
            String clave = igual < 0 ? par : par.substring(0, igual);
            if (clave.equals(nombre)) {
                try {
                    return igual < 0 ? "" : URLDecoder.decode(par.substring(igual + 1), StandardCharsets.UTF_8);
                } catch (IllegalArgumentException e) {
                    throw new PeticionInvalida("El parametro " + nombre + " esta mal codificado");
                }
            }
        }
        return defecto;
    }

    private static int entero(String consulta, String nombre, int defecto) {
        try {
            return Integer.parseInt(param(consulta, nombre, "").trim());
        } catch (NumberFormatException e) {
            return defecto;
        }
    }

    // ------------------------------------------------------------------
    // API
    // ------------------------------------------------------------------

    private void api(HttpExchange ex, String ruta, String q) throws IOException {
        boolean post = ex.getRequestMethod().equals("POST");
        switch (ruta) {
            case "/api/estado" -> json(ex, 200, estado());
            case "/api/dataset" -> {
                if (!post) {
                    metodoNoPermitido(ex);
                    return;
                }
                boolean masivo = param(q, "modo", "base").equals("masivo");
                String mensaje = sistema.usarDataset(masivo, 80000);
                invalidarDiagramas();
                json(ex, 200, estadoConMensaje(mensaje));
            }
            case "/api/etl" -> {
                if (!post) {
                    metodoNoPermitido(ex);
                    return;
                }
                json(ex, 200, ejecutarEtl());
            }
            case "/api/lista" -> json(ex, 200, lista(entero(q, "n", 15)));
            case "/api/buscar" -> json(ex, 200, buscar(param(q, "id", "").trim()));
            case "/api/ordenar" -> json(ex, 200, ordenar(entero(q, "alg", 4), entero(q, "crit", 1), entero(q, "n", 10)));
            case "/api/comparar" -> json(ex, 200, new JsonSalida().objeto().campo("ok", true)
                    .campo("texto", ComparacionAlgoritmos.ejecutar()).finObjeto().toString());
            case "/api/arbol" -> json(ex, 200, arbol(entero(q, "niveles", 4), param(q, "camino", "").trim()));
            case "/api/arbol/insertar" -> {
                if (!post) {
                    metodoNoPermitido(ex);
                    return;
                }
                String[] campos = {param(q, "id", ""), param(q, "nombres", ""), param(q, "apellidos", ""),
                    param(q, "edad", ""), param(q, "carrera", ""), param(q, "semestre", ""), param(q, "promedio", "")};
                String texto = sistema.insertarEstudiante(campos);
                invalidarDiagramas();
                json(ex, 200, resultado(texto.startsWith("Insertado"), texto));
            }
            case "/api/arbol/eliminar" -> {
                if (!post) {
                    metodoNoPermitido(ex);
                    return;
                }
                String texto = sistema.eliminarDelArbol(param(q, "id", "").trim());
                invalidarDiagramas();
                json(ex, 200, resultado(texto.startsWith("Eliminado"), texto));
            }
            case "/api/arbol/recorrido" -> json(ex, 200, recorridoArbol(entero(q, "tipo", 1), entero(q, "n", 20)));
            case "/api/grafo" -> json(ex, 200, grafo(param(q, "prueba", "0").equals("1")));
            case "/api/recorrido" -> json(ex, 200, recorridoGrafo(param(q, "alg", "bfs"), param(q, "origen", "")));
            case "/api/ruta" -> json(ex, 200, ruta(param(q, "origen", ""), param(q, "destino", "")));
            case "/api/ia" -> json(ex, 200, ia(param(q, "tipo", "arbol")));
            case "/api/diagramas" -> json(ex, 200, listaDiagramas());
            case "/api/diagrama" -> diagrama(ex, param(q, "nombre", ""), entero(q, "bloque", 0));
            case "/api/pdf" -> pdf(ex, post);
            case "/api/salida" -> json(ex, 200, archivosDeSalida());
            case "/api/abrir-carpeta" -> {
                if (!post) {
                    metodoNoPermitido(ex);
                    return;
                }
                json(ex, 200, abrirCarpeta());
            }
            default -> json(ex, 404, resultado(false, "No existe " + ruta));
        }
    }

    private static void metodoNoPermitido(HttpExchange ex) throws IOException {
        json(ex, 405, resultado(false, "Use POST para esta operacion"));
    }

    private static String resultado(boolean ok, String texto) {
        return new JsonSalida().objeto().campo("ok", ok).campo("texto", texto).finObjeto().toString();
    }

    private static String sinEtl() {
        return new JsonSalida().objeto().campo("ok", false).campo("sinEtl", true)
                .campo("error", "Primero ejecute el ETL.").finObjeto().toString();
    }

    private void invalidarDiagramas() {
        diagramas = null;
        imagenesDiagramas = null;
    }

    // ------------------------------------------------------------------
    // Estado y ETL
    // ------------------------------------------------------------------

    private String estado() {
        return estadoConMensaje(null);
    }

    private String estadoConMensaje(String mensaje) {
        JsonSalida j = new JsonSalida().objeto().campo("ok", true);
        j.campo("masivo", sistema.getCarpetaDatos().equals(SistemaSmartETL.CARPETA_MASIVA));
        j.campo("carpeta", sistema.getCarpetaDatos());
        j.campo("etlListo", sistema.etlListo());
        j.campo("estudiantes", sistema.etlListo() ? sistema.getTransformacion().getEstudiantes().tamanio() : 0);
        j.campo("iaApi", AnalizadorIA.apiConfigurada());
        j.campo("proveedor", AnalizadorIA.nombreProveedor());
        j.campo("modelo", AnalizadorIA.modelo());
        j.campo("iaDescripcion", AnalizadorIA.descripcion());
        j.campo("limiteCuadratico", SistemaSmartETL.LIMITE_CUADRATICO);
        Path pdf = ReportePdf.RUTA;
        j.campo("hayPdf", Files.exists(pdf));
        if (mensaje != null) {
            j.campo("mensaje", mensaje.trim());
        }
        return j.finObjeto().toString();
    }

    private String ejecutarEtl() {
        long inicio = System.nanoTime();
        String resumen = sistema.ejecutarEtlCompleto();
        double ms = (System.nanoTime() - inicio) / 1_000_000.0;
        invalidarDiagramas();
        Transform t = sistema.getTransformacion();
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).campo("resumen", resumen).campo("ms", ms);
        j.campo("procesados", t.getProcesados()).campo("validos", t.getValidos());
        j.campo("errores", t.getErrores().tamanio());
        j.campo("estudiantes", t.getEstudiantes().tamanio()).campo("asignaturas", t.getAsignaturas().tamanio());
        j.campo("matriculas", t.getMatriculas().tamanio()).campo("prerrequisitos", t.getPrerequisitos().tamanio());
        j.lista("motivos");
        for (Nodo<ConteoError> n = t.getEstadisticas().getCabeza(); n != null; n = n.siguiente) {
            j.objeto().campo("motivo", n.dato.getMotivo()).campo("cantidad", n.dato.getCantidad()).finObjeto();
        }
        j.finLista();
        j.lista("pila");
        for (ErrorETL e : topeDeLaPila(t.getErrores(), 12)) {
            if (e != null) {
                j.objeto().campo("fuente", e.getFuente()).campo("id", e.getIdentificador())
                        .campo("motivo", e.getMotivo()).campo("detalle", e.getDetalle()).finObjeto();
            }
        }
        j.finLista();
        return j.finObjeto().toString();
    }

    /** Lee los primeros N errores desapilando y los devuelve a la pila en su orden original. */
    private static ErrorETL[] topeDeLaPila(Pila<ErrorETL> pila, int cantidad) {
        ErrorETL[] sacados = new ErrorETL[cantidad];
        int n = 0;
        while (n < cantidad && !pila.estaVacia()) {
            sacados[n++] = pila.desapilar();
        }
        for (int i = n - 1; i >= 0; i--) {
            pila.apilar(sacados[i]);
        }
        return sacados;
    }

    private static void filaEstudiante(JsonSalida j, Estudiante e) {
        j.objeto().campo("id", e.getId()).campo("nombres", e.getNombres()).campo("apellidos", e.getApellidos())
                .campo("edad", e.getEdad()).campo("carrera", e.getCarrera()).campo("semestre", e.getSemestre())
                .campo("promedio", e.getPromedio()).finObjeto();
    }

    private String lista(int cantidad) {
        if (!sistema.etlListo()) {
            return sinEtl();
        }
        ListaEnlazada<Estudiante> lista = sistema.getTransformacion().getEstudiantes();
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).campo("total", lista.tamanio());
        j.lista("filas");
        int n = 0;
        for (Nodo<Estudiante> x = lista.getCabeza(); x != null && n < Math.min(cantidad, 100); x = x.siguiente, n++) {
            filaEstudiante(j, x.dato);
        }
        return j.finLista().finObjeto().toString();
    }

    // ------------------------------------------------------------------
    // Busqueda y ordenamiento
    // ------------------------------------------------------------------

    private String buscar(String id) {
        if (id.isEmpty()) {
            return resultado(false, "Escriba un ID.");
        }
        SistemaSmartETL.ComparacionBusqueda r = sistema.compararBusqueda(id);
        if (r == null) {
            return sinEtl();
        }
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).campo("encontrado", r.encontrado != null);
        j.campo("secuencial", r.secuencial).campo("binaria", r.binaria).campo("arbol", r.arbol);
        j.campo("total", sistema.getTransformacion().getEstudiantes().tamanio());
        if (r.encontrado != null) {
            JsonSalida fila = new JsonSalida();
            filaEstudiante(fila, r.encontrado);
            j.crudo("estudiante", fila.toString());
        }
        j.lista("camino");
        for (Nodo<String> n = r.camino.getCabeza(); n != null; n = n.siguiente) {
            j.valor(n.dato);
        }
        return j.finLista().finObjeto().toString();
    }

    private String ordenar(int algoritmo, int criterio, int cantidad) {
        boolean asignaturas = criterio == CriteriosOrden.OPCION_CODIGO_ASIGNATURA;
        SistemaSmartETL.ResultadoOrden<?> r = asignaturas ? sistema.ordenarAsignaturas(algoritmo)
                : sistema.ordenarDatos(algoritmo, criterio);
        if (r.error != null) {
            return new JsonSalida().objeto().campo("ok", false).campo("error", r.error.trim()).finObjeto().toString();
        }
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).campo("tipo", asignaturas ? "asignaturas" : "estudiantes");
        j.objeto("estadisticas").campo("algoritmo", r.estadisticas.algoritmo).campo("elementos", r.estadisticas.elementos)
                .campo("comparaciones", r.estadisticas.comparaciones).campo("movimientos", r.estadisticas.movimientos)
                .campo("ms", r.estadisticas.milisegundos).finObjeto();
        j.lista("filas");
        for (int i = 0; i < r.datos.tamanio() && i < Math.min(cantidad, 50); i++) {
            Object fila = r.datos.obtener(i);
            if (fila instanceof Asignatura a) {
                j.objeto().campo("codigo", a.getCodigo()).campo("nombre", a.getNombre())
                        .campo("nivel", a.getNivel()).campo("creditos", a.getCreditos()).finObjeto();
            } else {
                filaEstudiante(j, (Estudiante) fila);
            }
        }
        return j.finLista().finObjeto().toString();
    }

    // ------------------------------------------------------------------
    // Arbol
    // ------------------------------------------------------------------

    private String arbol(int niveles, String claveCamino) {
        ArbolBST<String, Estudiante> arbol = sistema.getArbol();
        if (arbol == null) {
            return sinEtl();
        }
        int max = Math.max(1, Math.min(niveles, 6));
        ListaEnlazada<String> camino = claveCamino.isEmpty() ? new ListaEnlazada<>() : arbol.caminoDeBusqueda(claveCamino);
        JsonSalida j = new JsonSalida().objeto().campo("ok", true);
        j.campo("nodos", arbol.contarNodos()).campo("hojas", arbol.contarHojas()).campo("altura", arbol.altura())
                .campo("alturaMinima", arbol.alturaMinimaPosible()).campo("niveles", max)
                .campo("cortado", arbol.altura() > max);
        StringBuilder raiz = new StringBuilder();
        if (arbol.getRaiz() != null) {
            nodoJson(arbol.getRaiz(), 1, max, camino, raiz);
        } else {
            raiz.append("null");
        }
        j.crudo("raiz", raiz.toString());
        return j.finObjeto().toString();
    }

    /** Recursion acotada: como mucho 6 niveles, aunque el arbol real tenga muchos mas. */
    private static void nodoJson(NodoArbol<String, Estudiante> nodo, int nivel, int max,
                                 ListaEnlazada<String> camino, StringBuilder salida) {
        Estudiante e = nodo.getValor();
        salida.append("{\"k\":").append(JsonSalida.cadena(nodo.getClave()))
                .append(",\"nombre\":").append(JsonSalida.cadena(e.getNombres() + " " + e.getApellidos()))
                .append(",\"enCamino\":").append(camino.contiene(nodo.getClave()));
        boolean hayHijoOculto = nivel >= max && (nodo.getIzquierdo() != null || nodo.getDerecho() != null);
        salida.append(",\"masAbajo\":").append(hayHijoOculto);
        if (nivel < max) {
            salida.append(",\"l\":");
            if (nodo.getIzquierdo() != null) {
                nodoJson(nodo.getIzquierdo(), nivel + 1, max, camino, salida);
            } else {
                salida.append("null");
            }
            salida.append(",\"r\":");
            if (nodo.getDerecho() != null) {
                nodoJson(nodo.getDerecho(), nivel + 1, max, camino, salida);
            } else {
                salida.append("null");
            }
        }
        salida.append('}');
    }

    private String recorridoArbol(int tipo, int cantidad) {
        ArbolBST<String, Estudiante> arbol = sistema.getArbol();
        if (arbol == null) {
            return sinEtl();
        }
        ListaEnlazada<Estudiante> lista = switch (tipo) {
            case 2 -> arbol.preOrden();
            case 3 -> arbol.postOrden();
            default -> arbol.inOrden();
        };
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).campo("total", lista.tamanio());
        j.campo("nombre", tipo == 2 ? "PreOrden (raiz, izquierdo, derecho)"
                : tipo == 3 ? "PostOrden (izquierdo, derecho, raiz)" : "InOrden (izquierdo, raiz, derecho)");
        j.lista("ids");
        int n = 0;
        for (Nodo<Estudiante> x = lista.getCabeza(); x != null && n < Math.min(cantidad, 100); x = x.siguiente, n++) {
            j.valor(x.dato.getId());
        }
        return j.finLista().finObjeto().toString();
    }

    // ------------------------------------------------------------------
    // Grafo
    // ------------------------------------------------------------------

    private String grafo(boolean deCiclo) {
        Grafo<String> g = deCiclo ? sistema.grafoDePruebaConCiclo() : sistema.getGrafo();
        if (g == null) {
            return sinEtl();
        }
        ListaEnlazada<String> ciclo = deCiclo ? DFS.detectarCiclo(g) : sistema.detectarCiclo();
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).campo("prueba", deCiclo);
        j.lista("vertices");
        for (Nodo<Vertice<String>> v = g.getVertices().getCabeza(); v != null; v = v.siguiente) {
            Asignatura a = buscarAsignatura(v.dato.getDato());
            j.objeto().campo("id", v.dato.getDato()).campo("nombre", a != null ? a.getNombre() : "")
                    .campo("nivel", a != null ? a.getNivel() : 0).campo("creditos", a != null ? a.getCreditos() : 0)
                    .finObjeto();
        }
        j.finLista();
        j.lista("aristas");
        for (Nodo<Vertice<String>> v = g.getVertices().getCabeza(); v != null; v = v.siguiente) {
            for (Nodo<Vertice<String>> a = v.dato.getAdyacentes().getCabeza(); a != null; a = a.siguiente) {
                j.objeto().campo("de", v.dato.getDato()).campo("a", a.dato.getDato()).finObjeto();
            }
        }
        j.finLista();
        j.lista("ciclo");
        for (Nodo<String> n = ciclo.getCabeza(); n != null; n = n.siguiente) {
            j.valor(n.dato);
        }
        return j.finLista().finObjeto().toString();
    }

    /** Datos de la asignatura para mostrar en el grafo; null si todavia no hay ETL (grafo de prueba). */
    private Asignatura buscarAsignatura(String codigo) {
        if (!sistema.etlListo()) {
            return null;
        }
        for (Nodo<Asignatura> n = sistema.getTransformacion().getAsignaturas().getCabeza(); n != null; n = n.siguiente) {
            if (n.dato.getCodigo().equals(codigo)) {
                return n.dato;
            }
        }
        return null;
    }

    private String recorridoGrafo(String algoritmo, String origen) {
        Grafo<String> g = sistema.getGrafo();
        if (g == null) {
            return sinEtl();
        }
        String codigo = origen.trim().toUpperCase();
        if (g.buscarVertice(codigo) == null) {
            return resultado(false, "No existe la asignatura " + codigo + ".");
        }
        boolean dfs = algoritmo.trim().equalsIgnoreCase("dfs");
        ResultadoRecorrido<String> r = dfs ? sistema.dfs(codigo) : sistema.bfs(codigo);
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).campo("algoritmo", dfs ? "DFS (Pila)" : "BFS (Cola)")
                .campo("origen", codigo).campo("texto", r.ordenComoTexto());
        j.lista("orden");
        for (Nodo<String> n = r.getOrden().getCabeza(); n != null; n = n.siguiente) {
            j.valor(n.dato);
        }
        j.finLista();
        j.lista("traza");
        for (Nodo<String> n = r.getTraza().getCabeza(); n != null; n = n.siguiente) {
            j.valor(n.dato);
        }
        return j.finLista().finObjeto().toString();
    }

    private String ruta(String origen, String destino) {
        Grafo<String> g = sistema.getGrafo();
        if (g == null) {
            return sinEtl();
        }
        String o = origen.trim().toUpperCase();
        String d = destino.trim().toUpperCase();
        if (g.buscarVertice(o) == null || g.buscarVertice(d) == null) {
            return resultado(false, "Revise los codigos: " + o + " y " + d + " deben existir.");
        }
        ListaEnlazada<String> camino = BFS.ruta(g, o, d);
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).campo("existe", !camino.estaVacia());
        j.campo("texto", sistema.ruta(o, d).trim());
        j.lista("camino");
        for (Nodo<String> n = camino.getCabeza(); n != null; n = n.siguiente) {
            j.valor(n.dato);
        }
        return j.finLista().finObjeto().toString();
    }

    // ------------------------------------------------------------------
    // IA y diagramas
    // ------------------------------------------------------------------

    private String ia(String tipo) {
        if (!sistema.etlListo()) {
            return sinEtl();
        }
        AnalizadorIA.Respuesta r = switch (tipo) {
            case "grafo" -> AnalizadorIA.explicarGrafo(sistema.getGrafo(), sistema.detectarCiclo());
            case "errores" -> AnalizadorIA.analizarErrores(sistema.getTransformacion());
            default -> AnalizadorIA.explicarArbol(sistema.getArbol());
        };
        return new JsonSalida().objeto().campo("ok", true).campo("texto", r.texto).campo("origen", r.origen)
                .campo("api", r.vieneDeApi()).finObjeto().toString();
    }

    private void prepararDiagramas() {
        if (diagramas != null) {
            return;
        }
        diagramas = DiagramasProyecto.generar(sistema);
        imagenesDiagramas = new ListaSecuencial<>();
        for (int i = 0; i < diagramas.tamanio(); i++) {
            imagenesDiagramas.insertar(RenderMermaid.dibujarBloques(diagramas.obtener(i).getMermaid()));
        }
    }

    private String listaDiagramas() {
        if (!sistema.etlListo()) {
            return sinEtl();
        }
        prepararDiagramas();
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).lista("diagramas");
        for (int i = 0; i < diagramas.tamanio(); i++) {
            Diagrama d = diagramas.obtener(i);
            j.objeto().campo("nombre", d.getNombreArchivo()).campo("titulo", d.getTitulo())
                    .campo("descripcion", d.getDescripcion())
                    .campo("dinamico", d.esDinamico()).campo("bloques", imagenesDiagramas.obtener(i).tamanio())
                    .finObjeto();
        }
        return j.finLista().finObjeto().toString();
    }

    private void diagrama(HttpExchange ex, String nombre, int bloque) throws IOException {
        if (!sistema.etlListo()) {
            json(ex, 409, sinEtl());
            return;
        }
        prepararDiagramas();
        for (int i = 0; i < diagramas.tamanio(); i++) {
            if (diagramas.obtener(i).getNombreArchivo().equals(nombre)) {
                ListaSecuencial<BufferedImage> imagenes = imagenesDiagramas.obtener(i);
                if (bloque < 0 || bloque >= imagenes.tamanio()) {
                    break;
                }
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                ImageIO.write(imagenes.obtener(bloque), "png", bytes);
                enviar(ex, 200, "image/png", bytes.toByteArray());
                return;
            }
        }
        json(ex, 404, resultado(false, "No existe ese diagrama"));
    }

    // ------------------------------------------------------------------
    // PDF y archivos
    // ------------------------------------------------------------------

    private void pdf(HttpExchange ex, boolean post) throws IOException {
        if (post) {
            try {
                long inicio = System.currentTimeMillis();
                Path ruta = ReportePdf.generar(sistema);
                invalidarDiagramas();
                json(ex, 200, new JsonSalida().objeto().campo("ok", true).campo("ruta", ruta.toString().replace('\\', '/'))
                        .campo("bytes", Files.size(ruta)).campo("ms", System.currentTimeMillis() - inicio)
                        .campo("absoluta", ruta.toAbsolutePath().toString()).finObjeto().toString());
            } catch (IOException e) {
                json(ex, 500, resultado(false, "No se pudo crear el PDF: " + e.getMessage()));
            }
            return;
        }
        if (!Files.exists(ReportePdf.RUTA)) {
            json(ex, 404, resultado(false, "Todavia no se genero el PDF."));
            return;
        }
        ex.getResponseHeaders().set("Content-Disposition", "inline; filename=\"reporte_completo.pdf\"");
        enviar(ex, 200, "application/pdf", Files.readAllBytes(ReportePdf.RUTA));
    }

    private String archivosDeSalida() throws IOException {
        JsonSalida j = new JsonSalida().objeto().campo("ok", true).lista("archivos");
        Path carpeta = Path.of("output");
        if (Files.isDirectory(carpeta)) {
            try (var flujo = Files.walk(carpeta, 2)) {
                for (Path p : (Iterable<Path>) flujo.filter(Files::isRegularFile).sorted()::iterator) {
                    j.objeto().campo("ruta", p.toString().replace('\\', '/')).campo("bytes", Files.size(p)).finObjeto();
                }
            }
        }
        return j.finLista().finObjeto().toString();
    }

    private String abrirCarpeta() {
        Path carpeta = Path.of("output").toAbsolutePath();
        try {
            Files.createDirectories(carpeta);
            if (java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.OPEN)) {
                java.awt.Desktop.getDesktop().open(carpeta.toFile());
                return resultado(true, "Carpeta abierta: " + carpeta);
            }
        } catch (IOException | RuntimeException e) {
            return resultado(false, "No se pudo abrir la carpeta: " + e.getMessage());
        }
        return resultado(false, "Este equipo no permite abrir carpetas desde el programa. Esta en: " + carpeta);
    }
}
