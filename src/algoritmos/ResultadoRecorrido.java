package algoritmos;

import estructuras.ListaEnlazada;
import estructuras.Nodo;

/**
 * Resultado de un BFS o DFS: el orden de visita y la traza de pasos.
 * La traza registra cada operación sobre la cola o la pila durante la ejecución;
 * con ella la capa de IA genera el flujograma dinámico del recorrido.
 */
public class ResultadoRecorrido<T> {

    private final String algoritmo;
    private final T origen;
    private final ListaEnlazada<T> orden = new ListaEnlazada<>();
    private final ListaEnlazada<String> traza = new ListaEnlazada<>();

    public ResultadoRecorrido(String algoritmo, T origen) {
        this.algoritmo = algoritmo;
        this.origen = origen;
    }

    void visitar(T dato) {
        orden.insertarFinal(dato);
    }

    void registrarPaso(String paso) {
        traza.insertarFinal(paso);
    }

    public String getAlgoritmo() {
        return algoritmo;
    }

    public T getOrigen() {
        return origen;
    }

    public ListaEnlazada<T> getOrden() {
        return orden;
    }

    public ListaEnlazada<String> getTraza() {
        return traza;
    }

    /** Orden de visita en una línea: "IS101 -> IS102 -> ED201". */
    public String ordenComoTexto() {
        StringBuilder texto = new StringBuilder();
        for (Nodo<T> actual = orden.getCabeza(); actual != null; actual = actual.siguiente) {
            texto.append(texto.length() == 0 ? "" : " -> ").append(actual.dato);
        }
        return texto.toString();
    }
}
