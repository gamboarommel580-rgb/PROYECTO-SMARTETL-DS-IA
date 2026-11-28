package algoritmos;

import estructuras.ListaEnlazada;
import estructuras.ListaSecuencial;
import estructuras.Nodo;

import java.util.Comparator;
import java.util.function.Function;

/**
 * Algoritmos de busqueda sobre las estructuras propias.
 * Cada metodo cuenta las comparaciones para poder compararlos en la defensa.
 */
public class Busqueda {

    /**
     * Busqueda secuencial en una lista enlazada: revisa nodo por nodo desde la cabeza.
     * Complejidad O(n). No necesita que la lista este ordenada.
     *
     * @param obtenerClave funcion que extrae la clave del elemento (ej. Estudiante::getId)
     */
    public static <T, K> ResultadoBusqueda<T> secuencial(ListaEnlazada<T> lista, K claveBuscada,
                                                        Function<T, K> obtenerClave) {
        int comparaciones = 0;
        int posicion = 0;
        for (Nodo<T> actual = lista.getCabeza(); actual != null; actual = actual.siguiente) {
            comparaciones++;
            if (obtenerClave.apply(actual.dato).equals(claveBuscada)) {
                return new ResultadoBusqueda<>(actual.dato, posicion, comparaciones);
            }
            posicion++;
        }
        return new ResultadoBusqueda<>(null, -1, comparaciones);
    }

    /**
     * Busqueda binaria en una lista secuencial ORDENADA por la misma clave.
     * En cada paso descarta la mitad del rango: O(log n).
     * Requiere acceso directo por indice, por eso usa la lista secuencial y no la enlazada.
     */
    public static <T, K extends Comparable<K>> ResultadoBusqueda<T> binaria(ListaSecuencial<T> listaOrdenada,
                                                                          K claveBuscada,
                                                                          Function<T, K> obtenerClave) {
        int inicio = 0;
        int fin = listaOrdenada.tamanio() - 1;
        int comparaciones = 0;

        while (inicio <= fin) {
            int medio = inicio + (fin - inicio) / 2;
            T elementoMedio = listaOrdenada.obtener(medio);
            int resultado = claveBuscada.compareTo(obtenerClave.apply(elementoMedio));
            comparaciones++;

            if (resultado == 0) {
                return new ResultadoBusqueda<>(elementoMedio, medio, comparaciones);
            } else if (resultado < 0) {
                fin = medio - 1;
            } else {
                inicio = medio + 1;
            }
        }
        return new ResultadoBusqueda<>(null, -1, comparaciones);
    }

    /** Comprueba si una lista secuencial esta ordenada segun el comparador. */
    public static <T> boolean estaOrdenada(ListaSecuencial<T> lista, Comparator<T> comparador) {
        for (int i = 1; i < lista.tamanio(); i++) {
            if (comparador.compare(lista.obtener(i - 1), lista.obtener(i)) > 0) {
                return false;
            }
        }
        return true;
    }
}
