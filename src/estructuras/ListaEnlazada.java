package estructuras;

import java.util.Objects;

/**
 * Lista simplemente enlazada genérica.
 *
 * Guarda los registros válidos del ETL y las listas de adyacencia del grafo.
 * Mantiene un puntero al último nodo para que insertar al final sea O(1).
 */
public class ListaEnlazada<T> {

    /** Primer nodo; es null cuando la lista está vacía. */
    private Nodo<T> cabeza;

    /** Último nodo; permite insertar al final sin recorrer la lista. */
    private Nodo<T> ultimo;

    /** Cantidad de elementos almacenados. */
    private int tamanio;

    /** Inserta un elemento al inicio. O(1). */
    public void insertarInicio(T dato) {
        Nodo<T> nuevoNodo = new Nodo<>(dato);
        nuevoNodo.siguiente = cabeza;
        cabeza = nuevoNodo;
        if (ultimo == null) {
            ultimo = nuevoNodo;
        }
        tamanio++;
    }

    /** Inserta un elemento al final usando el puntero al último nodo. O(1). */
    public void insertarFinal(T dato) {
        Nodo<T> nuevoNodo = new Nodo<>(dato);
        if (cabeza == null) {
            cabeza = nuevoNodo;
        } else {
            ultimo.siguiente = nuevoNodo;
        }
        ultimo = nuevoNodo;
        tamanio++;
    }

    /** Elimina y retorna el primer elemento; null si la lista está vacía. O(1). */
    public T eliminarInicio() {
        if (cabeza == null) {
            return null;
        }
        T datoEliminado = cabeza.dato;
        cabeza = cabeza.siguiente;
        if (cabeza == null) {
            ultimo = null;
        }
        tamanio--;
        return datoEliminado;
    }

    /**
     * Elimina la primera aparición del dato indicado.
     * Recorre con dos referencias (anterior y actual) para reenlazar los nodos. O(n).
     *
     * @return true si el dato existía y fue eliminado
     */
    public boolean eliminar(T datoBuscado) {
        Nodo<T> anterior = null;
        Nodo<T> actual = cabeza;

        while (actual != null && !Objects.equals(actual.dato, datoBuscado)) {
            anterior = actual;
            actual = actual.siguiente;
        }
        if (actual == null) {
            return false;
        }

        if (anterior == null) {
            cabeza = actual.siguiente;
        } else {
            anterior.siguiente = actual.siguiente;
        }
        if (actual == ultimo) {
            ultimo = anterior;
        }
        tamanio--;
        return true;
    }

    /**
     * Retorna el elemento de la posición indicada (empezando en 0).
     * Debe recorrer desde la cabeza: O(n).
     */
    public T obtener(int posicion) {
        if (posicion < 0 || posicion >= tamanio) {
            throw new IndexOutOfBoundsException("Posicion fuera de rango: " + posicion);
        }
        Nodo<T> actual = cabeza;
        for (int i = 0; i < posicion; i++) {
            actual = actual.siguiente;
        }
        return actual.dato;
    }

    /** Indica si la lista contiene el dato (búsqueda secuencial). O(n). */
    public boolean contiene(T datoBuscado) {
        return posicionDe(datoBuscado) >= 0;
    }

    /** Retorna la posición de la primera aparición del dato, o -1 si no existe. O(n). */
    public int posicionDe(T datoBuscado) {
        int posicion = 0;
        for (Nodo<T> actual = cabeza; actual != null; actual = actual.siguiente) {
            if (Objects.equals(actual.dato, datoBuscado)) {
                return posicion;
            }
            posicion++;
        }
        return -1;
    }

    /** Copia los elementos en una lista secuencial (arreglo), útil para ordenar. */
    public ListaSecuencial<T> aListaSecuencial() {
        ListaSecuencial<T> copia = new ListaSecuencial<>();
        for (Nodo<T> actual = cabeza; actual != null; actual = actual.siguiente) {
            copia.insertar(actual.dato);
        }
        return copia;
    }

    /** Elimina todos los elementos. */
    public void vaciar() {
        cabeza = null;
        ultimo = null;
        tamanio = 0;
    }

    /** Retorna la cantidad de elementos. */
    public int tamanio() {
        return tamanio;
    }

    /** Indica si la lista no tiene elementos. */
    public boolean estaVacia() {
        return cabeza == null;
    }

    /** Retorna el primer nodo, para recorrer la lista desde otras clases. */
    public Nodo<T> getCabeza() {
        return cabeza;
    }

    /** Imprime todos los elementos, uno por línea, desde la cabeza. */
    public void mostrar() {
        for (Nodo<T> actual = cabeza; actual != null; actual = actual.siguiente) {
            System.out.println(actual.dato);
        }
    }
}
