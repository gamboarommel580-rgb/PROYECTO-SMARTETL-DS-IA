package app;

import algoritmos.BFS;
import algoritmos.ComparacionAlgoritmos;
import algoritmos.DFS;
import algoritmos.ResultadoRecorrido;
import estructuras.ArbolBST;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.ListaSecuencial;
import estructuras.Nodo;
import estructuras.Pila;
import etl.Transform;
import gui.PanelArbol;
import gui.PanelGrafo;
import ia.AnalizadorIA;
import ia.Diagrama;
import ia.RenderMermaid;
import model.ConteoError;
import model.ErrorETL;
import model.Estudiante;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Genera UN solo PDF con todo el proyecto: resumen del ETL, errores, arbol, grafo, BFS/DFS,
 * comparacion de algoritmos, los flujogramas y las explicaciones de la IA.
 * Siempre se guarda en output/reporte_completo.pdf (se sobrescribe), dentro de la carpeta
 * del proyecto, para que nadie tenga que buscarlo en Descargas.
 */
public class ReportePdf {

    public static final Path RUTA = Path.of("output", "reporte_completo.pdf");

    public static Path generar(SistemaSmartETL sistema) throws IOException {
        if (!sistema.etlListo()) {
            sistema.ejecutarEtlCompleto();
        }
        Transform t = sistema.getTransformacion();
        ArbolBST<String, Estudiante> arbol = sistema.getArbol();
        Grafo<String> grafo = sistema.getGrafo();
        PdfBasico pdf = new PdfBasico("SmartETL-DS + IA  |  Estructuras de Datos  |  UTA - FISEI");

        portada(pdf, sistema, t, arbol, grafo);
        etl(pdf, t);
        arbolBst(pdf, arbol);
        grafoYRecorridos(pdf, sistema, grafo);
        pdf.reservar(300);
        pdf.seccion("5. Busqueda y ordenamiento");
        pdf.parrafo("Comparacion de los algoritmos con 100, 1000 y 5000 registros (datos de prueba generados al azar).");
        pdf.mono(ComparacionAlgoritmos.ejecutar());
        flujogramas(pdf, sistema);
        explicacionesIA(pdf, arbol, grafo, t);

        pdf.guardar(RUTA);
        return RUTA;
    }

    // ------------------------------------------------------------------

    private static void portada(PdfBasico pdf, SistemaSmartETL s, Transform t,
                                ArbolBST<String, Estudiante> arbol, Grafo<String> grafo) {
        pdf.espacio(30);
        pdf.titulo("SmartETL-DS + IA", 28);
        pdf.espacio(6);
        pdf.titulo("Reporte completo del proyecto", 17);
        pdf.espacio(10);
        pdf.parrafo("Universidad Tecnica de Ambato - Facultad de Ingenieria en Sistemas, Electronica e Industrial. "
                + "Estructuras de Datos, tercer semestre.", 10.5, "F1");
        pdf.parrafo("Generado el " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                + " con el conjunto de datos: " + s.getCarpetaDatos() + "/  |  IA: "
                + (AnalizadorIA.apiConfigurada() ? "API (" + AnalizadorIA.modelo() + ")" : "modo local"), 9.5, "F1");
        pdf.seccion("1. Resumen de la ejecucion");
        pdf.mono(String.format(
                "Registros procesados ........ %d%n"
                        + "Validos ..................... %d%n"
                        + "Errores (pila) .............. %d%n"
                        + "Estudiantes en la lista ..... %d%n"
                        + "Asignaturas ................. %d%n"
                        + "Matriculas .................. %d%n"
                        + "Prerrequisitos .............. %d%n"
                        + "BST: nodos / hojas .......... %d / %d%n"
                        + "BST: altura / minima ideal .. %d / %d%n"
                        + "Grafo: vertices / aristas ... %d / %d",
                t.getProcesados(), t.getValidos(), t.getErrores().tamanio(),
                t.getEstudiantes().tamanio(), t.getAsignaturas().tamanio(), t.getMatriculas().tamanio(),
                t.getPrerequisitos().tamanio(),
                arbol.contarNodos(), arbol.contarHojas(), arbol.altura(), arbol.alturaMinimaPosible(),
                grafo.cantidadVertices(), grafo.cantidadAristas()));
        pdf.parrafo("Estructuras propias usadas: Nodo, ListaEnlazada, ListaSecuencial, Cola, Pila, ArbolBST, Grafo y Vertice. "
                + "No se usan colecciones de Java (ArrayList, LinkedList, HashMap, etc.) en el nucleo del proyecto.");
    }

    private static void etl(PdfBasico pdf, Transform t) {
        pdf.seccion("2. Proceso ETL");
        pdf.parrafo("Extract lee los CSV y encola cada fila; Transform desencola, valida y separa los registros: "
                + "los validos van a una lista enlazada y los errores a una pila; Load escribe los CSV limpios y los reportes en output/.");
        pdf.subtitulo("Errores por motivo");
        StringBuilder tabla = new StringBuilder();
        for (Nodo<ConteoError> n = t.getEstadisticas().getCabeza(); n != null; n = n.siguiente) {
            tabla.append(String.format("%-28s %d%n", n.dato.getMotivo(), n.dato.getCantidad()));
        }
        pdf.mono(tabla.length() == 0 ? "(sin errores)" : tabla.toString());
        pdf.subtitulo("Tope de la pila de errores (el ultimo detectado sale primero)");
        pdf.mono(topeDeLaPila(t.getErrores(), 12));
    }

    /** Lee los primeros N errores desapilando y vuelve a apilarlos en el orden original. */
    private static String topeDeLaPila(Pila<ErrorETL> pila, int cantidad) {
        ErrorETL[] sacados = new ErrorETL[cantidad];
        int n = 0;
        while (n < cantidad && !pila.estaVacia()) {
            sacados[n++] = pila.desapilar();
        }
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < n; i++) {
            texto.append(String.format("%2d. %s%n", i + 1, sacados[i]));
        }
        for (int i = n - 1; i >= 0; i--) {
            pila.apilar(sacados[i]);
        }
        if (pila.tamanio() > n) {
            texto.append("... y ").append(pila.tamanio() - n).append(" errores mas");
        }
        return texto.length() == 0 ? "(pila vacia)" : texto.toString();
    }

    private static void arbolBst(PdfBasico pdf, ArbolBST<String, Estudiante> arbol) {
        pdf.reservar(520);
        pdf.seccion("3. Arbol binario de busqueda (BST)");
        pdf.parrafo("Los estudiantes validos se insertan por ID. Altura " + arbol.altura() + " con " + arbol.contarNodos()
                + " nodos (la altura ideal seria " + arbol.alturaMinimaPosible()
                + "). Se dibujan los primeros niveles; los IDs se muestran con sus ultimos 4 digitos.");
        PanelArbol panel = new PanelArbol();
        panel.mostrar(arbol, null);
        pdf.imagen(pintar(panel, 1100, 420), "Figura 1. Arbol BST (primeros 4 niveles)");
        pdf.subtitulo("Recorridos (primeros 12 IDs)");
        pdf.mono("PreOrden  : " + ids(arbol.preOrden(), 12) + "\nInOrden   : " + ids(arbol.inOrden(), 12)
                + "\nPostOrden : " + ids(arbol.postOrden(), 12));
    }

    private static String ids(ListaEnlazada<Estudiante> lista, int maximo) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (Nodo<Estudiante> x = lista.getCabeza(); x != null && n < maximo; x = x.siguiente, n++) {
            sb.append(n == 0 ? "" : ", ").append(x.dato.getId().replaceFirst("^0+(?=.)", ""));
        }
        return sb + (lista.tamanio() > maximo ? ", ..." : "");
    }

    private static void grafoYRecorridos(PdfBasico pdf, SistemaSmartETL s, Grafo<String> grafo) {
        pdf.reservar(560);
        pdf.seccion("4. Grafo de prerrequisitos, BFS y DFS");
        pdf.parrafo("Cada vertice es una asignatura y cada flecha A -> B significa que A es prerrequisito de B. "
                + "Se guarda como lista de adyacencia.");
        PanelGrafo panel = new PanelGrafo();
        panel.mostrar(grafo);
        pdf.imagen(pintar(panel, 1000, 360), "Figura 2. Grafo de prerrequisitos por niveles");
        if (!grafo.estaVacio()) {
            String inicio = grafo.getVertices().getCabeza().dato.getDato();
            ResultadoRecorrido<String> bfs = BFS.recorrer(grafo, inicio);
            ResultadoRecorrido<String> dfs = DFS.recorrer(grafo, inicio);
            pdf.subtitulo("BFS desde " + inicio + " (usa una Cola)");
            pdf.mono(bfs.ordenComoTexto());
            pdf.subtitulo("DFS desde " + inicio + " (usa una Pila)");
            pdf.mono(dfs.ordenComoTexto());
        }
        pdf.subtitulo("Deteccion de ciclos");
        pdf.parrafo("El grafo real no tiene ciclos: " + (s.detectarCiclo().estaVacia() ? "correcto." : "ATENCION, se encontro un ciclo."));
        Grafo<String> conCiclo = s.grafoDePruebaConCiclo();
        ListaEnlazada<String> ciclo = DFS.detectarCiclo(conCiclo);
        PanelGrafo panelCiclo = new PanelGrafo();
        panelCiclo.mostrar(conCiclo);
        panelCiclo.resaltarCamino(ciclo, new Color(0xC0392B));
        pdf.imagen(pintar(panelCiclo, 1000, 300),
                "Figura 3. Grafo de prueba con una dependencia circular (en rojo): " + SistemaSmartETL.unir(ciclo, " -> "));
    }

    private static void flujogramas(PdfBasico pdf, SistemaSmartETL sistema) {
        pdf.nuevaPagina();
        pdf.seccion("6. Flujogramas generados por la IA");
        pdf.parrafo("Los diagramas se arman con los datos reales de esta ejecucion y se dibujan sin internet. "
                + "Tambien existen como texto Mermaid en output/diagramas/ para verlos en GitHub o VS Code.");
        ListaSecuencial<Diagrama> diagramas = DiagramasProyecto.generar(sistema);
        for (int i = 0; i < diagramas.tamanio(); i++) {
            Diagrama d = diagramas.obtener(i);
            ListaSecuencial<BufferedImage> bloques = RenderMermaid.dibujarBloques(d.getMermaid());
            if (!bloques.estaVacia()) {
                pdf.reservar(40 + PdfBasico.altoImagen(bloques.obtener(0)));
            }
            pdf.subtitulo(d.getTitulo());
            for (int b = 0; b < bloques.tamanio(); b++) {
                pdf.imagen(bloques.obtener(b), b == bloques.tamanio() - 1 ? "Figura: " + d.getTitulo() : null);
            }
        }
    }

    private static void explicacionesIA(PdfBasico pdf, ArbolBST<String, Estudiante> arbol, Grafo<String> grafo, Transform t) {
        pdf.nuevaPagina();
        pdf.seccion("7. Explicacion tecnica de la IA");
        pdf.parrafo("Al modelo solo se le envian conteos, codigos de error y la estructura; los IDs de estudiantes se anonimizan.");
        AnalizadorIA.Respuesta r1 = AnalizadorIA.explicarArbol(arbol);
        AnalizadorIA.Respuesta r2 = AnalizadorIA.explicarGrafo(grafo, new ListaEnlazada<>());
        AnalizadorIA.Respuesta r3 = AnalizadorIA.analizarErrores(t);
        bloqueIA(pdf, "Arbol BST", r1);
        bloqueIA(pdf, "Grafo de prerrequisitos", r2);
        bloqueIA(pdf, "Errores del ETL", r3);
    }

    private static void bloqueIA(PdfBasico pdf, String titulo, AnalizadorIA.Respuesta r) {
        pdf.subtitulo(titulo + "  (origen: " + r.origen + ")");
        pdf.parrafo(r.texto.replace("**", "").replace("#", "").replace("`", ""));
    }

    private static BufferedImage pintar(javax.swing.JPanel panel, int ancho, int alto) {
        panel.setSize(ancho, alto);
        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);
        panel.paint(g);
        g.dispose();
        return imagen;
    }
}
