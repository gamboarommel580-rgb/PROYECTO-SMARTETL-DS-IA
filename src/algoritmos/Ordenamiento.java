package algoritmos;

import estructuras.ListaSecuencial;

import java.util.Comparator;

/**
 * Algoritmos de ordenamiento implementados por el grupo sobre la lista secuencial.
 *
 * Se trabaja sobre la lista secuencial porque obtener e intercambiar por indice
 * son O(1). En una lista enlazada, obtener(i) es O(n) y el mismo algoritmo
 * pasaria de O(n^2) a O(n^3).
 *
 * Cada metodo devuelve las comparaciones e intercambios realizados.
 */
public class Ordenamiento {

    /** Contadores de la ultima ejecucion. */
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
     * Si una pasada no hace intercambios, la lista ya esta ordenada y se detiene.
     * Es estable: solo intercambia vecinos cuando el primero es estrictamente mayor.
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
     * Siempre hace O(n^2) comparaciones, pero como maximo n-1 intercambios.
     * No es estable: un intercambio a distancia puede cambiar el orden de dos
     * elementos iguales (por ejemplo dos estudiantes con el mismo promedio).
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

    /**
     * Merge Sort: divide la lista en mitades, ordena cada mitad y las mezcla.
     * Siempre es O(n log n), por eso es el que se usa con miles de registros.
     * Necesita un arreglo auxiliar del mismo tamano (memoria O(n)). Es estable.
     * Version iterativa (de abajo hacia arriba): mezcla bloques de 1, luego de 2, 4, 8...
     */
    public static <T> Estadisticas mezcla(ListaSecuencial<T> lista, Comparator<T> comparador) {
        long inicio = System.nanoTime();
        long comparaciones = 0;
        long movimientos = 0;
        int n = lista.tamanio();
        ListaSecuencial<T> auxiliar = lista.copiar();

        for (int ancho = 1; ancho < n; ancho *= 2) {
            for (int izquierda = 0; izquierda < n - ancho; izquierda += 2 * ancho) {
                int medio = izquierda + ancho;
                int derecha = Math.min(izquierda + 2 * ancho, n);

                // Mezcla [izquierda, medio) con [medio, derecha) en el auxiliar
                int i = izquierda;
                int j = medio;
                int k = izquierda;
                while (i < medio && j < derecha) {
                    comparaciones++;
                    if (comparador.compare(lista.obtener(i), lista.obtener(j)) <= 0) {
                        auxiliar.asignar(k++, lista.obtener(i++));
                    } else {
                        auxiliar.asignar(k++, lista.obtener(j++));
                    }
                }
                while (i < medio) {
                    auxiliar.asignar(k++, lista.obtener(i++));
                }
                while (j < derecha) {
                    auxiliar.asignar(k++, lista.obtener(j++));
                }
                // Copia el bloque mezclado de vuelta a la lista
                for (k = izquierda; k < derecha; k++) {
                    lista.asignar(k, auxiliar.obtener(k));
                    movimientos++;
                }
            }
        }
        return new Estadisticas("Merge Sort", n, comparaciones, movimientos, System.nanoTime() - inicio);
    }
}
