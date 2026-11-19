package ia;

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
 * Construye los prompts que se envian a la IA con el ESTADO REAL de cada estructura.
 *
 * Privacidad: los IDs se reemplazan por alias y solo se envian codigos de asignatura
 * y conteos agregados. Nunca se envian IDs, nombres, edades ni promedios.
 */
public class GeneradorPrompt {

    private static final String ROL = "Eres un docente de Estructuras de Datos. Responde en espanol, "
            + "en un maximo de 12 lineas, refiriendote a los datos concretos que te doy y no a definiciones genericas.\n\n";

    /** Maximo de nodos que se describen en el prompt, para no enviar textos enormes. */
    private static final int MAX_NODOS_PROMPT = 60;

    /**
     * Describe el BST nodo por nodo: clave, hijo izquierdo y derecho.
     * Las claves (IDs) se reemplazan por alias E01, E02... segun su orden InOrden, asi
     * la IA ve la forma real del arbol pero no recibe ningun identificador.
     */
    public static <K extends Comparable<K>, V> String explicarArbol(ArbolBST<K, V> arbol) {
        ListaEnlazada<K> ordenadas = arbol.clavesInOrden();
        StringBuilder p = new StringBuilder(ROL);
        p.append("Explica este arbol binario de busqueda que indexa estudiantes por ID. ")
                .append("Los IDs se anonimizaron como E01, E02, ... respetando su orden.\n");
        p.append("Nodos: ").append(arbol.contarNodos())
                .append(" | altura: ").append(arbol.altura())
                .append(" | altura minima posible: ").append(arbol.alturaMinimaPosible())
                .append(" | hojas: ").append(arbol.contarHojas()).append('\n');
        p.append("Raiz: ").append(arbol.estaVacio() ? "ninguna" : alias(ordenadas, arbol.getRaiz().getClave())).append('\n');
        p.append("Estructura por niveles (nodo -> izquierdo, derecho):\n");

        if (!arbol.estaVacio()) {
            Cola<NodoArbol<K, V>> cola = new Cola<>();
            cola.encolar(arbol.getRaiz());
            int descritos = 0;
            while (!cola.estaVacia() && descritos < MAX_NODOS_PROMPT) {
                NodoArbol<K, V> nodo = cola.desencolar();
                p.append("- ").append(alias(ordenadas, nodo.getClave())).append(" -> ")
                        .append(nodo.getIzquierdo() == null ? "null" : alias(ordenadas, nodo.getIzquierdo().getClave()))
                        .append(", ")
                        .append(nodo.getDerecho() == null ? "null" : alias(ordenadas, nodo.getDerecho().getClave()))
                        .append('\n');
                if (nodo.getIzquierdo() != null) {
                    cola.encolar(nodo.getIzquierdo());
                }
                if (nodo.getDerecho() != null) {
                    cola.encolar(nodo.getDerecho());
                }
                descritos++;
            }
            if (arbol.contarNodos() > MAX_NODOS_PROMPT) {
                p.append("(se omiten ").append(arbol.contarNodos() - MAX_NODOS_PROMPT).append(" nodos)\n");
            }
        }
        p.append("\nIndica si esta balanceado o degenerado comparando la altura real con la minima, ")
                .append("cuantas comparaciones costaria en el peor caso buscar un ID y que pasaria si los IDs ")
                .append("se insertaran ya ordenados.");
        return p.toString();
    }

    /** Alias E01, E02... segun la posicion de la clave en el recorrido InOrden. */
    private static <K> String alias(ListaEnlazada<K> ordenadas, K clave) {
        return String.format("E%02d", ordenadas.posicionDe(clave) + 1);
    }

    /** Describe el grafo con su lista de adyacencia y el resultado de la busqueda de ciclos. */
    public static <T> String explicarGrafo(Grafo<T> grafo, ListaEnlazada<T> ciclo) {
        StringBuilder p = new StringBuilder(ROL);
        p.append("Explica este grafo dirigido de prerrequisitos de una malla curricular. ")
                .append("La arista A -> B significa que A es prerrequisito de B.\n");
        p.append("Vertices: ").append(grafo.cantidadVertices())
                .append(" | aristas: ").append(grafo.cantidadAristas()).append('\n');
        p.append("Lista de adyacencia:\n").append(grafo.conexiones());
        p.append("Ciclo detectado: ").append(ciclo == null || ciclo.estaVacia() ? "ninguno" : texto(ciclo)).append('\n');
        p.append("\nSenala que asignaturas no tienen prerrequisitos, cuales son las mas criticas (de las que dependen ")
                .append("mas materias) y que significaria un ciclo para un estudiante.");
        return p.toString();
    }

    /** Solo envia los conteos agregados de errores, nunca los registros. */
    public static String analizarErrores(Transform t) {
        StringBuilder p = new StringBuilder(ROL);
        p.append("Analiza los resultados de validacion de un proceso ETL de datos academicos.\n");
        p.append("Registros procesados: ").append(t.getProcesados()).append('\n');
        p.append("Registros validos: ").append(t.getValidos()).append('\n');
        p.append("Total de errores: ").append(t.getErrores().tamanio()).append('\n');
        for (Nodo<ConteoError> n = t.getEstadisticas().getCabeza(); n != null; n = n.siguiente) {
            p.append(n.dato.getMotivo()).append(": ").append(n.dato.getCantidad()).append('\n');
        }
        p.append("\nInterpreta los patrones, indica que porcentaje de los datos se descarto ")
                .append("y propone dos mejoras para la fuente de datos.");
        return p.toString();
    }

    /** Pide a la IA un flujograma Mermaid a partir de la traza real de un proceso. */
    public static String flujogramaDesdeTraza(String proceso, ListaEnlazada<String> traza) {
        StringBuilder p = new StringBuilder();
        p.append("Genera SOLO un diagrama Mermaid (flowchart TD), sin texto adicional, que represente el proceso ")
                .append(proceso).append(" a partir de esta traza real de ejecucion. ")
                .append("Muestra las decisiones como rombos y el contenido de la estructura en cada paso.\n\n");
        for (Nodo<String> n = traza.getCabeza(); n != null; n = n.siguiente) {
            p.append(n.dato).append('\n');
        }
        return p.toString();
    }

    private static <T> String texto(ListaEnlazada<T> lista) {
        StringBuilder sb = new StringBuilder();
        for (Nodo<T> n = lista.getCabeza(); n != null; n = n.siguiente) {
            sb.append(sb.length() == 0 ? "" : " -> ").append(n.dato);
        }
        return sb.toString();
    }

    /** Asignaturas sin prerrequisitos (nadie apunta a ellas). Lo usa tambien la explicacion local. */
    public static <T> ListaEnlazada<T> sinPrerrequisitos(Grafo<T> grafo) {
        ListaEnlazada<T> resultado = new ListaEnlazada<>();
        for (Nodo<Vertice<T>> v = grafo.getVertices().getCabeza(); v != null; v = v.siguiente) {
            if (grafo.predecesores(v.dato.getDato()).estaVacia()) {
                resultado.insertarFinal(v.dato.getDato());
            }
        }
        return resultado;
    }
}
