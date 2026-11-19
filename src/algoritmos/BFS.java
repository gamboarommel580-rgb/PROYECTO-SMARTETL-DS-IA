package algoritmos;

import estructuras.Cola;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.Pila;
import estructuras.Vertice;

/**
 * Búsqueda en anchura (BFS) con la cola propia del proyecto.
 *
 * Visita el origen, luego todos sus vecinos directos, luego los vecinos de esos
 * vecinos, y así por niveles. Cada vértice se marca como visitado al encolarlo
 * para no encolarlo dos veces. Complejidad O(V + A).
 */
public class BFS {

    /** Recorre el grafo por niveles desde el origen y registra la traza de la cola. */
    public static <T> ResultadoRecorrido<T> recorrer(Grafo<T> grafo, T origen) {
        ResultadoRecorrido<T> resultado = new ResultadoRecorrido<>("BFS", origen);
        Vertice<T> inicio = grafo.buscarVertice(origen);
        if (inicio == null) {
            resultado.registrarPaso("El vertice " + origen + " no existe");
            return resultado;
        }

        grafo.reiniciarMarcas();
        Cola<Vertice<T>> cola = new Cola<>();
        inicio.setVisitado(true);
        cola.encolar(inicio);
        resultado.registrarPaso("Encolar " + origen + " | cola=" + cola.contenido());

        while (!cola.estaVacia()) {
            Vertice<T> actual = cola.desencolar();
            resultado.visitar(actual.getDato());
            resultado.registrarPaso("Desencolar y visitar " + actual + " | cola=" + cola.contenido());

            for (Nodo<Vertice<T>> n = actual.getAdyacentes().getCabeza(); n != null; n = n.siguiente) {
                Vertice<T> vecino = n.dato;
                if (!vecino.isVisitado()) {
                    vecino.setVisitado(true);
                    vecino.setPadre(actual);
                    cola.encolar(vecino);
                    resultado.registrarPaso("Encolar " + vecino + " (vecino de " + actual + ") | cola="
                            + cola.contenido());
                }
            }
        }
        resultado.registrarPaso("Cola vacia: fin del recorrido");
        return resultado;
    }

    /**
     * Ruta más corta (en número de aristas) entre dos vértices.
     * BFS guarda en cada vértice quién lo descubrió (padre); al llegar al destino
     * se recorren los padres hacia atrás y se apilan para invertir el orden.
     *
     * @return la ruta desde origen hasta destino, o una lista vacía si no hay ruta
     */
    public static <T> ListaEnlazada<T> ruta(Grafo<T> grafo, T origen, T destino) {
        ListaEnlazada<T> camino = new ListaEnlazada<>();
        Vertice<T> verticeDestino = grafo.buscarVertice(destino);
        if (verticeDestino == null || grafo.buscarVertice(origen) == null) {
            return camino;
        }

        recorrer(grafo, origen);
        if (!verticeDestino.isVisitado()) {
            return camino;
        }

        Pila<T> invertir = new Pila<>();
        for (Vertice<T> v = verticeDestino; v != null; v = v.getPadre()) {
            invertir.apilar(v.getDato());
        }
        while (!invertir.estaVacia()) {
            camino.insertarFinal(invertir.desapilar());
        }
        return camino;
    }

    /** Vértices alcanzables desde el indicado (dependientes directos e indirectos), sin incluirlo. */
    public static <T> ListaEnlazada<T> alcanzables(Grafo<T> grafo, T origen) {
        ListaEnlazada<T> orden = recorrer(grafo, origen).getOrden();
        orden.eliminarInicio();
        return orden;
    }
}
