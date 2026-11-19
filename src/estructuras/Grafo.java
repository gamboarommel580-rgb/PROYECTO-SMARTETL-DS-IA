package estructuras;

/**
 * Grafo dirigido representado con listas de adyacencia.
 *
 * La lista de vertices y la lista de adyacencia de cada vertice son las
 * ListaEnlazada propias del proyecto. Buscar un vertice es O(V); recorrer
 * todo el grafo es O(V + A).
 */
public class Grafo<T> {

    private final ListaEnlazada<Vertice<T>> vertices = new ListaEnlazada<>();
    private int cantidadAristas;

    /** Agrega un vertice si no existe y lo devuelve. */
    public Vertice<T> agregarVertice(T dato) {
        Vertice<T> existente = buscarVertice(dato);
        if (existente != null) {
            return existente;
        }
        Vertice<T> nuevo = new Vertice<>(dato);
        vertices.insertarFinal(nuevo);
        return nuevo;
    }

    /** Busca un vertice recorriendo la lista de vertices. O(V). */
    public Vertice<T> buscarVertice(T dato) {
        for (Nodo<Vertice<T>> actual = vertices.getCabeza(); actual != null; actual = actual.siguiente) {
            if (actual.dato.getDato().equals(dato)) {
                return actual.dato;
            }
        }
        return null;
    }

    /**
     * Agrega la arista dirigida origen -> destino. Crea los vertices si faltan.
     *
     * @return false si la arista ya existia
     */
    public boolean agregarArista(T origen, T destino) {
        Vertice<T> verticeOrigen = agregarVertice(origen);
        Vertice<T> verticeDestino = agregarVertice(destino);
        if (verticeOrigen.getAdyacentes().contiene(verticeDestino)) {
            return false;
        }
        verticeOrigen.getAdyacentes().insertarFinal(verticeDestino);
        cantidadAristas++;
        return true;
    }

    /** Indica si existe la arista directa origen -> destino. */
    public boolean existeArista(T origen, T destino) {
        Vertice<T> verticeOrigen = buscarVertice(origen);
        Vertice<T> verticeDestino = buscarVertice(destino);
        return verticeOrigen != null && verticeDestino != null
                && verticeOrigen.getAdyacentes().contiene(verticeDestino);
    }

    /** Vertices que apuntan al indicado; en el caso academico, sus prerrequisitos directos. */
    public ListaEnlazada<T> predecesores(T dato) {
        ListaEnlazada<T> resultado = new ListaEnlazada<>();
        Vertice<T> buscado = buscarVertice(dato);
        if (buscado == null) {
            return resultado;
        }
        for (Nodo<Vertice<T>> actual = vertices.getCabeza(); actual != null; actual = actual.siguiente) {
            if (actual.dato.getAdyacentes().contiene(buscado)) {
                resultado.insertarFinal(actual.dato.getDato());
            }
        }
        return resultado;
    }

    /** Vertices a los que apunta el indicado; en el caso academico, las que dependen directamente de el. */
    public ListaEnlazada<T> sucesores(T dato) {
        ListaEnlazada<T> resultado = new ListaEnlazada<>();
        Vertice<T> vertice = buscarVertice(dato);
        if (vertice != null) {
            for (Nodo<Vertice<T>> n = vertice.getAdyacentes().getCabeza(); n != null; n = n.siguiente) {
                resultado.insertarFinal(n.dato.getDato());
            }
        }
        return resultado;
    }

    /** Reinicia las marcas de todos los vertices antes de un recorrido. */
    public void reiniciarMarcas() {
        for (Nodo<Vertice<T>> actual = vertices.getCabeza(); actual != null; actual = actual.siguiente) {
            actual.dato.reiniciarMarcas();
        }
    }

    public ListaEnlazada<Vertice<T>> getVertices() {
        return vertices;
    }

    public int cantidadVertices() {
        return vertices.tamanio();
    }

    public int cantidadAristas() {
        return cantidadAristas;
    }

    public boolean estaVacio() {
        return vertices.estaVacia();
    }

    /** Lista de adyacencia en texto: "IS101 -> [IS102]". */
    public String conexiones() {
        StringBuilder texto = new StringBuilder();
        for (Nodo<Vertice<T>> actual = vertices.getCabeza(); actual != null; actual = actual.siguiente) {
            texto.append(actual.dato.getDato()).append(" -> [");
            for (Nodo<Vertice<T>> ady = actual.dato.getAdyacentes().getCabeza(); ady != null; ady = ady.siguiente) {
                texto.append(ady.dato.getDato());
                if (ady.siguiente != null) {
                    texto.append(", ");
                }
            }
            texto.append("]\n");
        }
        return texto.toString();
    }
}
