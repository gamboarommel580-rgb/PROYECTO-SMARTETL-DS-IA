import etl.Extract;
import etl.Load;
import etl.Transform;
import estructuras.Pila;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Prueba sin dependencias externas del recorrido CSV -> ETL -> archivos. */
public class ETLIntegrationTest {
    public static void main(String[] args) throws Exception {
        Pila<String> pila = new Pila<>();
        pila.apilar("primero");
        pila.apilar("segundo");
        comprobar(pila.tamanio() == 2 && "segundo".equals(pila.cima()), "cima LIFO");
        comprobar("segundo".equals(pila.desapilar()), "desapilar LIFO");
        comprobar("primero".equals(pila.desapilar()) && pila.estaVacia(), "pila vacia");

        Transform transformacion = new Transform();
        transformacion.estudiantes(Extract.leerCSV("data/estudiantes.csv"));
        transformacion.asignaturas(Extract.leerCSV("data/asignaturas.csv"));
        transformacion.matriculas(Extract.leerCSV("data/matriculas.csv"));
        transformacion.prerequisitos(Extract.leerCSV("data/prerrequisitos.csv"));

        comprobar(transformacion.getEstudiantes().tamanio() == 12, "estudiantes validos");
        comprobar(transformacion.getErrores().tamanio() == 8, "errores de entrada");
        Load.cargarTodo(transformacion);
        comprobar(transformacion.getErrores().tamanio() == 8, "Load conserva la pila");
        comprobar(Files.readAllLines(Path.of("output/estudiantes_limpios.csv"),
                StandardCharsets.UTF_8).size() == 13, "CSV exportado");
        comprobar(Files.readAllLines(Path.of("output/errores_etl.txt"),
                StandardCharsets.UTF_8).size() == 8, "errores exportados");
        comprobar(Files.exists(Path.of("output/asignaturas_limpias.csv"))
                && Files.exists(Path.of("output/matriculas_limpias.csv"))
                && Files.exists(Path.of("output/prerrequisitos_limpios.csv"))
                && Files.exists(Path.of("output/reporte_etl.txt")), "salidas completas");

        // El ETL completo (web y ventana) tambien deja los diagramas que pide la fase Load
        String[] diagramas = {"etl", "bst", "bfs", "dfs"};
        for (String nombre : diagramas) {
            Files.deleteIfExists(Path.of("output/diagramas", nombre + ".md"));
        }
        new app.SistemaSmartETL().ejecutarEtlCompleto();
        for (String nombre : diagramas) {
            comprobar(Files.exists(Path.of("output/diagramas", nombre + ".md")), "Load genera diagramas/" + nombre + ".md");
        }

        System.out.println("OK: Pila, 12 estudiantes, 8 errores y 6 archivos de salida");
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
