package algoritmos;

import model.Estudiante;

import java.util.Comparator;

/** Criterios de ordenamiento disponibles para los estudiantes. */
public class CriteriosOrden {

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

    /** Devuelve el criterio según la opción del menú (1 = ID, 2 = apellido, 3 = promedio). */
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
            default -> "ID";
        };
    }
}
