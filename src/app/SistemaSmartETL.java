package app;

import algoritmos.BFS;
import algoritmos.Busqueda;
import algoritmos.ComparacionAlgoritmos;
import algoritmos.ConstructorEstructuras;
import algoritmos.CriteriosOrden;
import algoritmos.DFS;
import algoritmos.Ordenamiento;
import algoritmos.ResultadoBusqueda;
import algoritmos.ResultadoRecorrido;
import estructuras.ArbolBST;
import estructuras.Cola;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.ListaSecuencial;
import estructuras.Nodo;
import etl.Extract;
import etl.Load;
import etl.Transform;
import ia.GeneradorFlujograma;
import model.Asignatura;
import model.Estudiante;

import java.io.IOException;

import java.util.Comparator;

/**
 * Fachada del sistema: guarda el estado (colas, listas, arbol, grafo) y ofrece
 * cada operacion del menu. La usan tanto el menu de consola como la interfaz
 * grafica, asi la logica esta en un solo lugar.
 */
public class SistemaSmartETL {

    public static final String CARPETA_BASE = "data";
    public static final String CARPETA_MASIVA = "data/masivo";
    public static final String RUTA_CICLO = "data/pruebas/prerrequisitos_con_ciclo.csv";

    /** Con mas elementos que este limite no se usan los ordenamientos O(n^2). */
    public static final int LIMITE_CUADRATICO = 20000;

    /** Cantidad maxima de filas que se imprimen en consola. */
    public static final int MAX_FILAS = 40;

    /** Carpeta de donde se leen los 4 CSV (data o data/masivo). */
    private String carpetaDatos = CARPETA_BASE;

    /** Copia ordenada por ID para la busqueda binaria; se arma una vez y se reutiliza. */
    private ListaSecuencial<Estudiante> ordenadaPorId;

    // Colas de la fase Extract (se vacian al transformar)
    private Cola<String[]> colaEstudiantes;
    private Cola<String[]> colaAsignaturas;
    private Cola<String[]> colaMatriculas;
    private Cola<String[]> colaPrerrequisitos;

    private Transform transformacion;
    private ArbolBST<String, Estudiante> arbol;
    private Grafo<String> grafo;
    private ResultadoRecorrido<String> ultimoBfs;
    private ResultadoRecorrido<String> ultimoDfs;

    // ------------------------------------------------------------------
    // ETL
    // ------------------------------------------------------------------

    /** EXTRACT: lee los 4 archivos y deja cada uno en su cola. */
    public String extraer() {
        colaEstudiantes = Extract.leerCSV(carpetaDatos + "/estudiantes.csv");
        colaAsignaturas = Extract.leerCSV(carpetaDatos + "/asignaturas.csv");
        colaMatriculas = Extract.leerCSV(carpetaDatos + "/matriculas.csv");
        colaPrerrequisitos = Extract.leerCSV(carpetaDatos + "/prerrequisitos.csv");
        ordenadaPorId = null;
        transformacion = null;
        arbol = null;
        grafo = null;
        ultimoBfs = null;
        ultimoDfs = null;
        return "Datos de " + carpetaDatos + "/\nRegistros encolados:\n"
                + "  estudiantes.csv:    " + colaEstudiantes.tamanio() + "\n"
                + "  asignaturas.csv:    " + colaAsignaturas.tamanio() + "\n"
                + "  matriculas.csv:     " + colaMatriculas.tamanio() + "\n"
                + "  prerrequisitos.csv: " + colaPrerrequisitos.tamanio() + "\n";
    }

    public boolean hayDatosExtraidos() {
        return colaEstudiantes != null && !colaEstudiantes.estaVacia();
    }

    /** Contenido de la cola de estudiantes, del frente al final. */
    public String colaDeExtraccion() {
        if (colaEstudiantes == null) {
            return "Primero extraiga los datos (opcion 1).\n";
        }
        if (colaEstudiantes.estaVacia()) {
            return "La cola esta vacia: los registros ya fueron desencolados por Transform.\n";
        }
        StringBuilder texto = new StringBuilder("Cola de estudiantes (" + colaEstudiantes.tamanio()
                + " registros) - FRENTE primero:\n");
        // Recorre la cola sin perder datos: desencola y vuelve a encolar cada registro
        int total = colaEstudiantes.tamanio();
        for (int i = 0; i < total; i++) {
            String[] registro = colaEstudiantes.desencolar();
            if (i < MAX_FILAS || i == total - 1) {
                texto.append(i == 0 ? "  frente -> " : "            ").append(String.join(",", registro))
                        .append(i == total - 1 ? "  <- final" : "").append('\n');
            } else if (i == MAX_FILAS) {
                texto.append("            ... (").append(total - MAX_FILAS - 1).append(" registros mas)\n");
            }
            colaEstudiantes.encolar(registro);
        }
        return texto.toString();
    }

    /**
     * Muestra como queda la cola de estudiantes justo despues de Extract, leyendo el archivo
     * en una cola aparte: no modifica el estado del sistema ni borra un ETL ya ejecutado.
     */
    public String vistaPreviaCola() {
        Cola<String[]> guardada = colaEstudiantes;
        colaEstudiantes = Extract.leerCSV(carpetaDatos + "/estudiantes.csv");
        String texto = colaDeExtraccion();
        colaEstudiantes = guardada;
        return texto;
    }

    /** TRANSFORM: desencola, valida y separa en listas y pila. Asignaturas antes que sus referencias. */
    public String transformar() {
        if (colaEstudiantes == null || (transformacion != null && colaEstudiantes.estaVacia())) {
            extraer();
        }
        transformacion = new Transform();
        transformacion.estudiantes(colaEstudiantes);
        transformacion.asignaturas(colaAsignaturas);
        transformacion.matriculas(colaMatriculas);
        transformacion.prerequisitos(colaPrerrequisitos);
        arbol = null;
        grafo = null;
        ultimoBfs = null;
        ultimoDfs = null;
        return transformacion.resumen();
    }

    /** Ejecuta Extract + Transform + Load de una vez (lo usa la interfaz grafica). */
    public String ejecutarEtlCompleto() {
        extraer();
        String resumen = transformar();
        return resumen + "\n" + cargar();
    }

    /** LOAD: escribe los CSV limpios, errores_etl.txt, reporte_etl.txt y los diagramas de la carga. */
    public String cargar() {
        if (!etlListo()) {
            return mensajeSinEtl();
        }
        if (!Load.cargarTodo(transformacion)) {
            return "No se pudieron escribir los archivos de salida.\n";
        }
        // La guia pide que la carga deje tambien los diagramas principales en output/diagramas
        try {
            Grafo<String> g = getGrafo();
            String inicio = g.estaVacio() ? "" : g.getVertices().getCabeza().dato.getDato();
            GeneradorFlujograma.etl(transformacion).guardar();
            GeneradorFlujograma.bst(getArbol(), null).guardar();
            GeneradorFlujograma.bfs(BFS.recorrer(g, inicio)).guardar();
            GeneradorFlujograma.dfs(DFS.recorrer(g, inicio)).guardar();
        } catch (IOException e) {
            return "Se guardaron los datos, pero no los diagramas: " + e.getMessage() + "\n";
        }
        return "Archivos generados en output/: estudiantes_limpios.csv, asignaturas_limpias.csv,\n"
                + "matriculas_limpias.csv, prerrequisitos_limpios.csv, errores_etl.txt, reporte_etl.txt\n"
                + "y diagramas/etl.md, bst.md, bfs.md y dfs.md\n";
    }

    public boolean etlListo() {
        return transformacion != null;
    }

    public String mensajeSinEtl() {
        return "Primero transforme los datos (opcion 3).\n";
    }

    // ------------------------------------------------------------------
    // Listas, busqueda y ordenamiento
    // ------------------------------------------------------------------

    /** Muestra la lista enlazada con sus enlaces: cabeza -> ... -> null. */
    public String listaEnlazada() {
        if (!etlListo()) {
            return mensajeSinEtl();
        }
        StringBuilder texto = new StringBuilder("cabeza -> ");
        int mostrados = 0;
        for (Nodo<Estudiante> n = transformacion.getEstudiantes().getCabeza(); n != null; n = n.siguiente) {
            if (mostrados++ == MAX_FILAS) {
                texto.append("... -> ");
                break;
            }
            texto.append("[").append(n.dato.getId()).append("] -> ");
        }
        return texto.append("null\nTotal de nodos: ").append(transformacion.getEstudiantes().tamanio()).append('\n').toString();
    }

    /** Cuantas comparaciones hizo cada metodo de busqueda para el mismo ID. */
    public static class ComparacionBusqueda {
        public Estudiante encontrado;
        public int secuencial;
        public int binaria;
        public int arbol;
        public ListaEnlazada<String> camino = new ListaEnlazada<>();
    }

    /** Busca el ID con los tres metodos (lista enlazada, lista ordenada y BST); null si no hay ETL. */
    public ComparacionBusqueda compararBusqueda(String id) {
        if (!etlListo()) {
            return null;
        }
        ListaEnlazada<Estudiante> lista = transformacion.getEstudiantes();
        ResultadoBusqueda<Estudiante> secuencial = Busqueda.secuencial(lista, id, Estudiante::getId);

        if (ordenadaPorId == null || ordenadaPorId.tamanio() != lista.tamanio()) {
            ordenadaPorId = lista.aListaSecuencial();
            Ordenamiento.mezcla(ordenadaPorId, CriteriosOrden.POR_ID);
        }
        ResultadoBusqueda<Estudiante> binaria = Busqueda.binaria(ordenadaPorId, id, Estudiante::getId);

        ArbolBST<String, Estudiante> indice = getArbol();
        ComparacionBusqueda r = new ComparacionBusqueda();
        r.encontrado = indice.buscar(id);
        r.arbol = indice.getUltimasComparaciones();
        r.camino = indice.caminoDeBusqueda(id);
        r.secuencial = secuencial.getComparaciones();
        r.binaria = binaria.getComparaciones();
        return r;
    }

    /** Compara busqueda secuencial, binaria y por BST para el mismo ID. */
    public String buscar(String id) {
        ComparacionBusqueda r = compararBusqueda(id);
        if (r == null) {
            return mensajeSinEtl();
        }
        StringBuilder texto = new StringBuilder();
        texto.append(r.encontrado != null
                ? "Encontrado: " + r.encontrado + "\n"
                : "No existe un estudiante valido con ID " + id + "\n");
        texto.append("Comparaciones necesarias:\n");
        texto.append("  Secuencial en la lista enlazada: ").append(r.secuencial).append('\n');
        texto.append("  Binaria en la lista ordenada:    ").append(r.binaria).append('\n');
        texto.append("  En el arbol BST:                 ").append(r.arbol)
                .append(r.encontrado != null ? "  (camino: " + unir(r.camino, " -> ") + ")" : "  (no encontrado)")
                .append('\n');
        return texto.toString();
    }

    /** Copia ordenada con sus estadisticas; si no se puede, deja el motivo en error. */
    public static class ResultadoOrden<T> {
        public String error;
        public ListaSecuencial<T> datos;
        public Ordenamiento.Estadisticas estadisticas;
    }

    /** Ordena una copia de los estudiantes (criterio 1 a 3). */
    public ResultadoOrden<Estudiante> ordenarDatos(int algoritmo, int criterio) {
        ResultadoOrden<Estudiante> r = new ResultadoOrden<>();
        if (!etlListo()) {
            r.error = mensajeSinEtl();
        } else {
            r.error = validarOrden(algoritmo, criterio >= 1 && criterio <= 3, transformacion.getEstudiantes().tamanio());
        }
        if (r.error == null) {
            ordenarCopia(r, transformacion.getEstudiantes(), algoritmo, CriteriosOrden.segunOpcion(criterio));
        }
        return r;
    }

    /** Ordena una copia de las asignaturas por codigo (criterio 4). */
    public ResultadoOrden<Asignatura> ordenarAsignaturas(int algoritmo) {
        ResultadoOrden<Asignatura> r = new ResultadoOrden<>();
        if (!etlListo()) {
            r.error = mensajeSinEtl();
        } else {
            r.error = validarOrden(algoritmo, true, transformacion.getAsignaturas().tamanio());
        }
        if (r.error == null) {
            ordenarCopia(r, transformacion.getAsignaturas(), algoritmo, CriteriosOrden.POR_CODIGO_ASIGNATURA);
        }
        return r;
    }

    /** Devuelve el motivo por el que no se puede ordenar, o null si se puede. */
    private static String validarOrden(int algoritmo, boolean criterioValido, int cantidad) {
        if (algoritmo < 1 || algoritmo > 4 || !criterioValido) {
            return "Opcion no valida: el algoritmo va de 1 a 4 y el criterio de 1 a 4.\n";
        }
        if (algoritmo <= 3 && cantidad > LIMITE_CUADRATICO) {
            return "Hay " + cantidad + " registros. Bubble, Insertion y Selection son O(n^2) y tardarian\n"
                    + "varios minutos; use Merge Sort (opcion 4), que es O(n log n).\n";
        }
        return null;
    }

    /** Copia la lista enlazada a una secuencial y aplica el algoritmo elegido. */
    private static <T> void ordenarCopia(ResultadoOrden<T> r, ListaEnlazada<T> origen, int algoritmo,
                                         Comparator<T> comparador) {
        r.datos = origen.aListaSecuencial();
        r.estadisticas = switch (algoritmo) {
            case 2 -> Ordenamiento.insercion(r.datos, comparador);
            case 3 -> Ordenamiento.seleccion(r.datos, comparador);
            case 4 -> Ordenamiento.mezcla(r.datos, comparador);
            default -> Ordenamiento.burbuja(r.datos, comparador);
        };
    }

    /** Ordena una copia de los estudiantes (o de las asignaturas con el criterio 4). */
    public String ordenar(int algoritmo, int criterio) {
        ResultadoOrden<?> r = criterio == CriteriosOrden.OPCION_CODIGO_ASIGNATURA
                ? ordenarAsignaturas(algoritmo) : ordenarDatos(algoritmo, criterio);
        if (r.error != null) {
            return r.error;
        }
        ListaSecuencial<?> copia = r.datos;
        StringBuilder texto = new StringBuilder("Ordenado por " + CriteriosOrden.nombre(criterio) + ":\n");
        for (int i = 0; i < copia.tamanio() && i < MAX_FILAS; i++) {
            texto.append(String.format("%3d. %s%n", i + 1, copia.obtener(i)));
        }
        if (copia.tamanio() > MAX_FILAS) {
            texto.append("     ... (").append(copia.tamanio() - MAX_FILAS).append(" mas)\n");
        }
        return texto.append(r.estadisticas).append('\n').toString();
    }

    /** Tabla comparativa con 100, 1000 y 5000 registros. */
    public String compararAlgoritmos() {
        return ComparacionAlgoritmos.ejecutar();
    }

    // ------------------------------------------------------------------
    // Arbol BST
    // ------------------------------------------------------------------

    public String construirBST() {
        if (!etlListo()) {
            return mensajeSinEtl();
        }
        arbol = ConstructorEstructuras.construirBST(transformacion.getEstudiantes());
        return "BST construido con " + arbol.contarNodos() + " estudiantes (clave: ID). Altura: "
                + arbol.altura() + "\n";
    }

    /** Devuelve el arbol; si no existe y hay datos, lo construye. */
    public ArbolBST<String, Estudiante> getArbol() {
        if (arbol == null && etlListo()) {
            arbol = ConstructorEstructuras.construirBST(transformacion.getEstudiantes());
        }
        return arbol;
    }

    /**
     * Inserta un estudiante nuevo pasando por las mismas validaciones de Transform:
     * se encola el registro y se transforma, como si viniera del archivo.
     */
    public String insertarEstudiante(String[] campos) {
        if (!etlListo()) {
            return mensajeSinEtl();
        }
        if (campos.length >= 1 && Busqueda.secuencial(transformacion.getEstudiantes(), campos[0].trim(),
                Estudiante::getId).fueEncontrado()) {
            return "Rechazado: ya existe un estudiante con ID " + campos[0].trim() + "\n";
        }
        Transform validador = new Transform();
        Cola<String[]> cola = new Cola<>();
        cola.encolar(campos);
        validador.estudiantes(cola);
        if (validador.getEstudiantes().estaVacia()) {
            return "Rechazado: " + validador.getErrores().cima().getMotivo() + " (" + validador.getErrores().cima().getDetalle() + ")\n";
        }
        Estudiante nuevo = validador.getEstudiantes().obtener(0);
        transformacion.agregarEstudianteValidado(nuevo);
        ordenadaPorId = null;
        getArbol().insertar(nuevo.getId(), nuevo);
        return "Insertado en la lista y en el BST: " + nuevo + "\nCamino en el arbol: "
                + unir(arbol.caminoDeBusqueda(nuevo.getId()), " -> ") + "\n";
    }

    public String buscarEnArbol(String id) {
        if (getArbol() == null) {
            return mensajeSinEtl();
        }
        Estudiante encontrado = arbol.buscar(id);
        return (encontrado != null ? "Encontrado: " + encontrado : "No existe el ID " + id + " en el arbol")
                + "\nComparaciones: " + arbol.getUltimasComparaciones()
                + "\nCamino recorrido: " + unir(arbol.caminoDeBusqueda(id), " -> ") + "\n";
    }

    public String eliminarDelArbol(String id) {
        if (getArbol() == null) {
            return mensajeSinEtl();
        }
        Estudiante estudiante = arbol.buscar(id);
        if (estudiante == null || !arbol.eliminar(id)) {
            return "No existe el ID " + id + " en el arbol\n";
        }
        int matriculas = transformacion.quitarEstudiante(estudiante);
        ordenadaPorId = null;
        return "Eliminado " + id + " del arbol BST y de la lista de estudiantes"
                + (matriculas == 1 ? " (y su matricula)" : matriculas > 1 ? " (y sus " + matriculas + " matriculas)" : "")
                + ". Nodos restantes: " + arbol.contarNodos() + "\n";
    }

    public String recorrido(int tipo) {
        if (getArbol() == null) {
            return mensajeSinEtl();
        }
        ListaEnlazada<Estudiante> resultado = switch (tipo) {
            case 2 -> arbol.preOrden();
            case 3 -> arbol.postOrden();
            default -> arbol.inOrden();
        };
        String nombre = tipo == 2 ? "PreOrden (raiz, izq, der)" : tipo == 3 ? "PostOrden (izq, der, raiz)"
                : "InOrden (izq, raiz, der)";
        StringBuilder texto = new StringBuilder(nombre + " (" + resultado.tamanio() + " nodos):\n");
        int mostrados = 0;
        for (Nodo<Estudiante> n = resultado.getCabeza(); n != null && mostrados < MAX_FILAS; n = n.siguiente) {
            texto.append("  ").append(n.dato).append('\n');
            mostrados++;
        }
        if (resultado.tamanio() > MAX_FILAS) {
            texto.append("  ... (").append(resultado.tamanio() - MAX_FILAS).append(" mas)\n");
        }
        return texto.toString();
    }

    public String alturaYNodos() {
        if (getArbol() == null) {
            return mensajeSinEtl();
        }
        return "Nodos: " + arbol.contarNodos() + " | Hojas: " + arbol.contarHojas()
                + " | Altura: " + arbol.altura() + " | Altura minima posible: " + arbol.alturaMinimaPosible()
                + "\n\nArbol (raiz a la izquierda, hijos derechos arriba):\n" + arbol.dibujar();
    }

    // ------------------------------------------------------------------
    // Grafo
    // ------------------------------------------------------------------

    public String construirGrafo() {
        if (!etlListo()) {
            return mensajeSinEtl();
        }
        grafo = ConstructorEstructuras.construirGrafo(transformacion.getAsignaturas(), transformacion.getPrerequisitos());
        return "Grafo construido: " + grafo.cantidadVertices() + " asignaturas y "
                + grafo.cantidadAristas() + " prerrequisitos\n";
    }

    public Grafo<String> getGrafo() {
        if (grafo == null && etlListo()) {
            construirGrafo();
        }
        return grafo;
    }

    public String conexiones(String codigo) {
        if (getGrafo() == null) {
            return mensajeSinEtl();
        }
        StringBuilder texto = new StringBuilder("Lista de adyacencia (A -> B: A es prerrequisito de B):\n");
        texto.append(grafo.conexiones());
        ListaEnlazada<String> orden = DFS.ordenTopologico(grafo);
        texto.append(orden.estaVacia()
                ? "\nNo hay un orden valido para cursar: existe una dependencia circular.\n"
                : "\nOrden valido para cursar: " + unir(orden, " -> ") + "\n");
        if (codigo != null && !codigo.isBlank()) {
            String c = codigo.trim().toUpperCase();
            if (grafo.buscarVertice(c) == null) {
                texto.append("\nNo existe la asignatura ").append(c).append('\n');
            } else {
                texto.append("\n").append(c).append(":\n");
                texto.append("  Prerrequisitos directos:        ").append(unir(grafo.predecesores(c), ", ")).append('\n');
                texto.append("  Dependientes directos:          ").append(unir(grafo.sucesores(c), ", ")).append('\n');
                texto.append("  Dependientes directos/indirectos: ").append(unir(BFS.alcanzables(grafo, c), ", ")).append('\n');
            }
        }
        return texto.toString();
    }

    public ResultadoRecorrido<String> bfs(String origen) {
        if (getGrafo() == null) {
            return null;
        }
        ultimoBfs = BFS.recorrer(grafo, origen.trim().toUpperCase());
        return ultimoBfs;
    }

    public ResultadoRecorrido<String> dfs(String origen) {
        if (getGrafo() == null) {
            return null;
        }
        ultimoDfs = DFS.recorrer(grafo, origen.trim().toUpperCase());
        return ultimoDfs;
    }

    public String ruta(String origen, String destino) {
        if (getGrafo() == null) {
            return mensajeSinEtl();
        }
        String o = origen.trim().toUpperCase();
        String d = destino.trim().toUpperCase();
        ListaEnlazada<String> camino = BFS.ruta(grafo, o, d);
        if (camino.estaVacia()) {
            return "No existe ruta de " + o + " a " + d + "\n";
        }
        //AQUI SE COMPARAN LAS DOS RUTAS: BFS da la mas corta, DFS la primera que encuentra
        ListaEnlazada<String> caminoDfs = DFS.ruta(grafo, o, d);
        return "Ruta encontrada con BFS (" + (camino.tamanio() - 1) + " aristas): " + unir(camino, " -> ") + "\n"
                + "Ruta encontrada con DFS (" + (caminoDfs.tamanio() - 1) + " aristas): " + unir(caminoDfs, " -> ") + "\n";
    }

    public ListaEnlazada<String> detectarCiclo() {
        return getGrafo() == null ? new ListaEnlazada<>() : DFS.detectarCiclo(grafo);
    }

    /** Arma un grafo de prueba con el archivo que contiene una dependencia circular. */
    public Grafo<String> grafoDePruebaConCiclo() {
        Transform prueba = new Transform();
        prueba.asignaturas(Extract.leerCSV(CARPETA_BASE + "/asignaturas.csv"));
        prueba.prerequisitos(Extract.leerCSV(RUTA_CICLO));
        return ConstructorEstructuras.construirGrafo(prueba.getAsignaturas(), prueba.getPrerequisitos());
    }

    // ------------------------------------------------------------------
    // Seleccion del dataset
    // ------------------------------------------------------------------

    /** Cambia la carpeta de datos; si es la masiva y no existe, la genera. */
    public String usarDataset(boolean masivo, int cantidad) {
        if (masivo) {
            try {
                if (!java.nio.file.Files.exists(java.nio.file.Path.of(CARPETA_MASIVA, "estudiantes.csv"))) {
                    herramientas.GeneradorDataset.generar(cantidad, CARPETA_MASIVA, 2026);
                }
            } catch (IOException e) {
                return "No se pudo generar el dataset masivo: " + e.getMessage() + "\n";
            }
        }
        carpetaDatos = masivo ? CARPETA_MASIVA : CARPETA_BASE;
        colaEstudiantes = null;
        transformacion = null;
        arbol = null;
        grafo = null;
        ordenadaPorId = null;
        return "Dataset activo: " + carpetaDatos + "/ (ejecute de nuevo el ETL)\n";
    }

    /** Vuelve a generar el dataset masivo con la cantidad indicada. */
    public String regenerarMasivo(int cantidad) {
        try {
            herramientas.GeneradorDataset.generar(cantidad, CARPETA_MASIVA, 2026);
        } catch (IOException e) {
            return "No se pudo generar el dataset masivo: " + e.getMessage() + "\n";
        }
        return usarDataset(true, cantidad).replace("Dataset activo", cantidad + " estudiantes generados. Dataset activo");
    }

    public String getCarpetaDatos() {
        return carpetaDatos;
    }

    public ResultadoRecorrido<String> getUltimoBfs() {
        return ultimoBfs;
    }

    public ResultadoRecorrido<String> getUltimoDfs() {
        return ultimoDfs;
    }

    public Transform getTransformacion() {
        return transformacion;
    }

    public static <T> String unir(ListaEnlazada<T> lista, String separador) {
        StringBuilder sb = new StringBuilder();
        for (Nodo<T> n = lista.getCabeza(); n != null; n = n.siguiente) {
            sb.append(sb.length() == 0 ? "" : separador).append(n.dato);
        }
        return sb.length() == 0 ? "(ninguno)" : sb.toString();
    }
}
