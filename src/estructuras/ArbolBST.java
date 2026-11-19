package estructuras;

/**
 * Arbol binario de busqueda (BST) generico.
 *
 * Propiedad: para cada nodo, las claves del subarbol izquierdo son menores y las
 * del derecho son mayores. Gracias a eso, buscar, insertar y eliminar recorren
 * un solo camino desde la raiz: O(h), donde h es la altura. Si el arbol esta
 * balanceado h es aproximadamente log2(n); si las claves llegan ordenadas el
 * arbol degenera en una lista y h = n.
 *
 * En el proyecto la clave es el ID del estudiante (10 digitos). Como todos los
 * IDs tienen la misma longitud, comparar los textos equivale a comparar los numeros,
 * y no hay riesgo de desborde como al convertirlos a int.
 */
public class ArbolBST<K extends Comparable<K>, V> {

    private NodoArbol<K, V> raiz;
    private int cantidadNodos;
    private int ultimasComparaciones;

    // ------------------------------------------------------------------
    // Insercion y busqueda (iterativas: no dependen de la pila de llamadas)
    // ------------------------------------------------------------------

    /**
     * Inserta la clave bajando a la izquierda si es menor o a la derecha si es mayor.
     *
     * @return false si la clave ya existia (el BST no admite claves repetidas)
     */
    public boolean insertar(K clave, V valor) {
        NodoArbol<K, V> nuevo = new NodoArbol<>(clave, valor);
        if (raiz == null) {
            raiz = nuevo;
            cantidadNodos++;
            return true;
        }

        NodoArbol<K, V> actual = raiz;
        while (true) {
            int comparacion = clave.compareTo(actual.clave);
            if (comparacion == 0) {
                return false;
            }
            if (comparacion < 0) {
                if (actual.izquierdo == null) {
                    actual.izquierdo = nuevo;
                    break;
                }
                actual = actual.izquierdo;
            } else {
                if (actual.derecho == null) {
                    actual.derecho = nuevo;
                    break;
                }
                actual = actual.derecho;
            }
        }
        cantidadNodos++;
        return true;
    }

    /** Busca una clave y devuelve su valor, o null si no existe. Cuenta las comparaciones. */
    public V buscar(K clave) {
        ultimasComparaciones = 0;
        NodoArbol<K, V> actual = raiz;
        while (actual != null) {
            ultimasComparaciones++;
            int comparacion = clave.compareTo(actual.clave);
            if (comparacion == 0) {
                return actual.valor;
            }
            actual = comparacion < 0 ? actual.izquierdo : actual.derecho;
        }
        return null;
    }

    /** Devuelve las claves visitadas al buscar, desde la raiz (sirve para explicar y dibujar). */
    public ListaEnlazada<K> caminoDeBusqueda(K clave) {
        ListaEnlazada<K> camino = new ListaEnlazada<>();
        NodoArbol<K, V> actual = raiz;
        while (actual != null) {
            camino.insertarFinal(actual.clave);
            int comparacion = clave.compareTo(actual.clave);
            if (comparacion == 0) {
                break;
            }
            actual = comparacion < 0 ? actual.izquierdo : actual.derecho;
        }
        return camino;
    }

    public boolean contiene(K clave) {
        return buscar(clave) != null;
    }

    // ------------------------------------------------------------------
    // Eliminacion (recursiva)
    // ------------------------------------------------------------------

    /**
     * Elimina la clave considerando los tres casos:
     * 1) el nodo es hoja: se quita;
     * 2) tiene un solo hijo: el hijo ocupa su lugar;
     * 3) tiene dos hijos: se copia el sucesor inorden (el menor del subarbol derecho)
     *    y luego se elimina ese sucesor, que tiene a lo sumo un hijo.
     *
     * @return true si la clave existia
     */
    public boolean eliminar(K clave) {
        if (!contiene(clave)) {
            return false;
        }
        raiz = eliminar(raiz, clave);
        cantidadNodos--;
        return true;
    }

    private NodoArbol<K, V> eliminar(NodoArbol<K, V> nodo, K clave) {
        int comparacion = clave.compareTo(nodo.clave);
        if (comparacion < 0) {
            nodo.izquierdo = eliminar(nodo.izquierdo, clave);
            return nodo;
        }
        if (comparacion > 0) {
            nodo.derecho = eliminar(nodo.derecho, clave);
            return nodo;
        }

        // Casos 1 y 2: sin hijo izquierdo o sin hijo derecho
        if (nodo.izquierdo == null) {
            return nodo.derecho;
        }
        if (nodo.derecho == null) {
            return nodo.izquierdo;
        }

        // Caso 3: dos hijos -> sucesor inorden
        NodoArbol<K, V> sucesor = nodo.derecho;
        while (sucesor.izquierdo != null) {
            sucesor = sucesor.izquierdo;
        }
        nodo.clave = sucesor.clave;
        nodo.valor = sucesor.valor;
        nodo.derecho = eliminar(nodo.derecho, sucesor.clave);
        return nodo;
    }

    // ------------------------------------------------------------------
    // Recorridos
    // ------------------------------------------------------------------

    /**
     * InOrden (izquierdo, raiz, derecho) de forma iterativa con la pila propia:
     * se apilan los nodos mientras se baja a la izquierda; al desapilar se visita
     * el nodo y se continua por su hijo derecho. Devuelve las claves ordenadas.
     */
    public ListaEnlazada<V> inOrden() {
        ListaEnlazada<V> resultado = new ListaEnlazada<>();
        Pila<NodoArbol<K, V>> pila = new Pila<>();
        NodoArbol<K, V> actual = raiz;

        while (actual != null || !pila.estaVacia()) {
            while (actual != null) {
                pila.apilar(actual);
                actual = actual.izquierdo;
            }
            actual = pila.desapilar();
            resultado.insertarFinal(actual.valor);
            actual = actual.derecho;
        }
        return resultado;
    }

    /** Claves en InOrden; util para mostrar el orden sin imprimir los registros completos. */
    public ListaEnlazada<K> clavesInOrden() {
        ListaEnlazada<K> claves = new ListaEnlazada<>();
        clavesInOrden(raiz, claves);
        return claves;
    }

    private void clavesInOrden(NodoArbol<K, V> nodo, ListaEnlazada<K> claves) {
        if (nodo == null) {
            return;
        }
        clavesInOrden(nodo.izquierdo, claves);
        claves.insertarFinal(nodo.clave);
        clavesInOrden(nodo.derecho, claves);
    }

    /**
     * PreOrden (raiz, izquierdo, derecho), recursivo. La recursion usa la pila de
     * llamadas de Java: cada llamada pendiente queda apilada hasta que termina.
     */
    public ListaEnlazada<V> preOrden() {
        ListaEnlazada<V> resultado = new ListaEnlazada<>();
        preOrden(raiz, resultado);
        return resultado;
    }

    private void preOrden(NodoArbol<K, V> nodo, ListaEnlazada<V> resultado) {
        if (nodo == null) {
            return;
        }
        resultado.insertarFinal(nodo.valor);
        preOrden(nodo.izquierdo, resultado);
        preOrden(nodo.derecho, resultado);
    }

    /** PostOrden (izquierdo, derecho, raiz), recursivo. */
    public ListaEnlazada<V> postOrden() {
        ListaEnlazada<V> resultado = new ListaEnlazada<>();
        postOrden(raiz, resultado);
        return resultado;
    }

    private void postOrden(NodoArbol<K, V> nodo, ListaEnlazada<V> resultado) {
        if (nodo == null) {
            return;
        }
        postOrden(nodo.izquierdo, resultado);
        postOrden(nodo.derecho, resultado);
        resultado.insertarFinal(nodo.valor);
    }

    // ------------------------------------------------------------------
    // Altura, tamano y representacion
    // ------------------------------------------------------------------

    /**
     * Altura medida en niveles (arbol vacio = 0, solo la raiz = 1).
     * Se calcula por niveles con la cola propia, sin recursion, para que funcione
     * aunque el arbol este degenerado y tenga miles de niveles.
     */
    public int altura() {
        if (raiz == null) {
            return 0;
        }
        Cola<NodoArbol<K, V>> cola = new Cola<>();
        cola.encolar(raiz);
        int niveles = 0;

        while (!cola.estaVacia()) {
            int nodosDelNivel = cola.tamanio();
            for (int i = 0; i < nodosDelNivel; i++) {
                NodoArbol<K, V> nodo = cola.desencolar();
                if (nodo.izquierdo != null) {
                    cola.encolar(nodo.izquierdo);
                }
                if (nodo.derecho != null) {
                    cola.encolar(nodo.derecho);
                }
            }
            niveles++;
        }
        return niveles;
    }

    public int contarNodos() {
        return cantidadNodos;
    }

    /** Cuenta las hojas recorriendo el arbol (para la explicacion del arbol). */
    public int contarHojas() {
        return contarHojas(raiz);
    }

    private int contarHojas(NodoArbol<K, V> nodo) {
        if (nodo == null) {
            return 0;
        }
        if (nodo.esHoja()) {
            return 1;
        }
        return contarHojas(nodo.izquierdo) + contarHojas(nodo.derecho);
    }

    /** Altura minima posible con la misma cantidad de nodos: floor(log2 n) + 1. */
    public int alturaMinimaPosible() {
        int altura = 0;
        int capacidad = 0;
        while (capacidad < cantidadNodos) {
            altura++;
            capacidad = capacidad * 2 + 1;
        }
        return altura;
    }

    public boolean estaVacio() {
        return raiz == null;
    }

    public NodoArbol<K, V> getRaiz() {
        return raiz;
    }

    public int getUltimasComparaciones() {
        return ultimasComparaciones;
    }

    public void vaciar() {
        raiz = null;
        cantidadNodos = 0;
    }

    /** Dibujo de texto del arbol girado 90 grados: la raiz a la izquierda, el hijo derecho arriba. */
    public String dibujar() {
        StringBuilder texto = new StringBuilder();
        dibujar(raiz, "", texto);
        return texto.length() == 0 ? "(arbol vacio)\n" : texto.toString();
    }

    private void dibujar(NodoArbol<K, V> nodo, String sangria, StringBuilder texto) {
        if (nodo == null) {
            return;
        }
        dibujar(nodo.derecho, sangria + "        ", texto);
        texto.append(sangria).append("-- ").append(nodo.clave).append('\n');
        dibujar(nodo.izquierdo, sangria + "        ", texto);
    }
}
