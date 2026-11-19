package algoritmos;

import estructuras.ListaEnlazada;
import estructuras.ListaSecuencial;
import model.Estudiante;

import java.util.Random;

/**
 * Compara los algoritmos de ordenamiento y búsqueda con distintas cantidades
 * de registros generados al azar (semilla fija para que los resultados se repitan).
 */
public class ComparacionAlgoritmos {

    public static final int[] TAMANIOS = {100, 1000, 5000};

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

    /** Ejecuta la comparación completa y devuelve un texto con la tabla de resultados. */
    public static String ejecutar() {
        StringBuilder informe = new StringBuilder();
        informe.append("COMPARACION DE ALGORITMOS (criterio: ID, datos aleatorios, semilla 42)\n\n");
        informe.append("ORDENAMIENTO\n");

        for (int n : TAMANIOS) {
            ListaSecuencial<Estudiante> base = generarEstudiantes(n, 42).aListaSecuencial();
            informe.append(Ordenamiento.burbuja(base.copiar(), CriteriosOrden.POR_ID)).append('\n');
            informe.append(Ordenamiento.insercion(base.copiar(), CriteriosOrden.POR_ID)).append('\n');
            informe.append(Ordenamiento.seleccion(base.copiar(), CriteriosOrden.POR_ID)).append('\n');
            informe.append('\n');
        }

        informe.append("BUSQUEDA (promedio de comparaciones al buscar todos los IDs)\n");
        for (int n : TAMANIOS) {
            ListaEnlazada<Estudiante> lista = generarEstudiantes(n, 42);
            ListaSecuencial<Estudiante> ordenada = lista.aListaSecuencial();
            Ordenamiento.insercion(ordenada, CriteriosOrden.POR_ID);

            long totalSecuencial = 0;
            long totalBinaria = 0;
            for (int i = 0; i < ordenada.tamanio(); i++) {
                String id = ordenada.obtener(i).getId();
                totalSecuencial += Busqueda.secuencial(lista, id, Estudiante::getId).getComparaciones();
                totalBinaria += Busqueda.binaria(ordenada, id, Estudiante::getId).getComparaciones();
            }
            informe.append(String.format("n=%-5d secuencial=%8.1f   binaria=%5.1f%n",
                    n, (double) totalSecuencial / n, (double) totalBinaria / n));
        }
        return informe.toString();
    }
}
