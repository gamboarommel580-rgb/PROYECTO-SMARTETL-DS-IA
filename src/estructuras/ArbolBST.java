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
        validarClave(clave);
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
        validarClave(clave);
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

    /** Indica si la clave existe (funciona aunque el valor guardado sea null). */
    public boolean contiene(K clave) {
        validarClave(clave);
        NodoArbol<K, V> actual = raiz;
        while (actual != null) {
            int comparacion = clave.compareTo(actual.clave);
            if (comparacion == 0) {
                return true;
            }
            actual = comparacion < 0 ? actual.izquierdo : actual.derecho;
        }
        return false;
    }

    /** El arbol no acepta claves nulas porque no se pueden comparar con compareTo. */
    private void validarClave(K clave) {
        if (clave == null) {
            throw new IllegalArgumentException("La clave no puede ser null");
        }
    }

    // ------------------------------------------------------------------
    // Minimo, maximo y rango
    // ------------------------------------------------------------------

    /**
     * Clave mas pequena del arbol: se baja siempre por la izquierda hasta
     * llegar a un nodo sin hijo izquierdo. O(h). Devuelve null si esta vacio.
     */
    public K minimo() {
        if (raiz == null) {
            return null;
        }
        NodoArbol<K, V> actual = raiz;
        while (actual.izquierdo != null) {
            actual = actual.izquierdo;
        }
        return actual.clave;
    }

    /** Clave mas grande: igual que el minimo pero bajando por la derecha. O(h). */
    public K maximo() {
        if (raiz == null) {
            return null;
        }
        NodoArbol<K, V> actual = raiz;
        while (actual.derecho != null) {
            actual = actual.derecho;
        }
        return actual.clave;
    }

    /**
     * Devuelve en orden los valores cuyas claves estan entre desde y hasta (incluidos).
     * Es el inOrden con la pila propia, pero sin entrar a las ramas que quedan
     * fuera del rango: si un nodo es menor que desde, todo su subarbol izquierdo
     * tambien lo es y se salta; cuando aparece una clave mayor que hasta se termina.
     */
    public ListaEnlazada<V> buscarRango(K desde, K hasta) {
        validarClave(desde);
        validarClave(hasta);
        ListaEnlazada<V> resultado = new ListaEnlazada<>();
        if (desde.compareTo(hasta) > 0) {
            return resultado;
        }
        Pila<NodoArbol<K, V>> pila = new Pila<>();
        NodoArbol<K, V> actual = raiz;
        while (actual != null || !pila.estaVacia()) {
            while (actual != null) {
                if (actual.clave.compareTo(desde) < 0) {
                    actual = actual.derecho;
                } else {
                    pila.apilar(actual);
                    actual = actual.izquierdo;
                }
            }
            if (pila.estaVacia()) {
                break;
            }
            actual = pila.desapilar();
            if (actual.clave.compareTo(hasta) > 0) {
                break;
            }
            resultado.insertarFinal(actual.valor);
            actual = actual.derecho;
        }
        return resultado;
    }

    // ------------------------------------------------------------------
    // Eliminacion
    // ------------------------------------------------------------------

    /**
     * Elimina la clave considerando los tres casos:
     * 1) el nodo es hoja: se quita;
     * 2) tiene un solo hijo: el hijo ocupa su lugar;
     * 3) tiene dos hijos: se copia el sucesor inorden (el menor del subarbol derecho)
     *    y luego se elimina ese sucesor, que tiene a lo sumo un hijo.
     * Es iterativo (lleva el nodo y su padre) para no depender de la pila de llamadas.
     *
     * @return true si la clave existia
     */
    public boolean eliminar(K clave) {
        validarClave(clave);
        NodoArbol<K, V> padre = null;
        NodoArbol<K, V> actual = raiz;
        while (actual != null && clave.compareTo(actual.clave) != 0) {
            padre = actual;
            actual = clave.compareTo(actual.clave) < 0 ? actual.izquierdo : actual.derecho;
        }
        if (actual == null) {
            return false;
        }

        // Caso 3: dos hijos -> se reemplaza por el sucesor y se pasa a eliminar el sucesor
        if (actual.izquierdo != null && actual.derecho != null) {
            NodoArbol<K, V> padreSucesor = actual;
            NodoArbol<K, V> sucesor = actual.derecho;
            while (sucesor.izquierdo != null) {
                padreSucesor = sucesor;
                sucesor = sucesor.izquierdo;
            }
            actual.clave = sucesor.clave;
            actual.valor = sucesor.valor;
            padre = padreSucesor;
            actual = sucesor;
        }

        // Casos 1 y 2: el nodo tiene como maximo un hijo, que ocupa su lugar
        NodoArbol<K, V> hijo = actual.izquierdo != null ? actual.izquierdo : actual.derecho;
        if (padre == null) {
            raiz = hijo;
        } else if (padre.izquierdo == actual) {
            padre.izquierdo = hijo;
        } else {
            padre.derecho = hijo;
        }
        cantidadNodos--;
        return true;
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

    /** Claves en InOrden (ordenadas), con la misma tecnica iterativa de la pila. */
    public ListaEnlazada<K> clavesInOrden() {
        ListaEnlazada<K> claves = new ListaEnlazada<>();
        Pila<NodoArbol<K, V>> pila = new Pila<>();
        NodoArbol<K, V> actual = raiz;
        while (actual != null || !pila.estaVacia()) {
            while (actual != null) {
                pila.apilar(actual);
                actual = actual.izquierdo;
            }
            actual = pila.desapilar();
            claves.insertarFinal(actual.clave);
            actual = actual.derecho;
        }
        return claves;
    }

    /**
     * PreOrden (raiz, izquierdo, derecho) con la pila propia: se desapila un nodo,
     * se visita y se apila primero el hijo derecho y luego el izquierdo, para que
     * el izquierdo salga antes. Equivale a la version recursiva, donde esa pila
     * seria la pila de llamadas de Java.
     */
    public ListaEnlazada<V> preOrden() {
        ListaEnlazada<V> resultado = new ListaEnlazada<>();
        if (raiz == null) {
            return resultado;
        }
        Pila<NodoArbol<K, V>> pila = new Pila<>();
        pila.apilar(raiz);
        while (!pila.estaVacia()) {
            NodoArbol<K, V> nodo = pila.desapilar();
            resultado.insertarFinal(nodo.valor);
            if (nodo.derecho != null) {
                pila.apilar(nodo.derecho);
            }
            if (nodo.izquierdo != null) {
                pila.apilar(nodo.izquierdo);
            }
        }
        return resultado;
    }

    /**
     * PostOrden (izquierdo, derecho, raiz) con dos pilas: la primera genera el orden
     * raiz, derecho, izquierdo y la segunda lo invierte.
     */
    public ListaEnlazada<V> postOrden() {
        ListaEnlazada<V> resultado = new ListaEnlazada<>();
        if (raiz == null) {
            return resultado;
        }
        Pila<NodoArbol<K, V>> pendientes = new Pila<>();
        Pila<NodoArbol<K, V>> invertida = new Pila<>();
        pendientes.apilar(raiz);
        while (!pendientes.estaVacia()) {
            NodoArbol<K, V> nodo = pendientes.desapilar();
            invertida.apilar(nodo);
            if (nodo.izquierdo != null) {
                pendientes.apilar(nodo.izquierdo);
            }
            if (nodo.derecho != null) {
                pendientes.apilar(nodo.derecho);
            }
        }
        while (!invertida.estaVacia()) {
            resultado.insertarFinal(invertida.desapilar().valor);
        }
        return resultado;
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

    /** Cuenta las hojas recorriendo el arbol por niveles con la cola propia. */
    public int contarHojas() {
        if (raiz == null) {
            return 0;
        }
        int hojas = 0;
        Cola<NodoArbol<K, V>> cola = new Cola<>();
        cola.encolar(raiz);
        while (!cola.estaVacia()) {
            NodoArbol<K, V> nodo = cola.desencolar();
            if (nodo.esHoja()) {
                hojas++;
            }
            if (nodo.izquierdo != null) {
                cola.encolar(nodo.izquierdo);
            }
            if (nodo.derecho != null) {
                cola.encolar(nodo.derecho);
            }
        }
        return hojas;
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

    /** Dibujo de texto del arbol girado 90 grados: la raiz a la izquierda, el hijo derecho arriba. */
    public String dibujar() {
        if (cantidadNodos > 200) {
            return "(arbol de " + cantidadNodos + " nodos: demasiado grande para dibujarlo en consola)\n";
        }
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
