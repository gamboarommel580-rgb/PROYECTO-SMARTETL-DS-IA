package etl;

import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.Pila;
import model.Asignatura;
import model.ErrorETL;
import model.Estudiante;
import model.Matricula;
import model.Prerequisito;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

/**
 * Fase LOAD del ETL.
 *
 * Persiste en output/ los registros validos, la pila de errores y un reporte
 * con las estadisticas del proceso. Los archivos se escriben en UTF-8.
 */
public class Load {

    public static final String CARPETA_SALIDA = "output";

    /** Guarda una lista con su encabezado en un archivo CSV, recorriendola nodo por nodo. */
    static <T> void guardarCSV(String ruta, String encabezado, ListaEnlazada<T> lista,
                               Function<T, String> convertir) throws IOException {
        Path archivo = Path.of(ruta);
        Files.createDirectories(archivo.getParent());

        try (BufferedWriter escritor = Files.newBufferedWriter(archivo, StandardCharsets.UTF_8)) {
            escritor.write(encabezado);
            escritor.newLine();
            for (Nodo<T> actual = lista.getCabeza(); actual != null; actual = actual.siguiente) {
                escritor.write(convertir.apply(actual.dato));
                escritor.newLine();
            }
        }
    }

    /**
     * Genera todos los archivos de salida: 4 CSV limpios, errores_etl.txt y reporte_etl.txt.
     *
     * @return true si todos los archivos se escribieron correctamente
     */
    public static boolean cargarTodo(Transform transformacion) {
        try {
            guardarCSV(CARPETA_SALIDA + "/estudiantes_limpios.csv",
                    "id,nombres,apellidos,edad,carrera,semestre,promedio",
                    transformacion.getEstudiantes(), Estudiante::toCsv);
            guardarCSV(CARPETA_SALIDA + "/asignaturas_limpias.csv",
                    "codigo,nombre,nivel,creditos",
                    transformacion.getAsignaturas(), Asignatura::toCsv);
            guardarCSV(CARPETA_SALIDA + "/matriculas_limpias.csv",
                    "estudiante,asignatura,periodo,estado",
                    transformacion.getMatriculas(), Matricula::toCsv);
            guardarCSV(CARPETA_SALIDA + "/prerrequisitos_limpios.csv",
                    "origen,dependiente",
                    transformacion.getPrerequisitos(), Prerequisito::toCsv);
            guardarErrores(transformacion.getErrores());
            guardarReporte(transformacion);
            return true;
        } catch (IOException excepcion) {
            System.out.println("No se pudieron exportar los archivos: " + excepcion.getMessage());
            return false;
        }
    }

    /**
     * Escribe los errores desde la cima. Como una pila solo da acceso a la cima,
     * cada error se pasa a una pila temporal y al final se regresan todos,
     * asi la pila original queda igual que antes.
     */
    private static void guardarErrores(Pila<ErrorETL> errores) throws IOException {
        Path archivo = Path.of(CARPETA_SALIDA, "errores_etl.txt");
        Files.createDirectories(archivo.getParent());
        Pila<ErrorETL> temporal = new Pila<>();

        try (BufferedWriter escritor = Files.newBufferedWriter(archivo, StandardCharsets.UTF_8)) {
            while (!errores.estaVacia()) {
                ErrorETL error = errores.desapilar();
                temporal.apilar(error);
                escritor.write(error.toString());
                escritor.newLine();
            }
        } finally {
            while (!temporal.estaVacia()) {
                errores.apilar(temporal.desapilar());
            }
        }
    }

    /** Escribe reporte_etl.txt con la fecha y el resumen de Transform. */
    private static void guardarReporte(Transform transformacion) throws IOException {
        Path archivo = Path.of(CARPETA_SALIDA, "reporte_etl.txt");
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        String contenido = "REPORTE DEL PROCESO ETL - SmartETL-DS + IA\n"
                + "Fecha: " + fecha + "\n\n"
                + transformacion.resumen();
        Files.writeString(archivo, contenido, StandardCharsets.UTF_8);
    }
}
