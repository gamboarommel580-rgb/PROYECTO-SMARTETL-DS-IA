import algoritmos.ResultadoRecorrido;
import app.ReportePdf;
import app.ReporteTecnico;
import app.SistemaSmartETL;
import estructuras.ArbolBST;
import estructuras.Cola;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import etl.Load;
import ia.AnalizadorIA;
import ia.Diagrama;
import ia.GeneradorDocumentacion;
import ia.GeneradorFlujograma;
import model.Estudiante;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

/**
 * Menu de consola de SmartETL-DS + IA (opciones de la seccion 15 de la guia).
 * Toda la logica esta en SistemaSmartETL; aqui solo se leen datos y se muestran resultados.
 */
public class Main {

    private static final SistemaSmartETL sistema = new SistemaSmartETL();
    private static final Scanner lector = new Scanner(System.in);

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("--gui")) {
            gui.VentanaPrincipal.abrir();
            return;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("--web")) {
            abrirWeb(args.length > 1 && args[1].equalsIgnoreCase("--no-abrir"));
            return;
        }
        int opcion;
        do {
            mostrarMenu();
            opcion = leerEntero("Seleccione una opcion: ");
            try {
                ejecutar(opcion);
            } catch (IOException e) {
                System.out.println("Error de archivo: " + e.getMessage());
            }
        } while (opcion != 0);
        System.out.println("Saliendo del sistema...");
    }

    /** Arranca la interfaz web local y abre el navegador (si el equipo lo permite). */
    private static void abrirWeb(boolean sinNavegador) {
        try {
            String url = new web.ServidorWeb(sistema).iniciar(8080);
            System.out.println("Interfaz web lista en " + url);
            System.out.println("Para cerrarla pulse Ctrl+C en esta terminal.");
            if (!sinNavegador && java.awt.Desktop.isDesktopSupported()
                    && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.BROWSE)) {
                java.awt.Desktop.getDesktop().browse(java.net.URI.create(url));
            }
        } catch (IOException | RuntimeException e) {
            System.out.println("No se pudo abrir la interfaz web: " + e.getMessage());
        }
    }

    private static void mostrarMenu() {
        System.out.println();
        System.out.println("====================================================");
        System.out.println("      SMARTETL-DS + IA - ESTRUCTURAS DE DATOS");
        System.out.println("====================================================");
        System.out.println("ETL                          ARBOLES");
        System.out.println(" 1. Extraer datos            10. Construir BST");
        System.out.println(" 2. Mostrar cola extraccion  11. Insertar");
        System.out.println(" 3. Transformar datos        12. Buscar");
        System.out.println(" 4. Mostrar registros valid. 13. Eliminar");
        System.out.println(" 5. Mostrar pila de errores  14. InOrden");
        System.out.println(" 6. Cargar datos             15. PreOrden");
        System.out.println("ESTRUCTURAS Y ALGORITMOS     16. PostOrden");
        System.out.println(" 7. Mostrar lista enlazada   17. Altura y numero de nodos");
        System.out.println(" 8. Buscar registro");
        System.out.println(" 9. Ordenar registros");
        System.out.println("GRAFOS                       INTELIGENCIA ARTIFICIAL");
        System.out.println("18. Construir grafo          24. Flujograma ETL");
        System.out.println("19. Mostrar conexiones       25. Flujograma de una estructura");
        System.out.println("20. BFS                      26. Flujograma BFS");
        System.out.println("21. DFS                      27. Flujograma DFS");
        System.out.println("22. Buscar ruta              28. Explicar arbol");
        System.out.println("23. Detectar ciclos          29. Explicar grafo");
        System.out.println("                             30. Analizar errores ETL");
        System.out.println("REPORTES                     31. Generar documentacion");
        System.out.println("32. Generar reporte tecnico");
        System.out.println("33. Exportar resultados");
        System.out.println("34. Abrir interfaz grafica");
        System.out.println("35. Cambiar dataset (base / masivo)   [activo: " + sistema.getCarpetaDatos() + "]");
        System.out.println("36. Abrir interfaz web (navegador)");
        System.out.println("37. Generar PDF completo (output/reporte_completo.pdf)");
        System.out.println(" 0. Salir");
        System.out.println("Modo IA: " + (AnalizadorIA.apiConfigurada() ? "API (" + AnalizadorIA.modelo() + ")" : "local"));
    }

    private static void ejecutar(int opcion) throws IOException {
        if (opcion == 35) {
            cambiarDataset();
            return;
        }
        if (opcion == 36) {
            abrirWeb(false);
            return;
        }
        if (opcion == 37) {
            System.out.println("Generando el PDF (puede tardar unos segundos)...");
            System.out.println("Listo: " + ReportePdf.generar(sistema).toAbsolutePath());
            return;
        }
        if (opcion == 34) {
            if (gui.VentanaPrincipal.abrir(sistema)) {
                System.out.println("Interfaz grafica abierta con los mismos datos (el menu de consola sigue disponible).");
            }
            return;
        }
        // Las opciones de la 4 a la 33 necesitan los datos transformados
        if (opcion >= 4 && opcion <= 33 && !sistema.etlListo()) {
            System.out.println(sistema.mensajeSinEtl());
            return;
        }
        switch (opcion) {
            case 0 -> { }
            case 1 -> System.out.print(sistema.extraer());
            case 2 -> System.out.print(sistema.colaDeExtraccion());
            case 3 -> System.out.print(sistema.transformar());
            case 4 -> mostrarValidos();
            case 5 -> mostrarPilaErrores();
            case 6 -> System.out.print(sistema.cargar());
            case 7 -> System.out.print(sistema.listaEnlazada());
            case 8 -> System.out.print(sistema.buscar(leerTexto("ID a buscar: ")));
            case 9 -> ordenar();
            case 10 -> System.out.print(sistema.construirBST());
            case 11 -> insertar();
            case 12 -> System.out.print(sistema.buscarEnArbol(leerTexto("ID a buscar en el BST: ")));
            case 13 -> System.out.print(sistema.eliminarDelArbol(leerTexto("ID a eliminar del BST: ")));
            case 14, 15, 16 -> System.out.print(sistema.recorrido(opcion - 13));
            case 17 -> System.out.print(sistema.alturaYNodos());
            case 18 -> System.out.print(sistema.construirGrafo());
            case 19 -> System.out.print(sistema.conexiones(leerTexto("Codigo de asignatura (Enter para omitir): ")));
            case 20 -> mostrarRecorrido(sistema.bfs(leerTexto("Asignatura inicial (ej. IS101): ")));
            case 21 -> mostrarRecorrido(sistema.dfs(leerTexto("Asignatura inicial (ej. IS101): ")));
            case 22 -> System.out.print(sistema.ruta(leerTexto("Origen: "), leerTexto("Destino: ")));
            case 23 -> detectarCiclos();
            case 24 -> guardar(GeneradorFlujograma.etl(sistema.getTransformacion()));
            case 25 -> flujogramaEstructura();
            case 26 -> flujogramaRecorrido(true);
            case 27 -> flujogramaRecorrido(false);
            case 28 -> mostrarRespuesta(AnalizadorIA.explicarArbol(sistema.getArbol()));
            case 29 -> mostrarRespuesta(AnalizadorIA.explicarGrafo(sistema.getGrafo(), sistema.detectarCiclo()));
            case 30 -> mostrarRespuesta(AnalizadorIA.analizarErrores(sistema.getTransformacion()));
            case 31 -> System.out.println("Documentacion generada: " + GeneradorDocumentacion.generar(
                    sistema.getTransformacion(), sistema.getArbol(), sistema.getGrafo(), "IS101"));
            case 32 -> System.out.println("Reporte generado: " + ReporteTecnico.generar(sistema));
            case 33 -> exportarTodo();
            default -> System.out.println("Opcion no valida. Intente de nuevo.");
        }
    }

    // ------------------------------------------------------------------
    // Opciones que necesitan mas de una linea
    // ------------------------------------------------------------------

    private static void cambiarDataset() {
        System.out.println("1) Dataset base (data/, 17 estudiantes con errores a proposito)");
        System.out.println("2) Dataset masivo (data/masivo/, se genera si no existe)");
        System.out.println("3) Generar de nuevo el masivo con otra cantidad");
        switch (leerEntero("Opcion: ")) {
            case 1 -> System.out.print(sistema.usarDataset(false, 0));
            case 2 -> System.out.print(sistema.usarDataset(true, 80000));
            case 3 -> {
                int cantidad = leerEntero("Cantidad de estudiantes (100 a 200000): ");
                if (cantidad < 100 || cantidad > 200000) {
                    System.out.println("Cantidad fuera de rango.");
                } else {
                    System.out.print(sistema.regenerarMasivo(cantidad));
                }
            }
            default -> System.out.println("Opcion no valida.");
        }
    }

    /** Muestra la pila desde la cima sin perderla: pasa los errores a una auxiliar y los regresa. */
    private static void mostrarPilaErrores() {
        estructuras.Pila<model.ErrorETL> errores = sistema.getTransformacion().getErrores();
        estructuras.Pila<model.ErrorETL> auxiliar = new estructuras.Pila<>();
        int total = errores.tamanio();
        System.out.println("Pila de errores (" + total + ", cima primero):");
        int mostrados = 0;
        while (!errores.estaVacia()) {
            model.ErrorETL error = errores.desapilar();
            if (mostrados++ < SistemaSmartETL.MAX_FILAS) {
                System.out.println(error);
            }
            auxiliar.apilar(error);
        }
        while (!auxiliar.estaVacia()) {
            errores.apilar(auxiliar.desapilar());
        }
        if (total > SistemaSmartETL.MAX_FILAS) {
            System.out.println("... (" + (total - SistemaSmartETL.MAX_FILAS)
                    + " mas; la lista completa queda en output/errores_etl.txt con la opcion 6)");
        }
    }

    /** Imprime como maximo MAX_FILAS elementos de una lista. */
    private static <T> void mostrarPrimeros(ListaEnlazada<T> lista, String archivoCompleto) {
        int mostrados = 0;
        for (Nodo<T> n = lista.getCabeza(); n != null && mostrados < SistemaSmartETL.MAX_FILAS; n = n.siguiente) {
            System.out.println(n.dato);
            mostrados++;
        }
        if (lista.tamanio() > SistemaSmartETL.MAX_FILAS) {
            System.out.println("... (" + (lista.tamanio() - SistemaSmartETL.MAX_FILAS)
                    + " mas; la lista completa queda en output/" + archivoCompleto + ")");
        }
    }

    private static void mostrarValidos() {
        var t = sistema.getTransformacion();
        System.out.println("--- Estudiantes (" + t.getEstudiantes().tamanio() + ") ---");
        mostrarPrimeros(t.getEstudiantes(), "estudiantes_limpios.csv");
        System.out.println("--- Asignaturas (" + t.getAsignaturas().tamanio() + ") ---");
        mostrarPrimeros(t.getAsignaturas(), "asignaturas_limpias.csv");
        System.out.println("--- Matriculas (" + t.getMatriculas().tamanio() + ") ---");
        mostrarPrimeros(t.getMatriculas(), "matriculas_limpias.csv");
        System.out.println("--- Prerrequisitos (" + t.getPrerequisitos().tamanio() + ") ---");
        mostrarPrimeros(t.getPrerequisitos(), "prerrequisitos_limpios.csv");
    }

    private static void ordenar() {
        System.out.println("Algoritmo: 1) Bubble  2) Insertion  3) Selection  4) Merge Sort  5) Comparar todos");
        int algoritmo = leerEntero("Opcion: ");
        if (algoritmo == 5) {
            System.out.print(sistema.compararAlgoritmos());
            return;
        }
        int criterio = leerEntero("Criterio: 1) ID  2) Apellido  3) Promedio  4) Codigo de asignatura: ");
        System.out.print(sistema.ordenar(algoritmo, criterio));
    }

    private static void insertar() {
        System.out.println("Datos del nuevo estudiante (se validan igual que en Transform):");
        String[] campos = {
                leerTexto("ID (10 digitos): "), leerTexto("Nombres: "), leerTexto("Apellidos: "),
                leerTexto("Edad: "), leerTexto("Carrera: "), leerTexto("Semestre: "), leerTexto("Promedio: ")
        };
        System.out.print(sistema.insertarEstudiante(campos));
    }

    private static void mostrarRecorrido(ResultadoRecorrido<String> resultado) {
        if (resultado.getOrden().estaVacia()) {
            System.out.println("No existe la asignatura " + resultado.getOrigen() + ". Use la opcion 19 para ver los codigos.");
            return;
        }
        System.out.println(resultado.getAlgoritmo() + " desde " + resultado.getOrigen() + ":");
        for (Nodo<String> n = resultado.getTraza().getCabeza(); n != null; n = n.siguiente) {
            System.out.println("  " + n.dato);
        }
        System.out.println("Orden de visita: " + resultado.ordenComoTexto());
    }

    private static void detectarCiclos() {
        ListaEnlazada<String> ciclo = sistema.detectarCiclo();
        if (!ciclo.estaVacia()) {
            System.out.println("Dependencia circular: " + SistemaSmartETL.unir(ciclo, " -> "));
            return;
        }
        System.out.println("No hay ciclos en el grafo de prerrequisitos.");
        if (leerTexto("Probar con " + SistemaSmartETL.RUTA_CICLO + "? (s/n): ").equalsIgnoreCase("s")) {
            Grafo<String> prueba = sistema.grafoDePruebaConCiclo();
            ListaEnlazada<String> cicloPrueba = algoritmos.DFS.detectarCiclo(prueba);
            System.out.println("Ciclo encontrado: " + SistemaSmartETL.unir(cicloPrueba, " -> "));
            guardar(GeneradorFlujograma.grafo(prueba, cicloPrueba, "grafo_con_ciclo"));
        }
    }

    private static void flujogramaEstructura() {
        int tipo = leerEntero("Estructura: 1) Cola  2) Pila  3) Lista enlazada  4) BST  5) Grafo: ");
        Diagrama diagrama = switch (tipo) {
            case 1 -> {
                Cola<String> ejemplo = new Cola<>();
                for (Nodo<Estudiante> n = sistema.getTransformacion().getEstudiantes().getCabeza();
                     n != null && ejemplo.tamanio() < 3; n = n.siguiente) {
                    ejemplo.encolar(n.dato.getId());
                }
                yield GeneradorFlujograma.cola(ejemplo);
            }
            case 2 -> GeneradorFlujograma.pila();
            case 3 -> GeneradorFlujograma.lista();
            case 4 -> {
                ArbolBST<String, Estudiante> arbol = sistema.getArbol();
                String id = leerTexto("ID para resaltar su camino (Enter para omitir): ");
                yield GeneradorFlujograma.bst(arbol, id.isBlank() ? null : id);
            }
            case 5 -> GeneradorFlujograma.grafo(sistema.getGrafo(), sistema.detectarCiclo());
            default -> null;
        };
        if (diagrama == null) {
            System.out.println("Opcion no valida: elija de 1 a 5.");
            return;
        }
        guardar(diagrama);
    }

    private static void flujogramaRecorrido(boolean esBfs) {
        ResultadoRecorrido<String> resultado = esBfs ? sistema.getUltimoBfs() : sistema.getUltimoDfs();
        // Si no hay recorrido previo o el ultimo fue con una asignatura que no existe, se pide otra vez
        if (resultado == null || resultado.getOrden().estaVacia()) {
            String origen = leerTexto("Asignatura inicial (ej. IS101): ");
            resultado = esBfs ? sistema.bfs(origen) : sistema.dfs(origen);
            if (resultado.getOrden().estaVacia()) {
                System.out.println("No existe la asignatura " + resultado.getOrigen() + ". Use la opcion 19 para ver los codigos.");
                return;
            }
        }
        Diagrama programa = esBfs ? GeneradorFlujograma.bfs(resultado) : GeneradorFlujograma.dfs(resultado);
        guardar(programa);
        if (AnalizadorIA.apiConfigurada()) {
            Diagrama propuesto = AnalizadorIA.flujogramaConIA(programa.getNombreArchivo(),
                    resultado.getAlgoritmo(), resultado.getTraza(), programa);
            if (propuesto != programa) {
                guardar(propuesto);
            }
        }
    }

    private static void exportarTodo() throws IOException {
        Load.cargarTodo(sistema.getTransformacion());
        Path doc = GeneradorDocumentacion.generar(sistema.getTransformacion(), sistema.getArbol(),
                sistema.getGrafo(), "IS101");
        Path reporte = ReporteTecnico.generar(sistema);
        int evidencias = AnalizadorIA.copiarEvidencias(Path.of("docs", "evidencias_ia"));
        System.out.println("Exportado en output/: archivos limpios, errores, diagramas/, ia/,");
        System.out.println("  " + doc.getFileName() + " y " + reporte.getFileName());
        System.out.println("Copiadas " + evidencias + " evidencias de IA a docs/evidencias_ia/ (esa carpeta si se sube a GitHub)");
    }

    private static void guardar(Diagrama diagrama) {
        try {
            System.out.println(diagrama.getMermaid());
            System.out.println("Guardado en " + diagrama.guardar()
                    + " (abralo en VS Code con Ctrl+Shift+V o en GitHub para verlo dibujado)");
        } catch (IOException e) {
            System.out.println("No se pudo guardar el diagrama: " + e.getMessage());
        }
    }

    private static void mostrarRespuesta(AnalizadorIA.Respuesta respuesta) {
        System.out.println(respuesta.texto);
        System.out.println("[" + respuesta.origen + " | evidencia en " + AnalizadorIA.CARPETA_EVIDENCIAS + "/]");
    }

    // ------------------------------------------------------------------
    // Lectura de datos
    // ------------------------------------------------------------------

    private static String leerTexto(String mensaje) {
        System.out.print(mensaje);
        return lector.hasNextLine() ? lector.nextLine().trim() : "";
    }

    private static int leerEntero(String mensaje) {
        String texto = leerTexto(mensaje);
        if (texto.isEmpty() && !lector.hasNextLine()) {
            return 0; // fin de la entrada: salir
        }
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
