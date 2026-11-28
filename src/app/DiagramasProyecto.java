package app;

import algoritmos.DFS;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.ListaSecuencial;
import ia.Diagrama;
import ia.GeneradorFlujograma;

/**
 * Arma los flujogramas del proyecto con los datos reales de la ejecucion. Lo usan el PDF
 * completo y la interfaz web, asi los dos muestran exactamente los mismos diagramas.
 */
public class DiagramasProyecto {

    /** Devuelve los diagramas en orden; lista vacia si todavia no se ejecuto el ETL. */
    public static ListaSecuencial<Diagrama> generar(SistemaSmartETL sistema) {
        ListaSecuencial<Diagrama> lista = new ListaSecuencial<>();
        if (!sistema.etlListo()) {
            return lista;
        }
        lista.insertar(GeneradorFlujograma.etl(sistema.getTransformacion()));
        lista.insertar(GeneradorFlujograma.cola(new estructuras.Cola<String>()));
        lista.insertar(GeneradorFlujograma.pila());
        lista.insertar(GeneradorFlujograma.lista());
        lista.insertar(GeneradorFlujograma.bst(sistema.getArbol(), null));

        Grafo<String> grafo = sistema.getGrafo();
        lista.insertar(GeneradorFlujograma.grafo(grafo, null));
        if (!grafo.estaVacio()) {
            String inicio = grafo.getVertices().getCabeza().dato.getDato();
            lista.insertar(GeneradorFlujograma.bfs(sistema.bfs(inicio)));
            lista.insertar(GeneradorFlujograma.dfs(sistema.dfs(inicio)));
        }
        Grafo<String> conCiclo = sistema.grafoDePruebaConCiclo();
        ListaEnlazada<String> ciclo = DFS.detectarCiclo(conCiclo);
        lista.insertar(GeneradorFlujograma.grafo(conCiclo, ciclo, "grafo_con_ciclo"));
        return lista;
    }
}
