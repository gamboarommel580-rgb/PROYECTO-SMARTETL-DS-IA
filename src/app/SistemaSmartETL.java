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
import model.Estudiante;

import java.io.IOException;

import java.util.Comparator;

/**
 * Fachada del sistema: guarda el estado (colas, listas, arbol, grafo) y ofrece
 * cada operacion del menu. La usan tanto el menu de consola como la interfaz
 * grafica, asi la logica esta en un solo lugar.
 */
public class SistemaSmartETL {

    public static final String RUTA_ESTUDIANTES = "data/estudiantes.csv";
    public static final String RUTA_ASIGNATURAS = "data/asignaturas.csv";
    public static final String RUTA_MATRICULAS = "data/matriculas.csv";
    public static final String RUTA_PRERREQUISITOS = "data/prerrequisitos.csv";
    public static final String RUTA_CICLO = "data/pruebas/prerrequisitos_con_ciclo.csv";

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
        colaEstudiantes = Extract.leerCSV(RUTA_ESTUDIANTES);
        colaAsignaturas = Extract.leerCSV(RUTA_ASIGNATURAS);
        colaMatriculas = Extract.leerCSV(RUTA_MATRICULAS);
        colaPrerrequisitos = Extract.leerCSV(RUTA_PRERREQUISITOS);
        transformacion = null;
        arbol = null;
        grafo = null;
        ultimoBfs = null;
        ultimoDfs = null;
        return "Registros encolados:\n"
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
            texto.append(i == 0 ? "  frente -> " : "            ").append(String.join(",", registro))
                    .append(i == total - 1 ? "  <- final" : "").append('\n');
            colaEstudiantes.encolar(registro);
        }
        return texto.toString();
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
        boolean cargado = Load.cargarTodo(transformacion);
        return resumen + (cargado ? "\nArchivos generados en output/." : "\nNo se pudieron escribir los archivos.");
    }

    /** LOAD: escribe los CSV limpios, errores_etl.txt y reporte_etl.txt. */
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
        for (Nodo<Estudiante> n = transformacion.estudiantes.getCabeza(); n != null; n = n.siguiente) {
            texto.append("[").append(n.dato.getId()).append("] -> ");
        }
        return texto.append("null\nTotal de nodos: ").append(transformacion.estudiantes.tamanio()).append('\n').toString();
    }

    /** Compara busqueda secuencial, binaria y por BST para el mismo ID. */
    public String buscar(String id) {
        if (!etlListo()) {
            return mensajeSinEtl();
        }
        ListaEnlazada<Estudiante> lista = transformacion.estudiantes;
        ResultadoBusqueda<Estudiante> secuencial = Busqueda.secuencial(lista, id, Estudiante::getId);

        ListaSecuencial<Estudiante> ordenada = lista.aListaSecuencial();
        Ordenamiento.insercion(ordenada, CriteriosOrden.POR_ID);
        ResultadoBusqueda<Estudiante> binaria = Busqueda.binaria(ordenada, id, Estudiante::getId);

        ArbolBST<String, Estudiante> indice = getArbol();
        Estudiante enArbol = indice.buscar(id);

        StringBuilder texto = new StringBuilder();
        texto.append(secuencial.fueEncontrado()
                ? "Encontrado: " + secuencial.getEncontrado() + "\n"
                : "No existe un estudiante valido con ID " + id + "\n");
        texto.append("Comparaciones necesarias:\n");
        texto.append("  Secuencial en la lista enlazada: ").append(secuencial.getComparaciones()).append('\n');
        texto.append("  Binaria en la lista ordenada:    ").append(binaria.getComparaciones()).append('\n');
        texto.append("  En el arbol BST:                 ").append(indice.getUltimasComparaciones())
                .append(enArbol != null ? "  (camino: " + unir(indice.caminoDeBusqueda(id), " -> ") + ")"
                        : "  (no encontrado)")
                .append('\n');
        return texto.toString();
    }

    /** Ordena una copia de los estudiantes con el algoritmo y criterio elegidos. */
    public String ordenar(int algoritmo, int criterio) {
        if (!etlListo()) {
            return mensajeSinEtl();
        }
        if (algoritmo < 1 || algoritmo > 3 || criterio < 1 || criterio > 3) {
            return "Opcion no valida: el algoritmo y el criterio van de 1 a 3.\n";
        }
        ListaSecuencial<Estudiante> copia = transformacion.estudiantes.aListaSecuencial();
        Comparator<Estudiante> comparador = CriteriosOrden.segunOpcion(criterio);
        Ordenamiento.Estadisticas estadisticas = switch (algoritmo) {
            case 2 -> Ordenamiento.insercion(copia, comparador);
            case 3 -> Ordenamiento.seleccion(copia, comparador);
            default -> Ordenamiento.burbuja(copia, comparador);
        };
        StringBuilder texto = new StringBuilder("Ordenado por " + CriteriosOrden.nombre(criterio) + ":\n");
        for (int i = 0; i < copia.tamanio(); i++) {
            texto.append(String.format("%3d. %s%n", i + 1, copia.obtener(i)));
        }
        return texto.append(estadisticas).append('\n').toString();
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
        arbol = ConstructorEstructuras.construirBST(transformacion.estudiantes);
        return "BST construido con " + arbol.contarNodos() + " estudiantes (clave: ID). Altura: "
                + arbol.altura() + "\n";
    }

    /** Devuelve el arbol; si no existe y hay datos, lo construye. */
    public ArbolBST<String, Estudiante> getArbol() {
        if (arbol == null && etlListo()) {
            arbol = ConstructorEstructuras.construirBST(transformacion.estudiantes);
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
        if (campos.length >= 1 && Busqueda.secuencial(transformacion.estudiantes, campos[0].trim(),
                Estudiante::getId).fueEncontrado()) {
            return "Rechazado: ya existe un estudiante con ID " + campos[0].trim() + "\n";
        }
        Transform validador = new Transform();
        Cola<String[]> cola = new Cola<>();
        cola.encolar(campos);
        validador.estudiantes(cola);
        if (validador.estudiantes.estaVacia()) {
            return "Rechazado: " + validador.errores.cima().getMotivo() + " (" + validador.errores.cima().getDetalle() + ")\n";
        }
        Estudiante nuevo = validador.estudiantes.obtener(0);
        transformacion.agregarEstudianteValidado(nuevo);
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
        transformacion.quitarEstudiante(estudiante);
        return "Eliminado " + id + " del arbol BST y de la lista de estudiantes. Nodos restantes: "
                + arbol.contarNodos() + "\n";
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
        StringBuilder texto = new StringBuilder(nombre + ":\n");
        for (Nodo<Estudiante> n = resultado.getCabeza(); n != null; n = n.siguiente) {
            texto.append("  ").append(n.dato).append('\n');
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
        grafo = ConstructorEstructuras.construirGrafo(transformacion.asignaturas, transformacion.prerequisitos);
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
        return camino.estaVacia()
                ? "No existe ruta de " + o + " a " + d + "\n"
                : "Ruta encontrada con BFS (" + (camino.tamanio() - 1) + " aristas): " + unir(camino, " -> ") + "\n";
    }

    public ListaEnlazada<String> detectarCiclo() {
        return getGrafo() == null ? new ListaEnlazada<>() : DFS.detectarCiclo(grafo);
    }

    /** Arma un grafo de prueba con el archivo que contiene una dependencia circular. */
    public Grafo<String> grafoDePruebaConCiclo() {
        Transform prueba = new Transform();
        prueba.asignaturas(Extract.leerCSV(RUTA_ASIGNATURAS));
        prueba.prerequisitos(Extract.leerCSV(RUTA_CICLO));
        return ConstructorEstructuras.construirGrafo(prueba.asignaturas, prueba.prerequisitos);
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
