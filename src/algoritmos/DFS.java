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
     * Marco de la pila del DFS de ciclos: el vertice y el proximo vecino que falta revisar.
     * Es lo mismo que guardaria la pila de llamadas en una version recursiva.
     */
    private static class Marco<T> {
        final Vertice<T> vertice;
        Nodo<Vertice<T>> siguienteVecino;

        Marco(Vertice<T> vertice) {
            this.vertice = vertice;
            this.siguienteVecino = vertice.getAdyacentes().getCabeza();
        }
    }

    /**
     * Busca una dependencia circular (por ejemplo A -> B -> C -> A).
     *
     * Usa tres colores: BLANCO (sin visitar), GRIS (en el camino actual) y NEGRO
     * (terminado). Si desde un vertice GRIS se llega a otro GRIS, hay una arista
     * hacia atras y por lo tanto un ciclo.
     *
     * Es iterativo con la pila propia: cada marco recuerda por que vecino iba, asi
     * funciona igual en grafos de miles de vertices sin desbordar la pila de llamadas.
     * La lista "camino" guarda el recorrido actual para poder mostrar el ciclo.
     *
     * @return el ciclo encontrado (empieza y termina en el mismo vertice) o lista vacia
     */
    public static <T> ListaEnlazada<T> detectarCiclo(Grafo<T> grafo) {
        grafo.reiniciarMarcas();
        ListaEnlazada<Vertice<T>> camino = new ListaEnlazada<>();

        for (Nodo<Vertice<T>> n = grafo.getVertices().getCabeza(); n != null; n = n.siguiente) {
            if (n.dato.getEstado() != Vertice.BLANCO) {
                continue;
            }
            Pila<Marco<T>> pila = new Pila<>();
            n.dato.setEstado(Vertice.GRIS);
            camino.insertarInicio(n.dato);
            pila.apilar(new Marco<>(n.dato));

            while (!pila.estaVacia()) {
                Marco<T> marco = pila.cima();
                if (marco.siguienteVecino == null) {
                    // Ya se revisaron todos sus vecinos: el vertice termina
                    marco.vertice.setEstado(Vertice.NEGRO);
                    camino.eliminarInicio();
                    pila.desapilar();
                    continue;
                }
                Vertice<T> vecino = marco.siguienteVecino.dato;
                marco.siguienteVecino = marco.siguienteVecino.siguiente;

                if (vecino.getEstado() == Vertice.GRIS) {
                    return extraerCiclo(camino, vecino);
                }
                if (vecino.getEstado() == Vertice.BLANCO) {
                    vecino.setEstado(Vertice.GRIS);
                    camino.insertarInicio(vecino);   // el mas reciente queda al inicio
                    pila.apilar(new Marco<>(vecino));
                }
            }
        }
        return new ListaEnlazada<>();
    }

    /**
     * Ruta entre dos vertices encontrada con DFS.
     *
     * Usa la misma pila de marcos que la deteccion de ciclos: en todo momento la
     * pila guarda el camino desde el origen (abajo) hasta el vertice actual (cima).
     * Cuando la cima es el destino, desapilar todo da la ruta al reves, por eso
     * cada vertice se inserta al inicio de la lista.
     * A diferencia de BFS, la ruta no tiene por que ser la mas corta.
     *
     * @return la ruta desde origen hasta destino, o una lista vacia si no hay ruta
     */
    public static <T> ListaEnlazada<T> ruta(Grafo<T> grafo, T origen, T destino) {
        ListaEnlazada<T> camino = new ListaEnlazada<>();
        Vertice<T> inicio = grafo.buscarVertice(origen);
        Vertice<T> fin = grafo.buscarVertice(destino);
        if (inicio == null || fin == null) {
            return camino;
        }

        grafo.reiniciarMarcas();
        Pila<Marco<T>> pila = new Pila<>();
        inicio.setVisitado(true);
        pila.apilar(new Marco<>(inicio));

        while (!pila.estaVacia() && pila.cima().vertice != fin) {
            Marco<T> marco = pila.cima();
            if (marco.siguienteVecino == null) {
                pila.desapilar();   // sin salida por aqui: retroceder
                continue;
            }
            Vertice<T> vecino = marco.siguienteVecino.dato;
            marco.siguienteVecino = marco.siguienteVecino.siguiente;
            if (!vecino.isVisitado()) {
                vecino.setVisitado(true);
                pila.apilar(new Marco<>(vecino));
            }
        }

        while (!pila.estaVacia()) {
            camino.insertarInicio(pila.desapilar().vertice.getDato());
        }
        return camino;
    }

    /**
     * Orden valido para cursar las asignaturas (orden topologico).
     *
     * Hace un DFS por cada vertice sin visitar. Cuando un vertice termina (ya
     * reviso todos sus vecinos) se apila en "terminados". Al desapilar esa pila
     * sale primero lo que no depende de nada, asi cada prerrequisito queda antes
     * de las asignaturas que lo necesitan. Si aparece una arista hacia un vertice
     * GRIS hay un ciclo y no existe un orden valido. Complejidad O(V + A).
     *
     * @return el orden topologico, o una lista vacia si el grafo tiene un ciclo
     */
    public static <T> ListaEnlazada<T> ordenTopologico(Grafo<T> grafo) {
        grafo.reiniciarMarcas();
        Pila<T> terminados = new Pila<>();

        for (Nodo<Vertice<T>> n = grafo.getVertices().getCabeza(); n != null; n = n.siguiente) {
            if (n.dato.getEstado() != Vertice.BLANCO) {
                continue;
            }
            Pila<Marco<T>> pila = new Pila<>();
            n.dato.setEstado(Vertice.GRIS);
            pila.apilar(new Marco<>(n.dato));

            while (!pila.estaVacia()) {
                Marco<T> marco = pila.cima();
                if (marco.siguienteVecino == null) {
                    marco.vertice.setEstado(Vertice.NEGRO);
                    terminados.apilar(marco.vertice.getDato());
                    pila.desapilar();
                    continue;
                }
                Vertice<T> vecino = marco.siguienteVecino.dato;
                marco.siguienteVecino = marco.siguienteVecino.siguiente;
                if (vecino.getEstado() == Vertice.GRIS) {
                    return new ListaEnlazada<>();   // hay ciclo: no existe orden valido
                }
                if (vecino.getEstado() == Vertice.BLANCO) {
                    vecino.setEstado(Vertice.GRIS);
                    pila.apilar(new Marco<>(vecino));
                }
            }
        }

        ListaEnlazada<T> orden = new ListaEnlazada<>();
        while (!terminados.estaVacia()) {
            orden.insertarFinal(terminados.desapilar());
        }
        return orden;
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
