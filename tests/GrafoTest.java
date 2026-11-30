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

        // Casos borde: origen o destino inexistentes, origen igual a destino y vertices sin aristas
        comprobar(BFS.recorrer(grafo, "XX999").getOrden().estaVacia()
                && BFS.recorrer(grafo, "XX999").getTraza().getCabeza().dato.contains("no existe"), "BFS con origen inexistente");
        comprobar(DFS.recorrer(grafo, "XX999").getOrden().estaVacia(), "DFS con origen inexistente");
        comprobar(BFS.ruta(grafo, "XX999", "IS401").estaVacia() && BFS.ruta(grafo, "IS101", "XX999").estaVacia(),
                "ruta con un extremo inexistente");
        comprobar(texto(BFS.ruta(grafo, "ED201", "ED201")).equals("ED201"), "ruta de un vertice a si mismo");
        comprobar(BFS.alcanzables(grafo, "IS401").estaVacia() && grafo.sucesores("IS401").estaVacia(),
                "vertice final sin dependientes");
        comprobar(grafo.predecesores("XX999").estaVacia() && grafo.sucesores("XX999").estaVacia(),
                "vecinos de un vertice inexistente");
        comprobar(!grafo.agregarArista("IS101", "IS102") && grafo.cantidadAristas() == 8, "arista repetida no se suma");
        comprobar(texto(BFS.ruta(grafo, "IS101", "IS401")).equals(texto(BFS.ruta(grafo, "IS101", "IS401"))),
                "las marcas se reinician entre recorridos");

        Grafo<String> vacio = new Grafo<>();
        comprobar(vacio.estaVacio() && vacio.conexiones().isEmpty() && DFS.detectarCiclo(vacio).estaVacia()
                && BFS.recorrer(vacio, "A").getOrden().estaVacia(), "grafo vacio");

        Grafo<String> aislado = new Grafo<>();
        aislado.agregarVertice("A");
        comprobar(texto(BFS.recorrer(aislado, "A").getOrden()).equals("A")
                && texto(DFS.recorrer(aislado, "A").getOrden()).equals("A")
                && BFS.alcanzables(aislado, "A").estaVacia(), "vertice aislado");
        aislado.agregarArista("A", "A");
        comprobar(texto(DFS.detectarCiclo(aislado)).equals("A A"), "ciclo de un vertice a si mismo");

        // Ruta con DFS: existe la misma conexion, pero no tiene que ser la mas corta
        comprobar(texto(DFS.ruta(grafo, "IS101", "IS401")).equals("IS101 IS102 ED201 BD201 IS401"), "ruta con DFS");
        comprobar(DFS.ruta(grafo, "IS401", "IS101").estaVacia(), "DFS sin ruta en sentido contrario");
        comprobar(DFS.ruta(grafo, "XX999", "IS401").estaVacia() && DFS.ruta(grafo, "IS101", "XX999").estaVacia(),
                "ruta DFS con un extremo inexistente");
        comprobar(texto(DFS.ruta(grafo, "ED201", "ED201")).equals("ED201"), "ruta DFS de un vertice a si mismo");

        // Orden topologico: cada prerrequisito aparece antes de lo que depende de el
        ListaEnlazada<String> orden = DFS.ordenTopologico(grafo);
        comprobar(orden.tamanio() == grafo.cantidadVertices(), "el orden incluye todas las asignaturas");
        boolean respetaPrerrequisitos = true;
        for (Nodo<estructuras.Vertice<String>> v = grafo.getVertices().getCabeza(); v != null; v = v.siguiente) {
            for (Nodo<String> s = grafo.sucesores(v.dato.getDato()).getCabeza(); s != null; s = s.siguiente) {
                if (orden.posicionDe(v.dato.getDato()) > orden.posicionDe(s.dato)) {
                    respetaPrerrequisitos = false;
                }
            }
        }
        comprobar(respetaPrerrequisitos, "orden topologico respeta los prerrequisitos");
        comprobar(DFS.ordenTopologico(conCiclo).estaVacia(), "sin orden valido si hay ciclo");
        comprobar(DFS.ordenTopologico(vacio).estaVacia(), "orden topologico de un grafo vacio");
        comprobar(DFS.ordenTopologico(cadena).estaVacia(), "cadena larga con ciclo: sin orden");

        System.out.println("OK: grafo, BFS, DFS, rutas, orden topologico y deteccion de ciclos");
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
