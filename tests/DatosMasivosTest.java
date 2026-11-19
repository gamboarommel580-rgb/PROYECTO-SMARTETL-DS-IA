import etl.Extract;
import etl.Transform;
import herramientas.GeneradorDataset;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/** El sistema con decenas de miles de registros ficticios, y cedulas con digito verificador. */
public class DatosMasivosTest {
    public static void main(String[] args) throws Exception {
        // Ejemplo de cedula con digito verificador conocido: 1710034065
        comprobar(GeneradorDataset.digitoVerificador(new int[]{1, 7, 1, 0, 0, 3, 4, 0, 6, 0}) == 5, "modulo 10");
        String cedula = GeneradorDataset.cedula(new Random(1));
        comprobar(cedula.length() == 10, "cedula de 10 digitos");

        String carpeta = "output/prueba_masiva";
        GeneradorDataset.generar(50000, carpeta, 7);
        long inicio = System.nanoTime();
        Transform t = new Transform();
        t.estudiantes(Extract.leerCSV(carpeta + "/estudiantes.csv"));
        t.asignaturas(Extract.leerCSV(carpeta + "/asignaturas.csv"));
        t.matriculas(Extract.leerCSV(carpeta + "/matriculas.csv"));
        t.prerequisitos(Extract.leerCSV(carpeta + "/prerrequisitos.csv"));
        double segundos = (System.nanoTime() - inicio) / 1e9;

        int estudiantes = t.getEstudiantes().tamanio();
        comprobar(estudiantes > 47000 && estudiantes < 50000, "la mayoria es valida y hay errores");
        comprobar(t.getErrores().tamanio() > 500, "se detectan los errores sembrados");
        comprobar(t.getMatriculas().tamanio() > 50000, "matriculas validas");
        comprobar(segundos < 15, "ETL de 50 000 estudiantes en menos de 15 s (tardo " + segundos + ")");

        Files.walk(Path.of(carpeta)).sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        System.out.printf("OK: 50 000 estudiantes ficticios procesados en %.2f s (%d validos, %d errores)%n",
                segundos, estudiantes, t.getErrores().tamanio());
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
