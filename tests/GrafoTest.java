import algoritmos.BFS;
import algoritmos.ConstructorEstructuras;
import algoritmos.DFS;
import algoritmos.ResultadoRecorrido;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import etl.Extract;
import etl.Transform;

/** Grafo de prerrequisitos: conexiones, BFS, DFS, rutas y ciclos. */
public class GrafoTest {
    public static void main(String[] args) {
        Grafo<String> grafo = grafoDesde("data/prerrequisitos.csv");
        comprobar(grafo.cantidadVertices() == 8 && grafo.cantidadAristas() == 8, "8 vertices y 8 aristas");
        comprobar(texto(grafo.predecesores("ED201")).equals("IS102 MD101"), "prerrequisitos directos de ED201");
        comprobar(texto(grafo.sucesores("ED201")).equals("BD201 AL301 SO301"), "dependientes directos");

        ResultadoRecorrido<String> bfs = BFS.recorrer(grafo, "IS101");
        comprobar(bfs.ordenComoTexto().equals("IS101 -> IS102 -> ED201 -> BD201 -> AL301 -> SO301 -> IS401"),
                "orden BFS por niveles");
        comprobar(bfs.getTraza().tamanio() > 7, "BFS registra traza");

        ResultadoRecorrido<String> dfs = DFS.recorrer(grafo, "IS101");
        comprobar(dfs.ordenComoTexto().equals("IS101 -> IS102 -> ED201 -> BD201 -> IS401 -> AL301 -> SO301"),
                "orden DFS en profundidad");

        comprobar(texto(BFS.ruta(grafo, "IS101", "IS401")).equals("IS101 IS102 ED201 BD201 IS401"), "ruta");
        comprobar(BFS.ruta(grafo, "IS401", "IS101").estaVacia(), "sin ruta en sentido contrario");
        comprobar(BFS.alcanzables(grafo, "MD101").tamanio() == 5, "dependientes indirectos de MD101");
        comprobar(DFS.detectarCiclo(grafo).estaVacia(), "grafo real sin ciclos");

        Grafo<String> conCiclo = grafoDesde("data/pruebas/prerrequisitos_con_ciclo.csv");
        comprobar(texto(DFS.detectarCiclo(conCiclo)).equals("IS102 ED201 AL301 IS102"), "ciclo detectado");

        // Cadena larga 0 -> 1 -> ... -> 3000 -> 0: ciclo sin desbordar la pila de llamadas
        Grafo<Integer> cadena = new Grafo<>();
        for (int i = 0; i < 3000; i++) {
            cadena.agregarArista(i, i + 1);
        }
        comprobar(DFS.detectarCiclo(cadena).estaVacia(), "cadena larga sin ciclo");
        cadena.agregarArista(3000, 0);
        comprobar(DFS.detectarCiclo(cadena).tamanio() == 3002, "ciclo de 3001 vertices");

        System.out.println("OK: grafo, BFS, DFS, rutas y deteccion de ciclos");
    }

    private static Grafo<String> grafoDesde(String rutaPrerrequisitos) {
        Transform t = new Transform();
        t.asignaturas(Extract.leerCSV("data/asignaturas.csv"));
        t.prerequisitos(Extract.leerCSV(rutaPrerrequisitos));
        return ConstructorEstructuras.construirGrafo(t.getAsignaturas(), t.getPrerequisitos());
    }

    private static <T> String texto(ListaEnlazada<T> lista) {
        StringBuilder sb = new StringBuilder();
        for (Nodo<T> n = lista.getCabeza(); n != null; n = n.siguiente) {
            sb.append(sb.length() == 0 ? "" : " ").append(n.dato);
        }
        return sb.toString();
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
