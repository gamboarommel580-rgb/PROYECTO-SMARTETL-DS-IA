package algoritmos;

import estructuras.ArbolBST;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.ListaSecuencial;
import model.Estudiante;

import java.util.Random;

/**
 * Compara los algoritmos de ordenamiento y busqueda con distintas cantidades
 * de registros generados al azar (semilla fija para que los resultados se repitan).
 */
public class ComparacionAlgoritmos {

    public static final int[] TAMANIOS = {100, 1000, 5000};

    /** Tamanos grandes donde solo se mide Merge Sort (los O(n^2) tardarian minutos). */
    public static final int[] TAMANIOS_GRANDES = {20000, 80000};

    /** Genera n estudiantes ficticios con IDs y promedios aleatorios. */
    public static ListaEnlazada<Estudiante> generarEstudiantes(int n, long semilla) {
        Random azar = new Random(semilla);
        ListaEnlazada<Estudiante> lista = new ListaEnlazada<>();
        for (int i = 0; i < n; i++) {
            String id = String.format("%010d", azar.nextInt(1_000_000_000));
            double promedio = Math.round(azar.nextDouble() * 1000) / 100.0;
            lista.insertarFinal(new Estudiante(id, "Alumno" + i, "Apellido" + azar.nextInt(n),
                    18 + azar.nextInt(10), "Ingenieria de Software", 1 + azar.nextInt(10), promedio));
        }
        return lista;
    }

    /** Ejecuta la comparacion completa y devuelve un texto con la tabla de resultados. */
    public static String ejecutar() {
        StringBuilder informe = new StringBuilder();
        informe.append("COMPARACION DE ALGORITMOS (criterio: ID, datos aleatorios, semilla 42)\n\n");
        informe.append("ORDENAMIENTO\n");

        for (int n : TAMANIOS) {
            ListaSecuencial<Estudiante> base = generarEstudiantes(n, 42).aListaSecuencial();
            informe.append(Ordenamiento.burbuja(base.copiar(), CriteriosOrden.POR_ID)).append('\n');
            informe.append(Ordenamiento.insercion(base.copiar(), CriteriosOrden.POR_ID)).append('\n');
            informe.append(Ordenamiento.seleccion(base.copiar(), CriteriosOrden.POR_ID)).append('\n');
            informe.append(Ordenamiento.mezcla(base.copiar(), CriteriosOrden.POR_ID)).append('\n');
            informe.append('\n');
        }
        informe.append("Con muchos datos solo Merge Sort es practico (O(n log n)):\n");
        for (int n : TAMANIOS_GRANDES) {
            ListaSecuencial<Estudiante> base = generarEstudiantes(n, 42).aListaSecuencial();
            informe.append(Ordenamiento.mezcla(base, CriteriosOrden.POR_ID)).append('\n');
        }
        informe.append('\n');

        informe.append("BUSQUEDA (promedio de comparaciones al buscar todos los IDs)\n");
        informe.append("BST aleatorio: IDs insertados en el orden en que llegan.\n");
        informe.append("BST degenerado: IDs insertados ya ordenados (peor caso).\n");
        for (int n : TAMANIOS) {
            ListaEnlazada<Estudiante> lista = generarEstudiantes(n, 42);
            ListaSecuencial<Estudiante> ordenada = lista.aListaSecuencial();
            Ordenamiento.mezcla(ordenada, CriteriosOrden.POR_ID);

            ArbolBST<String, Estudiante> arbol = new ArbolBST<>();
            for (Nodo<Estudiante> actual = lista.getCabeza(); actual != null; actual = actual.siguiente) {
                arbol.insertar(actual.dato.getId(), actual.dato);
            }
            ArbolBST<String, Estudiante> degenerado = new ArbolBST<>();
            for (int i = 0; i < ordenada.tamanio(); i++) {
                degenerado.insertar(ordenada.obtener(i).getId(), ordenada.obtener(i));
            }

            long totalSecuencial = 0;
            long totalBinaria = 0;
            long totalArbol = 0;
            long totalDegenerado = 0;
            int buscados = ordenada.tamanio();
            for (int i = 0; i < buscados; i++) {
                String id = ordenada.obtener(i).getId();
                totalSecuencial += Busqueda.secuencial(lista, id, Estudiante::getId).getComparaciones();
                totalBinaria += Busqueda.binaria(ordenada, id, Estudiante::getId).getComparaciones();
                arbol.buscar(id);
                totalArbol += arbol.getUltimasComparaciones();
                degenerado.buscar(id);
                totalDegenerado += degenerado.getUltimasComparaciones();
            }
            informe.append(String.format(
                    "n=%-5d secuencial=%8.1f  binaria=%5.1f  BST aleatorio=%5.1f (altura %d)  BST degenerado=%8.1f (altura %d)%n",
                    n, (double) totalSecuencial / buscados, (double) totalBinaria / buscados,
                    (double) totalArbol / buscados, arbol.altura(),
                    (double) totalDegenerado / buscados, degenerado.altura()));
        }
        return informe.toString();
    }
}
