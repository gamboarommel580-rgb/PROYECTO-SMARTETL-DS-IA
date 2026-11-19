import algoritmos.Busqueda;
import algoritmos.ComparacionAlgoritmos;
import algoritmos.CriteriosOrden;
import algoritmos.Ordenamiento;
import estructuras.ListaSecuencial;
import model.Estudiante;

/** Comprueba que los tres ordenamientos y las busquedas den resultados correctos. */
public class OrdenamientoBusquedaTest {
    public static void main(String[] args) {
        ListaSecuencial<Estudiante> base = ComparacionAlgoritmos.generarEstudiantes(300, 7).aListaSecuencial();

        ListaSecuencial<Estudiante> a = base.copiar();
        ListaSecuencial<Estudiante> b = base.copiar();
        ListaSecuencial<Estudiante> c = base.copiar();
        Ordenamiento.burbuja(a, CriteriosOrden.POR_ID);
        Ordenamiento.insercion(b, CriteriosOrden.POR_APELLIDO);
        Ordenamiento.seleccion(c, CriteriosOrden.POR_PROMEDIO_DESC);
        comprobar(Busqueda.estaOrdenada(a, CriteriosOrden.POR_ID), "burbuja por ID");
        comprobar(Busqueda.estaOrdenada(b, CriteriosOrden.POR_APELLIDO), "insercion por apellido");
        comprobar(Busqueda.estaOrdenada(c, CriteriosOrden.POR_PROMEDIO_DESC), "seleccion por promedio");
        comprobar(a.tamanio() == 300, "no se pierden elementos");
        ListaSecuencial<Estudiante> d = base.copiar();
        Ordenamiento.mezcla(d, CriteriosOrden.POR_APELLIDO);
        comprobar(Busqueda.estaOrdenada(d, CriteriosOrden.POR_APELLIDO), "merge sort por apellido");
        ListaSecuencial<Estudiante> grande = ComparacionAlgoritmos.generarEstudiantes(50000, 3).aListaSecuencial();
        Ordenamiento.mezcla(grande, CriteriosOrden.POR_ID);
        comprobar(Busqueda.estaOrdenada(grande, CriteriosOrden.POR_ID) && grande.tamanio() == 50000, "merge sort 50 000");

        // Lista ya ordenada: burbuja termina en una pasada (n-1 comparaciones)
        Ordenamiento.Estadisticas mejorCaso = Ordenamiento.burbuja(a, CriteriosOrden.POR_ID);
        comprobar(mejorCaso.comparaciones == 299, "burbuja mejor caso O(n)");

        String idBuscado = a.obtener(150).getId();
        comprobar(Busqueda.binaria(a, idBuscado, Estudiante::getId).fueEncontrado(), "binaria encuentra");
        comprobar(Busqueda.binaria(a, idBuscado, Estudiante::getId).getComparaciones() <= 9, "binaria O(log n)");
        comprobar(!Busqueda.binaria(a, "9999999999X", Estudiante::getId).fueEncontrado(), "binaria no encuentra");

        System.out.println("OK: Bubble, Insertion, Selection y Merge ordenan; busqueda binaria correcta");
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
