package algoritmos;

import estructuras.ListaSecuencial;

import java.util.Comparator;

/**
 * Algoritmos de ordenamiento implementados por el grupo sobre la lista secuencial.
 *
 * Se trabaja sobre la lista secuencial porque obtener e intercambiar por índice
 * son O(1). En una lista enlazada, obtener(i) es O(n) y el mismo algoritmo
 * pasaría de O(n^2) a O(n^3).
 *
 * Cada método devuelve las comparaciones e intercambios realizados.
 */
public class Ordenamiento {

    /** Contadores de la última ejecución. */
    public static class Estadisticas {
        public final String algoritmo;
        public final int elementos;
        public final long comparaciones;
        public final long movimientos;
        public final double milisegundos;

        Estadisticas(String algoritmo, int elementos, long comparaciones, long movimientos, long nanos) {
            this.algoritmo = algoritmo;
            this.elementos = elementos;
            this.comparaciones = comparaciones;
            this.movimientos = movimientos;
            this.milisegundos = nanos / 1_000_000.0;
        }

        @Override
        public String toString() {
            return String.format("%-14s n=%-5d comparaciones=%-9d movimientos=%-9d tiempo=%.2f ms",
                    algoritmo, elementos, comparaciones, movimientos, milisegundos);
        }
    }

    /**
     * Bubble Sort: compara pares vecinos y lleva el mayor al final en cada pasada.
     * Si una pasada no hace intercambios, la lista ya está ordenada y se detiene.
     * Peor caso O(n^2), mejor caso O(n).
     */
    public static <T> Estadisticas burbuja(ListaSecuencial<T> lista, Comparator<T> comparador) {
        long inicio = System.nanoTime();
        long comparaciones = 0;
        long intercambios = 0;
        int n = lista.tamanio();

        for (int pasada = 0; pasada < n - 1; pasada++) {
            boolean huboIntercambio = false;
            for (int j = 0; j < n - 1 - pasada; j++) {
                comparaciones++;
                if (comparador.compare(lista.obtener(j), lista.obtener(j + 1)) > 0) {
                    lista.intercambiar(j, j + 1);
                    intercambios++;
                    huboIntercambio = true;
                }
            }
            if (!huboIntercambio) {
                break;
            }
        }
        return new Estadisticas("Bubble Sort", n, comparaciones, intercambios, System.nanoTime() - inicio);
    }

    /**
     * Insertion Sort: toma cada elemento y lo inserta en su lugar dentro de la parte
     * ya ordenada, desplazando a la derecha los mayores. Es estable.
     * Peor caso O(n^2), mejor caso O(n) con datos casi ordenados.
     */
    public static <T> Estadisticas insercion(ListaSecuencial<T> lista, Comparator<T> comparador) {
        long inicio = System.nanoTime();
        long comparaciones = 0;
        long desplazamientos = 0;
        int n = lista.tamanio();

        for (int i = 1; i < n; i++) {
            T actual = lista.obtener(i);
            int j = i - 1;
            while (j >= 0) {
                comparaciones++;
                if (comparador.compare(lista.obtener(j), actual) <= 0) {
                    break;
                }
                lista.asignar(j + 1, lista.obtener(j));
                desplazamientos++;
                j--;
            }
            lista.asignar(j + 1, actual);
        }
        return new Estadisticas("Insertion Sort", n, comparaciones, desplazamientos, System.nanoTime() - inicio);
    }

    /**
     * Selection Sort: en cada pasada busca el menor del resto y lo coloca al inicio.
     * Siempre hace O(n^2) comparaciones, pero como máximo n-1 intercambios.
     */
    public static <T> Estadisticas seleccion(ListaSecuencial<T> lista, Comparator<T> comparador) {
        long inicio = System.nanoTime();
        long comparaciones = 0;
        long intercambios = 0;
        int n = lista.tamanio();

        for (int i = 0; i < n - 1; i++) {
            int posicionMenor = i;
            for (int j = i + 1; j < n; j++) {
                comparaciones++;
                if (comparador.compare(lista.obtener(j), lista.obtener(posicionMenor)) < 0) {
                    posicionMenor = j;
                }
            }
            if (posicionMenor != i) {
                lista.intercambiar(i, posicionMenor);
                intercambios++;
            }
        }
        return new Estadisticas("Selection Sort", n, comparaciones, intercambios, System.nanoTime() - inicio);
    }
}
