package ia;

import algoritmos.BFS;
import algoritmos.DFS;
import algoritmos.ResultadoRecorrido;
import estructuras.ArbolBST;
import estructuras.Cola;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import etl.Transform;
import model.Estudiante;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Genera de una sola vez los flujogramas y las explicaciones, y los reúne en
 * output/documentacion_tecnica.md (opción 31 del menú).
 */
public class GeneradorDocumentacion {

    public static Path generar(Transform t, ArbolBST<String, Estudiante> arbol, Grafo<String> grafo,
                               String verticeInicio) throws IOException {
        ResultadoRecorrido<String> bfs = BFS.recorrer(grafo, verticeInicio);
        ResultadoRecorrido<String> dfs = DFS.recorrer(grafo, verticeInicio);
        ListaEnlazada<String> ciclo = DFS.detectarCiclo(grafo);
        String claveEjemplo = arbol.estaVacio() ? null : arbol.clavesInOrden().obtener(arbol.contarNodos() - 1);

        Cola<String> colaEjemplo = new Cola<>();
        colaEjemplo.encolar("R01");
        colaEjemplo.encolar("R02");
        colaEjemplo.encolar("R03");

        Diagrama[] diagramas = {
                GeneradorFlujograma.etl(t),
                GeneradorFlujograma.cola(colaEjemplo),
                GeneradorFlujograma.pila(),
                GeneradorFlujograma.lista(),
                GeneradorFlujograma.bst(arbol, claveEjemplo),
                GeneradorFlujograma.bfs(bfs),
                GeneradorFlujograma.dfs(dfs),
                GeneradorFlujograma.grafo(grafo, ciclo)
        };

        StringBuilder doc = new StringBuilder();
        doc.append("# Documentacion tecnica generada - SmartETL-DS + IA\n\n");
        doc.append("Fecha: ").append(LocalDate.now()).append("  \n");
        doc.append("Modo de IA: ").append(AnalizadorIA.apiConfigurada()
                ? "API Anthropic (" + AnalizadorIA.modelo() + ")" : "local (sin clave de API)").append("\n\n");

        doc.append("## Resumen del ETL\n\n```text\n").append(t.resumen()).append("```\n\n");

        AnalizadorIA.Respuesta errores = AnalizadorIA.analizarErrores(t);
        doc.append("## Analisis de errores\n\n").append(errores.texto)
                .append("\n\n_Origen: ").append(errores.origen).append("_\n\n");

        AnalizadorIA.Respuesta explicacionArbol = AnalizadorIA.explicarArbol(arbol);
        doc.append("## Explicacion del arbol BST\n\n").append(explicacionArbol.texto)
                .append("\n\n_Origen: ").append(explicacionArbol.origen).append("_\n\n");

        AnalizadorIA.Respuesta explicacionGrafo = AnalizadorIA.explicarGrafo(grafo, ciclo);
        doc.append("## Explicacion del grafo\n\n").append(explicacionGrafo.texto)
                .append("\n\n_Origen: ").append(explicacionGrafo.origen).append("_\n\n");

        doc.append("## Flujogramas\n\n");
        for (Diagrama diagrama : diagramas) {
            diagrama.guardar();
            doc.append(diagrama.comoMarkdown().replaceFirst("^# ", "### ")).append('\n');
        }

        Path archivo = Path.of("output", "documentacion_tecnica.md");
        Files.createDirectories(archivo.getParent());
        Files.writeString(archivo, doc.toString(), StandardCharsets.UTF_8);
        return archivo;
    }
}
