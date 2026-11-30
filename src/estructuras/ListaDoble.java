package estructuras;

/**
 * Lista doblemente enlazada: cada nodo conoce al anterior y al siguiente,
 * asi que se puede recorrer en los dos sentidos. Sirve para el historial del
 * procesamiento ETL: agregar al final es O(1) y se puede mostrar del mas
 * reciente al mas antiguo sin invertir nada.
 */
public class ListaDoble<T> {

    /** Nodo propio de la lista doble (la clase Nodo solo tiene "siguiente"). */
    private static class NodoDoble<T> {
        T dato;
        NodoDoble<T> anterior;
        NodoDoble<T> siguiente;

        NodoDoble(T dato) {
            this.dato = dato;
        }
    }

    private NodoDoble<T> inicio;
    private NodoDoble<T> fin;
    private int tamanio;

    /** Crea una lista vacia. */
    public ListaDoble() {
        this.inicio = null;
        this.fin = null;
        this.tamanio = 0;
    }

    /** Agrega un elemento al principio de la lista. */
    public void agregarAlInicio(T dato) {
        NodoDoble<T> nuevo = new NodoDoble<>(dato);
        if (inicio == null) {
            inicio = fin = nuevo;
        } else {
            nuevo.siguiente = inicio;
            inicio.anterior = nuevo;
            inicio = nuevo;
        }
        tamanio++;
    }

    /** Agrega un elemento al final de la lista. */
    public void agregarAlFinal(T dato) {
        NodoDoble<T> nuevo = new NodoDoble<>(dato);
        if (fin == null) {
            inicio = fin = nuevo;
        } else {
            nuevo.anterior = fin;
            fin.siguiente = nuevo;
            fin = nuevo;
        }
        tamanio++;
    }

    /** Quita y devuelve el primer elemento; devuelve null si la lista esta vacia. */
    public T eliminarPrimero() {
        if (inicio == null) {
            return null;
        }
        T dato = inicio.dato;
        inicio = inicio.siguiente;
        if (inicio == null) {
            fin = null;
        } else {
            inicio.anterior = null;
        }
        tamanio--;
        return dato;
    }

    /** Quita y devuelve el ultimo elemento; devuelve null si la lista esta vacia. */
    public T eliminarUltimo() {
        if (fin == null) {
            return null;
        }
        T dato = fin.dato;
        fin = fin.anterior;
        if (fin == null) {
            inicio = null;
        } else {
            fin.siguiente = null;
        }
        tamanio--;
        return dato;
    }

    /** Devuelve el elemento de la posicion indicada (desde 0); null si no existe. */
    public T obtener(int indice) {
        if (indice < 0 || indice >= tamanio) {
            return null;
        }
        NodoDoble<T> aux;
        if (indice < tamanio / 2) {
            aux = inicio;
            for (int i = 0; i < indice; i++) {
                aux = aux.siguiente;
            }
        } else {
            aux = fin;
            for (int i = tamanio - 1; i > indice; i--) {
                aux = aux.anterior;
            }
        }
        return aux.dato;
    }

    /** Devuelve el primer elemento sin quitarlo; null si esta vacia. */
    public T primero() {
        return inicio == null ? null : inicio.dato;
    }

    /** Devuelve el ultimo elemento sin quitarlo; null si esta vacia. */
    public T ultimo() {
        return fin == null ? null : fin.dato;
    }

    /** Cantidad de elementos. */
    public int tamanio() {
        return tamanio;
    }

    /** Indica si la lista no tiene elementos. */
    public boolean estaVacia() {
        return inicio == null;
    }

    /** Contenido del primero al ultimo, por ejemplo [A, B, C]. */
    public String contenido() {
        StringBuilder texto = new StringBuilder("[");
        for (NodoDoble<T> aux = inicio; aux != null; aux = aux.siguiente) {
            texto.append(aux.dato);
            if (aux.siguiente != null) {
                texto.append(", ");
            }
        }
        return texto.append("]").toString();
    }

    /** Contenido del ultimo al primero, por ejemplo [C, B, A]. */
    public String contenidoInverso() {
        StringBuilder texto = new StringBuilder("[");
        for (NodoDoble<T> aux = fin; aux != null; aux = aux.anterior) {
            texto.append(aux.dato);
            if (aux.anterior != null) {
                texto.append(", ");
            }
        }
        return texto.append("]").toString();
    }
}
