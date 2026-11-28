package herramientas;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Genera un dataset grande y realista, pero FICTICIO, para probar el sistema con miles
 * de registros sin usar datos personales reales.
 *
 * - Los nombres se arman combinando listas de nombres y apellidos comunes en Ecuador,
 *   asi que cualquier coincidencia con una persona real es casual.
 * - Las cedulas cumplen el formato ecuatoriano (provincia 01-24, tercer digito menor
 *   a 6 y digito verificador por modulo 10), pero se generan al azar.
 * - Cerca del 3 % de las filas lleva un error a proposito para probar Transform.
 *
 * Uso: java -cp bin herramientas.GeneradorDataset [cantidad] [carpeta]
 * Por defecto: 80000 estudiantes en data/masivo.
 */
public class GeneradorDataset {

    private static final String[] NOMBRES_MUJER = {
            "Ana", "Maria", "Andrea", "Daniela", "Gabriela", "Sofia", "Valeria", "Camila", "Paola", "Karla",
            "Fernanda", "Domenica", "Emily", "Nicole", "Kerly", "Mishell", "Erika", "Jessica", "Lizbeth", "Tatiana",
            "Dayana", "Evelyn", "Elena", "Carolina", "Belen", "Mayra", "Johanna", "Alejandra", "Veronica", "Lucia"};

    private static final String[] NOMBRES_HOMBRE = {
            "Jose", "Luis", "Carlos", "Juan", "Diego", "Mateo", "Sebastian", "Alejandro", "David", "Kevin",
            "Bryan", "Jorge", "Josue", "Steven", "Rommel", "Esteban", "Gabriel", "Cristian", "Fabricio", "Patricio",
            "Wilson", "Byron", "Alexis", "Joel", "Jhon", "Santiago", "Martin", "Andres", "Pablo", "Ricardo"};

    private static final String[] APELLIDOS = {
            "Garcia", "Rodriguez", "Lopez", "Martinez", "Sanchez", "Perez", "Gomez", "Torres", "Vargas", "Moreno",
            "Castillo", "Mendoza", "Ramos", "Vega", "Cruz", "Nunez", "Espinoza", "Gamboa", "Araujo", "Villacis",
            "Paredes", "Salazar", "Chicaiza", "Toapanta", "Quishpe", "Guaman", "Caiza", "Lascano", "Sailema", "Pilco",
            "Naranjo", "Viteri", "Altamirano", "Freire", "Proano", "Zurita", "Mayorga", "Barona", "Medina", "Silva",
            "Jaramillo", "Cevallos", "Andrade", "Ortiz", "Rivera", "Herrera", "Aguilar", "Valencia", "Yanez", "Paucar"};

    private static final String[] ASIGNATURAS = {"IS101", "IS102", "ED201", "BD201", "AL301", "MD101", "SO301", "IS401"};

    public static void main(String[] args) throws IOException {
        int cantidad = args.length > 0 ? Integer.parseInt(args[0]) : 80000;
        String carpeta = args.length > 1 ? args[1] : "data/masivo";
        generar(cantidad, carpeta, 2026);
        System.out.println("Dataset generado en " + carpeta + " con " + cantidad + " estudiantes.");
    }

    public static void generar(int cantidad, String carpeta, long semilla) throws IOException {
        Random azar = new Random(semilla);
        Path destino = Path.of(carpeta);
        Files.createDirectories(destino);

        String[] ids = new String[cantidad];
        try (BufferedWriter escritor = Files.newBufferedWriter(destino.resolve("estudiantes.csv"), StandardCharsets.UTF_8)) {
            escritor.write("id,nombres,apellidos,edad,carrera,semestre,promedio");
            escritor.newLine();
            for (int i = 0; i < cantidad; i++) {
                ids[i] = cedula(azar);
                String[] lista = azar.nextBoolean() ? NOMBRES_MUJER : NOMBRES_HOMBRE;
                String primero = elegir(lista, azar);
                String segundo = elegir(lista, azar);
                while (segundo.equals(primero)) {
                    segundo = elegir(lista, azar);
                }
                String nombres = primero + " " + segundo;
                String apellidos = elegir(APELLIDOS, azar) + " " + elegir(APELLIDOS, azar);
                int edad = 17 + azar.nextInt(14);
                int semestre = 1 + azar.nextInt(10);
                double promedio = Math.round((5 + azar.nextDouble() * 5) * 100) / 100.0;
                String fila = ids[i] + "," + nombres + "," + apellidos + "," + edad
                        + ",Ingenieria de Software," + semestre + "," + promedio;
                escritor.write(conErrorOcasional(fila, ids, i, azar));
                escritor.newLine();
            }
        }

        try (BufferedWriter escritor = Files.newBufferedWriter(destino.resolve("matriculas.csv"), StandardCharsets.UTF_8)) {
            escritor.write("estudiante,asignatura,periodo,estado");
            escritor.newLine();
            for (int i = 0; i < cantidad; i++) {
                // 1 a 3 materias distintas: se toman a partir de una posicion al azar
                int materias = 1 + azar.nextInt(3);
                int desde = azar.nextInt(ASIGNATURAS.length);
                for (int m = 0; m < materias; m++) {
                    String estado = azar.nextInt(10) == 0 ? "RETIRADA" : "ACTIVA";
                    escritor.write(ids[i] + "," + ASIGNATURAS[(desde + m) % ASIGNATURAS.length] + ",2026A," + estado);
                    escritor.newLine();
                }
            }
        }

        // Asignaturas y prerrequisitos: los mismos del dataset base
        Files.copy(Path.of("data/asignaturas.csv"), destino.resolve("asignaturas.csv"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.copy(Path.of("data/prerrequisitos.csv"), destino.resolve("prerrequisitos.csv"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Cedula ecuatoriana valida generada al azar.
     * Digito verificador (modulo 10): los digitos en posicion impar se multiplican por 2
     * (si pasan de 9 se les resta 9), se suman todos y se toma lo que falta para la decena.
     */
    public static String cedula(Random azar) {
        int[] d = new int[10];
        int provincia = 1 + azar.nextInt(24);
        d[0] = provincia / 10;
        d[1] = provincia % 10;
        d[2] = azar.nextInt(6);
        for (int i = 3; i < 9; i++) {
            d[i] = azar.nextInt(10);
        }
        d[9] = digitoVerificador(d);
        StringBuilder texto = new StringBuilder();
        for (int digito : d) {
            texto.append(digito);
        }
        return texto.toString();
    }

    public static int digitoVerificador(int[] d) {
        int suma = 0;
        for (int i = 0; i < 9; i++) {
            int valor = i % 2 == 0 ? d[i] * 2 : d[i];
            suma += valor > 9 ? valor - 9 : valor;
        }
        return (10 - suma % 10) % 10;
    }

    /** Mete un error en mas o menos el 3 % de las filas, como pasaria con datos reales. */
    private static String conErrorOcasional(String fila, String[] ids, int i, Random azar) {
        if (azar.nextInt(100) >= 3) {
            return fila;
        }
        String[] campos = fila.split(",");
        switch (azar.nextInt(6)) {
            case 0 -> campos[0] = campos[0].substring(0, 9);                         // ID incompleto
            case 1 -> campos[3] = String.valueOf(12 + azar.nextInt(3));             // menor de edad
            case 2 -> campos[6] = "1" + (1 + azar.nextInt(5)) + ".0";                // promedio mayor a 10
            case 3 -> campos[1] = "";                                               // nombre vacio
            case 4 -> campos[5] = "x";                                              // semestre no numerico
            default -> {                                                            // ID repetido
                if (i > 0) {
                    campos[0] = ids[azar.nextInt(i)];
                    ids[i] = campos[0];
                }
            }
        }
        return String.join(",", campos);
    }

    private static String elegir(String[] opciones, Random azar) {
        return opciones[azar.nextInt(opciones.length)];
    }
}
