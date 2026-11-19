package estructuras;

/**
 * Vertice de un grafo dirigido.
 *
 * Cada vertice guarda su dato y su lista de adyacencia: los vertices a los que
 * apunta. En el caso academico, la arista A -> B significa "A es prerrequisito de B".
 * Tambien guarda las marcas que usan BFS, DFS y la deteccion de ciclos; asi no hace
 * falta un HashSet de visitados.
 */
public class Vertice<T> {

    /** Estados para detectar ciclos con DFS. */
    public static final int BLANCO = 0;   // no visitado
    public static final int GRIS = 1;     // en el camino actual del DFS
    public static final int NEGRO = 2;    // terminado

    private final T dato;
    private final ListaEnlazada<Vertice<T>> adyacentes = new ListaEnlazada<>();

    // Marcas de recorrido (se reinician antes de cada BFS/DFS)
    boolean visitado;
    Vertice<T> padre;
    int estado;

    public Vertice(T dato) {
        this.dato = dato;
    }

    public T getDato() {
        return dato;
    }

    public ListaEnlazada<Vertice<T>> getAdyacentes() {
        return adyacentes;
    }

    public boolean isVisitado() {
        return visitado;
    }

    public void setVisitado(boolean visitado) {
        this.visitado = visitado;
    }

    public Vertice<T> getPadre() {
        return padre;
    }

    public void setPadre(Vertice<T> padre) {
        this.padre = padre;
    }

    public int getEstado() {
        return estado;
    }

    public void setEstado(int estado) {
        this.estado = estado;
    }

    /** Deja el vertice como no visitado antes de un nuevo recorrido. */
    void reiniciarMarcas() {
        visitado = false;
        padre = null;
        estado = BLANCO;
    }

    @Override
    public String toString() {
        return String.valueOf(dato);
    }
}
