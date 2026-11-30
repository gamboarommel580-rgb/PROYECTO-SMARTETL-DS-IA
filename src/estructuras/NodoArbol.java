package estructuras;

/**
 * Nodo del arbol binario de busqueda.
 * Guarda una clave (para comparar), el valor asociado y sus dos hijos.
 */
public class NodoArbol<K extends Comparable<K>, V> {

    K clave;
    V valor;
    NodoArbol<K, V> izquierdo;
    NodoArbol<K, V> derecho;

    public NodoArbol(K clave, V valor) {
        this.clave = clave;
        this.valor = valor;
    }

    public K getClave() {
        return clave;
    }

    public V getValor() {
        return valor;
    }

    public NodoArbol<K, V> getIzquierdo() {
        return izquierdo;
    }

    public NodoArbol<K, V> getDerecho() {
        return derecho;
    }

    public boolean esHoja() {
        return izquierdo == null && derecho == null;
    }
}
