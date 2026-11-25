package algoritmos;

import model.Asignatura;
import model.Estudiante;

import java.util.Comparator;

/** Criterios de ordenamiento: 1 a 3 para estudiantes y 4 para asignaturas. */
public class CriteriosOrden {

    /** Opcion del menu que ordena asignaturas en lugar de estudiantes. */
    public static final int OPCION_CODIGO_ASIGNATURA = 4;

    public static final Comparator<Asignatura> POR_CODIGO_ASIGNATURA =
            (a, b) -> a.getCodigo().compareTo(b.getCodigo());

    public static final Comparator<Estudiante> POR_ID =
            (a, b) -> a.getId().compareTo(b.getId());

    public static final Comparator<Estudiante> POR_APELLIDO =
            (a, b) -> {
                int resultado = a.getApellidos().compareToIgnoreCase(b.getApellidos());
                return resultado != 0 ? resultado : a.getNombres().compareToIgnoreCase(b.getNombres());
            };

    /** De mayor a menor promedio. */
    public static final Comparator<Estudiante> POR_PROMEDIO_DESC =
            (a, b) -> Double.compare(b.getPromedio(), a.getPromedio());

    /** Devuelve el criterio segun la opcion del menu (1 = ID, 2 = apellido, 3 = promedio). */
    public static Comparator<Estudiante> segunOpcion(int opcion) {
        return switch (opcion) {
            case 2 -> POR_APELLIDO;
            case 3 -> POR_PROMEDIO_DESC;
            default -> POR_ID;
        };
    }

    public static String nombre(int opcion) {
        return switch (opcion) {
            case 2 -> "apellido";
            case 3 -> "promedio (mayor a menor)";
            case OPCION_CODIGO_ASIGNATURA -> "codigo de asignatura";
            default -> "ID";
        };
    }
}
