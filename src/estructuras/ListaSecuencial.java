package estructuras;

/**
 * Lista secuencial genérica basada en un arreglo.
 *
 * Los elementos ocupan posiciones contiguas y el arreglo duplica su capacidad
 * cuando se llena. El acceso por índice es O(1), por eso se usa en los
 * ordenamientos y en la búsqueda binaria.
 */
public class ListaSecuencial<T> {

    private static final int CAPACIDAD_INICIAL = 10;

    /** Arreglo donde se almacenan los elementos. */
    private Object[] elementos = new Object[CAPACIDAD_INICIAL];

    /** Cantidad de posiciones ocupadas. */
    private int tamanio;

    /** Crea un arreglo del doble de tamaño y copia los elementos. */
    private void crecer() {
        Object[] nuevoArreglo = new Object[elementos.length * 2];
        for (int i = 0; i < tamanio; i++) {
            nuevoArreglo[i] = elementos[i];
        }
        elementos = nuevoArreglo;
    }

    /** Valida que la posición esté dentro del rango ocupado. */
    private void validarPosicion(int posicion) {
        if (posicion < 0 || posicion >= tamanio) {
            throw new IndexOutOfBoundsException("Posicion fuera de rango: " + posicion);
        }
    }

    /** Inserta al final. O(1), salvo cuando el arreglo debe crecer. */
    public void insertar(T dato) {
        if (tamanio == elementos.length) {
            crecer();
        }
        elementos[tamanio] = dato;
        tamanio++;
    }

    /** Retorna el elemento de la posición indicada con acceso directo. O(1). */
    @SuppressWarnings("unchecked")
    public T obtener(int posicion) {
        validarPosicion(posicion);
        return (T) elementos[posicion];
    }

    /** Reemplaza el elemento de una posición. O(1). */
    public void asignar(int posicion, T dato) {
        validarPosicion(posicion);
        elementos[posicion] = dato;
    }

    /** Intercambia dos posiciones; lo usan los algoritmos de ordenamiento. O(1). */
    public void intercambiar(int i, int j) {
        validarPosicion(i);
        validarPosicion(j);
        Object temporal = elementos[i];
        elementos[i] = elementos[j];
        elementos[j] = temporal;
    }

    /** Elimina la posición indicada desplazando los elementos siguientes. O(n). */
    @SuppressWarnings("unchecked")
    public T eliminar(int posicion) {
        validarPosicion(posicion);
        T eliminado = (T) elementos[posicion];
        for (int i = posicion; i < tamanio - 1; i++) {
            elementos[i] = elementos[i + 1];
        }
        elementos[tamanio - 1] = null;
        tamanio--;
        return eliminado;
    }

    /** Crea una copia independiente con los mismos elementos. */
    public ListaSecuencial<T> copiar() {
        ListaSecuencial<T> copia = new ListaSecuencial<>();
        for (int i = 0; i < tamanio; i++) {
            copia.insertar(obtener(i));
        }
        return copia;
    }

    /** Retorna la cantidad de elementos. */
    public int tamanio() {
        return tamanio;
    }

    /** Indica si la lista no tiene elementos. */
    public boolean estaVacia() {
        return tamanio == 0;
    }

    /** Imprime los elementos con su posición. */
    public void mostrar() {
        for (int i = 0; i < tamanio; i++) {
            System.out.println("[" + i + "] " + elementos[i]);
        }
    }
}
