package ia;

import algoritmos.ResultadoRecorrido;
import estructuras.ArbolBST;
import estructuras.Cola;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.NodoArbol;
import estructuras.Vertice;
import etl.Transform;
import model.ConteoError;

/**
 * Genera los 7 flujogramas minimos de la guia (mas la vista del grafo) en Mermaid.
 *
 * Los diagramas de ETL, BST, grafo, BFS y DFS son DINAMICOS: se construyen con los
 * datos y la traza registrada en esta ejecucion (conteos reales, nodos reales del
 * arbol, contenido real de la cola o la pila en cada paso). Los de cola, pila y
 * lista describen el algoritmo de cada operacion.
 */
public class GeneradorFlujograma {

    /** Maximo de pasos de una traza que se dibujan, para que el diagrama sea legible. */
    private static final int MAX_PASOS = 30;

    // ------------------------------------------------------------------
    // 1. ETL completo (dinamico)
    // ------------------------------------------------------------------

    public static Diagrama etl(Transform t) {
        StringBuilder m = new StringBuilder("flowchart TD\n");
        m.append("    A([Inicio]) --> B[").append(Mermaid.etiqueta("EXTRACT: leer 4 archivos CSV")).append("]\n");
        m.append("    B --> C[").append(Mermaid.etiqueta("Encolar " + t.getProcesados() + " registros en la Cola")).append("]\n");
        m.append("    C --> D{").append(Mermaid.etiqueta("Cola vacia?")).append("}\n");
        m.append("    D -->|No| E[").append(Mermaid.etiqueta("TRANSFORM: desencolar y validar")).append("]\n");
        m.append("    E --> F{").append(Mermaid.etiqueta("Registro valido?")).append("}\n");
        m.append("    F -->|Si| G[").append(Mermaid.etiqueta("Insertar en ListaEnlazada: " + t.getValidos() + " validos")).append("]\n");
        m.append("    F -->|No| H[").append(Mermaid.etiqueta("Apilar ErrorETL: " + t.getErrores().tamanio() + " errores")).append("]\n");
        StringBuilder motivos = new StringBuilder();
        for (Nodo<ConteoError> n = t.getEstadisticas().getCabeza(); n != null; n = n.siguiente) {
            motivos.append(motivos.length() == 0 ? "" : " | ").append(n.dato);
        }
        if (motivos.length() > 0) {
            m.append("    H -.-> E0[").append(Mermaid.etiqueta("Errores por motivo: " + motivos)).append("]\n");
        }
        m.append("    G --> D\n    H --> D\n");
        m.append("    D -->|Si| L[").append(Mermaid.etiqueta("LOAD: CSV limpios, errores_etl.txt y reporte")).append("]\n");
        m.append("    L --> Z([Fin])\n");
        return new Diagrama("etl", "Flujograma 1: ETL completo",
                "Recorrido de los datos desde los CSV hasta los archivos limpios, con los conteos reales.",
                m.toString(), true);
    }

    // ------------------------------------------------------------------
    // 2, 3 y 4. Cola, pila y lista (algoritmo de las operaciones)
    // ------------------------------------------------------------------

    public static Diagrama cola(Cola<?> estado) {
        String m = "flowchart TD\n"
                + "    subgraph ENCOLAR\n"
                + "    A1([encolar dato]) --> A2[Crear nodo nuevo]\n"
                + "    A2 --> A3{" + Mermaid.etiqueta("fin == null?") + "}\n"
                + "    A3 -->|Si: cola vacia| A4[frente = fin = nuevo]\n"
                + "    A3 -->|No| A5[" + Mermaid.etiqueta("fin.siguiente = nuevo; fin = nuevo") + "]\n"
                + "    A4 --> A6[tamanio++]\n    A5 --> A6\n"
                + "    end\n"
                + "    subgraph DESENCOLAR\n"
                + "    B1([desencolar]) --> B2{" + Mermaid.etiqueta("frente == null?") + "}\n"
                + "    B2 -->|Si| B3[retornar null]\n"
                + "    B2 -->|No| B4[" + Mermaid.etiqueta("dato = frente.dato; frente = frente.siguiente") + "]\n"
                + "    B4 --> B5{" + Mermaid.etiqueta("frente == null?") + "}\n"
                + "    B5 -->|Si| B6[fin = null]\n"
                + "    B5 -->|No| B7[tamanio--]\n    B6 --> B7\n"
                + "    B7 --> B8[retornar dato]\n"
                + "    end\n"
                + "    E[" + Mermaid.etiqueta("Estado actual: " + estado.contenido()) + "]\n";
        return new Diagrama("cola", "Flujograma 2: Cola (FIFO)",
                "Encolar inserta por el final; desencolar retira por el frente. Si la cola queda vacia, fin tambien vuelve a null.",
                m, false);
    }

    public static Diagrama pila() {
        String m = "flowchart TD\n"
                + "    subgraph APILAR\n"
                + "    A1([apilar dato]) --> A2[Crear nodo nuevo]\n"
                + "    A2 --> A3[" + Mermaid.etiqueta("nuevo.siguiente = cima") + "]\n"
                + "    A3 --> A4[cima = nuevo]\n"
                + "    A4 --> A5[cantidad++]\n"
                + "    end\n"
                + "    subgraph DESAPILAR\n"
                + "    B1([desapilar]) --> B2{" + Mermaid.etiqueta("cima == null?") + "}\n"
                + "    B2 -->|Si| B3[retornar null]\n"
                + "    B2 -->|No| B4[" + Mermaid.etiqueta("dato = cima.dato") + "]\n"
                + "    B4 --> B5[" + Mermaid.etiqueta("cima = cima.siguiente") + "]\n"
                + "    B5 --> B6[cantidad--]\n"
                + "    B6 --> B7[retornar dato]\n"
                + "    end\n";
        return new Diagrama("pila", "Flujograma 3: Pila (LIFO)",
                "Apilar y desapilar trabajan solo sobre la cima, por eso ambas son O(1). En el ETL guarda los errores.",
                m, false);
    }

    public static Diagrama lista() {
        String m = "flowchart TD\n"
                + "    subgraph INSERTAR_AL_FINAL\n"
                + "    A1([insertarFinal dato]) --> A2[Crear nodo nuevo]\n"
                + "    A2 --> A3{" + Mermaid.etiqueta("cabeza == null?") + "}\n"
                + "    A3 -->|Si| A4[cabeza = nuevo]\n"
                + "    A3 -->|No| A5[" + Mermaid.etiqueta("ultimo.siguiente = nuevo") + "]\n"
                + "    A4 --> A6[ultimo = nuevo; tamanio++]\n    A5 --> A6\n"
                + "    end\n"
                + "    subgraph ELIMINAR\n"
                + "    B1([eliminar dato]) --> B2[anterior = null; actual = cabeza]\n"
                + "    B2 --> B3{" + Mermaid.etiqueta("actual != null y actual.dato != dato?") + "}\n"
                + "    B3 -->|Si| B4[anterior = actual; actual = actual.siguiente]\n"
                + "    B4 --> B3\n"
                + "    B3 -->|No| B5{" + Mermaid.etiqueta("actual == null?") + "}\n"
                + "    B5 -->|Si| B6[retornar false]\n"
                + "    B5 -->|No| B7{" + Mermaid.etiqueta("anterior == null?") + "}\n"
                + "    B7 -->|Si: era la cabeza| B8[cabeza = actual.siguiente]\n"
                + "    B7 -->|No| B9[" + Mermaid.etiqueta("anterior.siguiente = actual.siguiente") + "]\n"
                + "    B8 --> B10[si actual era el ultimo: ultimo = anterior]\n    B9 --> B10\n"
                + "    B10 --> B11[tamanio--; retornar true]\n"
                + "    end\n";
        return new Diagrama("lista", "Flujograma 4: Lista enlazada",
                "Insertar al final es O(1) gracias al puntero al ultimo nodo; eliminar recorre con dos referencias para reenlazar.",
                m, false);
    }

    // ------------------------------------------------------------------
    // 5. BST (dinamico: estructura real y camino de busqueda)
    // ------------------------------------------------------------------

    public static <K extends Comparable<K>, V> Diagrama bst(ArbolBST<K, V> arbol, K claveBuscada) {
        StringBuilder m = new StringBuilder("flowchart TD\n");
        m.append("    subgraph ALGORITMO_DE_BUSQUEDA\n");
        m.append("    A1([buscar clave]) --> A2[actual = raiz]\n");
        m.append("    A2 --> A3{").append(Mermaid.etiqueta("actual == null?")).append("}\n");
        m.append("    A3 -->|Si| A4[No encontrado]\n");
        m.append("    A3 -->|No| A5{").append(Mermaid.etiqueta("clave == actual.clave?")).append("}\n");
        m.append("    A5 -->|Si| A6[Encontrado]\n");
        m.append("    A5 -->|No| A7{").append(Mermaid.etiqueta("clave < actual.clave?")).append("}\n");
        m.append("    A7 -->|Si| A8[actual = izquierdo]\n");
        m.append("    A7 -->|No| A9[actual = derecho]\n");
        m.append("    A8 --> A3\n    A9 --> A3\n");
        m.append("    end\n");

        m.append("    subgraph ARBOL_ACTUAL\n");
        if (arbol.estaVacio()) {
            m.append("    vacio[").append(Mermaid.etiqueta("Arbol vacio")).append("]\n");
        } else {
            agregarNodos(arbol.getRaiz(), m, 0);
            if (arbol.altura() > MAX_NIVELES_BST) {
                m.append("    corte[").append(Mermaid.etiqueta("Se muestran los primeros " + MAX_NIVELES_BST
                        + " niveles de " + arbol.altura())).append("]\n");
            }
        }
        m.append("    end\n");

        if (claveBuscada != null && !arbol.estaVacio()) {
            ListaEnlazada<K> camino = arbol.caminoDeBusqueda(claveBuscada);
            m.append("    classDef camino fill:#ffd966,stroke:#b8860b,stroke-width:2px\n");
            int nivel = 0;
            for (Nodo<K> n = camino.getCabeza(); n != null && nivel < MAX_NIVELES_BST; n = n.siguiente, nivel++) {
                m.append("    class ").append(Mermaid.id(n.dato)).append(" camino\n");
            }
        }
        String detalle = "Arbol real con " + arbol.contarNodos() + " nodos y altura " + arbol.altura() + "."
                + (claveBuscada != null ? " En amarillo, el camino para buscar " + claveBuscada + "." : "");
        return new Diagrama("bst", "Flujograma 5: Arbol binario de busqueda", detalle, m.toString(), true);
    }

    /** Niveles del BST que se dibujan; con miles de nodos el diagrama seria ilegible. */
    private static final int MAX_NIVELES_BST = 5;

    private static <K extends Comparable<K>, V> void agregarNodos(NodoArbol<K, V> nodo, StringBuilder m, int nivel) {
        if (nivel >= MAX_NIVELES_BST) {
            return;
        }
        String id = Mermaid.id(nodo.getClave());
        m.append("    ").append(id).append("((").append(Mermaid.etiqueta(nodo.getClave())).append("))\n");
        boolean ultimoNivel = nivel + 1 >= MAX_NIVELES_BST;
        if (nodo.getIzquierdo() != null && !ultimoNivel) {
            m.append("    ").append(id).append(" -->|menor| ").append(Mermaid.id(nodo.getIzquierdo().getClave())).append('\n');
            agregarNodos(nodo.getIzquierdo(), m, nivel + 1);
        }
        if (nodo.getDerecho() != null && !ultimoNivel) {
            m.append("    ").append(id).append(" -->|mayor| ").append(Mermaid.id(nodo.getDerecho().getClave())).append('\n');
            agregarNodos(nodo.getDerecho(), m, nivel + 1);
        }
    }

    // ------------------------------------------------------------------
    // Grafo, 6. BFS y 7. DFS (dinamicos)
    // ------------------------------------------------------------------

    /** Representacion visual del grafo; si se pasa un ciclo, sus aristas se resaltan. */
    public static <T> Diagrama grafo(Grafo<T> grafo, ListaEnlazada<T> ciclo) {
        return grafo(grafo, ciclo, "grafo");
    }

    /** Igual que el anterior, pero guardando con otro nombre de archivo (ej. el grafo de prueba con ciclo). */
    public static <T> Diagrama grafo(Grafo<T> grafo, ListaEnlazada<T> ciclo, String nombreArchivo) {
        StringBuilder m = new StringBuilder("flowchart LR\n");
        int numeroArista = 0;
        StringBuilder estiloCiclo = new StringBuilder();
        for (Nodo<Vertice<T>> v = grafo.getVertices().getCabeza(); v != null; v = v.siguiente) {
            String origen = Mermaid.id(v.dato.getDato());
            m.append("    ").append(origen).append("[").append(Mermaid.etiqueta(v.dato.getDato())).append("]\n");
            for (Nodo<Vertice<T>> a = v.dato.getAdyacentes().getCabeza(); a != null; a = a.siguiente) {
                m.append("    ").append(origen).append(" --> ").append(Mermaid.id(a.dato.getDato())).append('\n');
                if (esAristaDeCiclo(ciclo, v.dato.getDato(), a.dato.getDato())) {
                    estiloCiclo.append("    linkStyle ").append(numeroArista).append(" stroke:#d00,stroke-width:3px\n");
                }
                numeroArista++;
            }
        }
        m.append(estiloCiclo);
        String detalle = grafo.cantidadVertices() + " asignaturas y " + grafo.cantidadAristas()
                + " prerrequisitos. Cada flecha A --> B significa que A es prerrequisito de B."
                + (ciclo != null && !ciclo.estaVacia() ? " En rojo, la dependencia circular encontrada." : "");
        return new Diagrama(nombreArchivo, nombreArchivo.equals("grafo") ? "Grafo de prerrequisitos" : "Grafo de prueba con ciclo", detalle, m.toString(), true);
    }

    private static <T> boolean esAristaDeCiclo(ListaEnlazada<T> ciclo, T origen, T destino) {
        if (ciclo == null) {
            return false;
        }
        for (Nodo<T> n = ciclo.getCabeza(); n != null && n.siguiente != null; n = n.siguiente) {
            if (n.dato.equals(origen) && n.siguiente.dato.equals(destino)) {
                return true;
            }
        }
        return false;
    }

    public static <T> Diagrama bfs(ResultadoRecorrido<T> resultado) {
        String algoritmo = "flowchart TD\n"
                + "    subgraph ALGORITMO_BFS\n"
                + "    A1([Inicio]) --> A2[Marcar y encolar el vertice inicial]\n"
                + "    A2 --> A3{" + Mermaid.etiqueta("Cola vacia?") + "}\n"
                + "    A3 -->|Si| A4([Fin])\n"
                + "    A3 -->|No| A5[Desencolar y visitar]\n"
                + "    A5 --> A6[" + Mermaid.etiqueta("Recorrer su lista de adyacencia") + "]\n"
                + "    A6 --> A7[" + Mermaid.etiqueta("Marcar y encolar los vecinos no visitados") + "]\n"
                + "    A7 --> A3\n"
                + "    end\n";
        return new Diagrama("bfs", "Flujograma 6: Grafo + BFS",
                "BFS desde " + resultado.getOrigen() + " usando la Cola propia. Orden de visita: "
                        + resultado.ordenComoTexto() + ".",
                algoritmo + trazaComoDiagrama(resultado, "EJECUCION_BFS"), true);
    }

    public static <T> Diagrama dfs(ResultadoRecorrido<T> resultado) {
        String algoritmo = "flowchart TD\n"
                + "    subgraph ALGORITMO_DFS\n"
                + "    A1([Inicio]) --> A2[Apilar el vertice inicial]\n"
                + "    A2 --> A3{" + Mermaid.etiqueta("Pila vacia?") + "}\n"
                + "    A3 -->|Si| A4([Fin])\n"
                + "    A3 -->|No| A5[Desapilar]\n"
                + "    A5 --> A6{" + Mermaid.etiqueta("Ya visitado?") + "}\n"
                + "    A6 -->|Si| A3\n"
                + "    A6 -->|No| A7[Marcar y visitar]\n"
                + "    A7 --> A8[" + Mermaid.etiqueta("Apilar los vecinos no visitados") + "]\n"
                + "    A8 --> A3\n"
                + "    end\n";
        return new Diagrama("dfs", "Flujograma 7: Grafo + DFS",
                "DFS desde " + resultado.getOrigen() + " usando la Pila propia. Orden de visita: "
                        + resultado.ordenComoTexto() + ".",
                algoritmo + trazaComoDiagrama(resultado, "EJECUCION_DFS"), true);
    }

    /** Dibuja los pasos registrados durante el recorrido como una cadena de cajas. */
    private static <T> String trazaComoDiagrama(ResultadoRecorrido<T> resultado, String nombre) {
        StringBuilder m = new StringBuilder("    subgraph " + nombre + "\n    direction TB\n");
        int paso = 0;
        for (Nodo<String> n = resultado.getTraza().getCabeza(); n != null && paso < MAX_PASOS; n = n.siguiente) {
            m.append("    P").append(paso).append("[").append(Mermaid.etiqueta((paso + 1) + ". " + n.dato)).append("]\n");
            if (paso > 0) {
                m.append("    P").append(paso - 1).append(" --> P").append(paso).append('\n');
            }
            paso++;
        }
        if (resultado.getTraza().tamanio() > MAX_PASOS) {
            m.append("    P").append(paso).append("[").append(Mermaid.etiqueta("... "
                    + (resultado.getTraza().tamanio() - MAX_PASOS) + " pasos mas")).append("]\n");
            m.append("    P").append(paso - 1).append(" --> P").append(paso).append('\n');
        }
        return m.append("    end\n").toString();
    }
}
