package algoritmos;

/** Resultado de una búsqueda: lo encontrado, su posición y cuántas comparaciones costó. */
public class ResultadoBusqueda<T> {

    private final T encontrado;
    private final int posicion;
    private final int comparaciones;

    public ResultadoBusqueda(T encontrado, int posicion, int comparaciones) {
        this.encontrado = encontrado;
        this.posicion = posicion;
        this.comparaciones = comparaciones;
    }

    public boolean fueEncontrado() {
        return encontrado != null;
    }

    public T getEncontrado() {
        return encontrado;
    }

    /** Posición en la estructura; -1 si no se encontró o si la estructura no usa posiciones. */
    public int getPosicion() {
        return posicion;
    }

    public int getComparaciones() {
        return comparaciones;
    }
}
