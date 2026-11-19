package algoritmos;

/** Resultado de una busqueda: lo encontrado, su posicion y cuantas comparaciones costo. */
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

    /** Posicion en la estructura; -1 si no se encontro o si la estructura no usa posiciones. */
    public int getPosicion() {
        return posicion;
    }

    public int getComparaciones() {
        return comparaciones;
    }
}
