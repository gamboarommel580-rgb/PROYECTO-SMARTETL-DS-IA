package algoritmos;

import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.Pila;
import estructuras.Vertice;

/**
 * Busqueda en profundidad (DFS) con la pila propia del proyecto.
 *
 * Avanza por un camino lo mas lejos posible antes de retroceder. Se marca el
 * vertice al desapilarlo; si ya estaba visitado se descarta. Los vecinos se
 * apilan en orden inverso para que el primero de la lista de adyacencia sea
 * el primero en visitarse. Complejidad O(V + A).
 */
public class DFS {

    /** Recorre en profundidad desde el origen y registra la traza de la pila. */
    public static <T> ResultadoRecorrido<T> recorrer(Grafo<T> grafo, T origen) {
        ResultadoRecorrido<T> resultado = new ResultadoRecorrido<>("DFS", origen);
        Vertice<T> inicio = grafo.buscarVertice(origen);
        if (inicio == null) {
            resultado.registrarPaso("El vertice " + origen + " no existe");
            return resultado;
        }

        grafo.reiniciarMarcas();
        Pila<Vertice<T>> pila = new Pila<>();
        pila.apilar(inicio);
        resultado.registrarPaso("Apilar " + origen + " | pila=" + pila.contenido());

        while (!pila.estaVacia()) {
            Vertice<T> actual = pila.desapilar();
            if (actual.isVisitado()) {
                resultado.registrarPaso("Desapilar " + actual + " (ya visitado, se descarta) | pila="
                        + pila.contenido());
                continue;
            }
            actual.setVisitado(true);
            resultado.visitar(actual.getDato());
            resultado.registrarPaso("Desapilar y visitar " + actual + " | pila=" + pila.contenido());

            // Pasar los vecinos por una pila auxiliar invierte su orden
            Pila<Vertice<T>> auxiliar = new Pila<>();
            for (Nodo<Vertice<T>> n = actual.getAdyacentes().getCabeza(); n != null; n = n.siguiente) {
                if (!n.dato.isVisitado()) {
                    auxiliar.apilar(n.dato);
                }
            }
            while (!auxiliar.estaVacia()) {
                Vertice<T> vecino = auxiliar.desapilar();
                pila.apilar(vecino);
                resultado.registrarPaso("Apilar " + vecino + " (vecino de " + actual + ") | pila="
                        + pila.contenido());
            }
        }
        resultado.registrarPaso("Pila vacia: fin del recorrido");
        return resultado;
    }

    /**
     * Busca una dependencia circular (por ejemplo A -> B -> C -> A).
     *
     * Usa tres colores: BLANCO (sin visitar), GRIS (en el camino actual) y NEGRO
     * (terminado). Si desde un vertice GRIS se llega a otro GRIS, hay una arista
     * hacia atras y por lo tanto un ciclo. Esta version es recursiva: la pila de
     * llamadas guarda el camino, y ademas se lleva en una lista para poder mostrarlo.
     *
     * @return el ciclo encontrado (empieza y termina en el mismo vertice) o lista vacia
     */
    public static <T> ListaEnlazada<T> detectarCiclo(Grafo<T> grafo) {
        grafo.reiniciarMarcas();
        ListaEnlazada<Vertice<T>> camino = new ListaEnlazada<>();

        for (Nodo<Vertice<T>> n = grafo.getVertices().getCabeza(); n != null; n = n.siguiente) {
            if (n.dato.getEstado() == Vertice.BLANCO) {
                ListaEnlazada<T> ciclo = buscarCiclo(n.dato, camino);
                if (!ciclo.estaVacia()) {
                    return ciclo;
                }
            }
        }
        return new ListaEnlazada<>();
    }

    private static <T> ListaEnlazada<T> buscarCiclo(Vertice<T> vertice, ListaEnlazada<Vertice<T>> camino) {
        vertice.setEstado(Vertice.GRIS);
        camino.insertarInicio(vertice);   // el camino funciona como pila: el mas reciente al inicio

        for (Nodo<Vertice<T>> n = vertice.getAdyacentes().getCabeza(); n != null; n = n.siguiente) {
            Vertice<T> vecino = n.dato;
            if (vecino.getEstado() == Vertice.GRIS) {
                return extraerCiclo(camino, vecino);
            }
            if (vecino.getEstado() == Vertice.BLANCO) {
                ListaEnlazada<T> ciclo = buscarCiclo(vecino, camino);
                if (!ciclo.estaVacia()) {
                    return ciclo;
                }
            }
        }

        vertice.setEstado(Vertice.NEGRO);
        camino.eliminarInicio();
        return new ListaEnlazada<>();
    }

    /** Arma el ciclo desde el vertice repetido hasta el actual, en el orden de las aristas. */
    private static <T> ListaEnlazada<T> extraerCiclo(ListaEnlazada<Vertice<T>> camino, Vertice<T> repetido) {
        ListaEnlazada<T> ciclo = new ListaEnlazada<>();
        ciclo.insertarInicio(repetido.getDato());
        for (Nodo<Vertice<T>> n = camino.getCabeza(); n != null; n = n.siguiente) {
            ciclo.insertarInicio(n.dato.getDato());
            if (n.dato == repetido) {
                break;
            }
        }
        return ciclo;
    }
}
