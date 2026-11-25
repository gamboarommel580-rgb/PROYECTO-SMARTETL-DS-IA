/** Ejecuta todas las pruebas del proyecto y muestra un resumen. */
public class PruebasTodas {

    /** Cada prueba es una clase con su propio main que lanza AssertionError si algo falla. */
    private interface Prueba {
        void ejecutar() throws Exception;
    }

    public static void main(String[] args) {
        String[] nombres = {"ETL completo", "Casos borde ETL y lista", "Arbol BST",
                "Ordenamiento y busqueda", "Grafo, BFS y DFS", "Capa de IA", "Proveedores de IA", "Datos masivos",
                "PDF y servidor web",
                "Interfaz web y su API"};
        Prueba[] pruebas = {
                () -> ETLIntegrationTest.main(args),
                () -> ETLCasosBordeTest.main(args),
                () -> ArbolBSTTest.main(args),
                () -> OrdenamientoBusquedaTest.main(args),
                () -> GrafoTest.main(args),
                () -> IATest.main(args),
                () -> ProveedorIATest.main(args),
                () -> DatosMasivosTest.main(args),
                () -> WebPdfTest.main(args),
                () -> WebApiTest.main(args)
        };

        int fallidas = 0;
        for (int i = 0; i < pruebas.length; i++) {
            try {
                pruebas[i].ejecutar();
            } catch (Throwable error) {
                fallidas++;
                System.out.println("FALLA en " + nombres[i] + ": " + error);
            }
        }
        System.out.println();
        System.out.println((pruebas.length - fallidas) + " de " + pruebas.length + " pruebas correctas");
        if (fallidas > 0) {
            System.exit(1);
        }
    }
}
