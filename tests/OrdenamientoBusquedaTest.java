import algoritmos.Busqueda;
import algoritmos.ComparacionAlgoritmos;
import algoritmos.CriteriosOrden;
import algoritmos.Ordenamiento;
import estructuras.ListaSecuencial;
import model.Estudiante;

/** Comprueba que los cuatro ordenamientos y las busquedas den resultados correctos. */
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

        // Asignaturas por codigo con los cuatro algoritmos (criterio 4 del menu)
        app.SistemaSmartETL sistema = new app.SistemaSmartETL();
        comprobar(sistema.ordenarAsignaturas(1).error != null, "sin ETL no se ordena");
        sistema.ejecutarEtlCompleto();
        for (int alg = 1; alg <= 4; alg++) {
            app.SistemaSmartETL.ResultadoOrden<model.Asignatura> r = sistema.ordenarAsignaturas(alg);
            comprobar(r.error == null && r.datos.tamanio() == 8
                    && Busqueda.estaOrdenada(r.datos, CriteriosOrden.POR_CODIGO_ASIGNATURA)
                    && r.datos.obtener(0).getCodigo().equals("AL301"), "asignaturas por codigo, algoritmo " + alg);
        }
        comprobar(sistema.ordenar(4, 4).startsWith("Ordenado por codigo de asignatura"), "menu con criterio 4");
        comprobar(sistema.ordenar(4, 5).startsWith("Opcion no valida"), "criterio fuera de rango");

        System.out.println("OK: Bubble, Insertion, Selection y Merge ordenan; busqueda binaria correcta");
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
