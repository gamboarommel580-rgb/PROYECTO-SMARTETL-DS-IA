import estructuras.Cola;
import estructuras.ListaEnlazada;
import etl.Extract;
import etl.Transform;

/** Casos borde del ETL: comillas en el CSV, duplicados y listas. */
public class ETLCasosBordeTest {
    public static void main(String[] args) {
        // 1. Un campo con coma entre comillas no debe partirse
        String[] campos = Extract.separarCampos("0000000012,Ana,\"Vera, Soto\",20");
        comprobar(campos.length == 4 && campos[2].equals("Vera, Soto"), "CSV con comillas");

        // 2. Si la primera aparicion de un ID es invalida, la segunda valida se acepta
        Cola<String[]> cola = new Cola<>();
        cola.encolar(new String[]{"0000000010", "Luis", "Paz", "15", "Software", "1", "8.0"});
        cola.encolar(new String[]{"0000000010", "Luis", "Paz", "18", "Software", "1", "8.0"});
        cola.encolar(new String[]{"0000000010", "Luis", "Paz", "18", "Software", "1", "8.0"});
        Transform transformacion = new Transform();
        transformacion.estudiantes(cola);
        comprobar(transformacion.getEstudiantes().tamanio() == 1, "segunda aparicion valida aceptada");
        comprobar(transformacion.getErrores().tamanio() == 2, "edad invalida + duplicado real");
        comprobar(transformacion.getProcesados() == 3, "contador de procesados");

        // 3. Nombres normalizados
        comprobar(transformacion.getEstudiantes().obtener(0).getNombres().equals("Luis"), "normalizacion");

        // 4. Lista enlazada: insertar al final, eliminar el ultimo y volver a insertar
        ListaEnlazada<Integer> lista = new ListaEnlazada<>();
        lista.insertarFinal(1);
        lista.insertarFinal(2);
        lista.insertarFinal(3);
        comprobar(lista.eliminar(3) && lista.tamanio() == 2, "eliminar ultimo");
        lista.insertarFinal(4);
        comprobar(lista.obtener(2) == 4, "puntero al ultimo actualizado");
        comprobar(lista.eliminar(1) && lista.obtener(0) == 2, "eliminar cabeza");
        comprobar(!lista.eliminar(99), "eliminar inexistente");

        // 5. Promedio NaN se rechaza y un nombre con coma se exporta entre comillas
        Cola<String[]> otra = new Cola<>();
        otra.encolar(new String[]{"0000000020", "Ana", "Vera", "20", "Software", "2", "NaN"});
        otra.encolar(new String[]{"0000000021", "Juan, Jose", "Paz", "20", "Software", "2", "8"});
        Transform t2 = new Transform();
        t2.estudiantes(otra);
        comprobar(t2.getEstudiantes().tamanio() == 1, "NaN rechazado");
        String csv = t2.getEstudiantes().obtener(0).toCsv();
        comprobar(Extract.separarCampos(csv).length == 7 && csv.contains("\"Juan, Jose\""), "CSV de salida legible");

        // 6. Eliminar un estudiante tambien quita sus matriculas
        etl.Transform t3 = new etl.Transform();
        t3.estudiantes(etl.Extract.leerCSV("data/estudiantes.csv"));
        t3.asignaturas(etl.Extract.leerCSV("data/asignaturas.csv"));
        t3.matriculas(etl.Extract.leerCSV("data/matriculas.csv"));
        int antes = t3.getMatriculas().tamanio();
        model.Estudiante e1 = t3.getEstudiantes().obtener(0);
        int quitadas = t3.quitarEstudiante(e1);
        comprobar(quitadas >= 0 && t3.getMatriculas().tamanio() == antes - quitadas, "matriculas del eliminado");
        for (estructuras.Nodo<model.Matricula> n = t3.getMatriculas().getCabeza(); n != null; n = n.siguiente) {
            comprobar(!n.dato.getEstudiante().equals(e1.getId()), "no quedan matriculas huerfanas");
        }

        // 7. Columnas de mas (nombre con coma sin comillas) o de menos, con el ID en el error
        Cola<String[]> columnas = new Cola<>();
        columnas.encolar(Extract.separarCampos("0000000030,Juan, Jose,Paz,20,Software,2,8"));
        columnas.encolar(Extract.separarCampos("0000000031,Ana,Vera"));
        Transform t4 = new Transform();
        t4.estudiantes(columnas);
        model.ErrorETL faltan = t4.getErrores().desapilar();
        model.ErrorETL sobran = t4.getErrores().desapilar();
        comprobar(sobran.getMotivo().equals("COLUMNAS_DE_MAS") && sobran.getIdentificador().equals("0000000030"),
                "columnas de mas con su ID");
        comprobar(faltan.getMotivo().equals("DATOS_INCOMPLETOS") && faltan.getIdentificador().equals("0000000031"),
                "columnas de menos con su ID");
        Cola<String[]> sobraEnAsignatura = new Cola<>();
        sobraEnAsignatura.encolar(new String[]{"IS999", "Prueba", "1", "4", "extra"});
        Transform t5 = new Transform();
        t5.asignaturas(sobraEnAsignatura);
        comprobar(t5.getAsignaturas().estaVacia() && t5.getErrores().cima().getMotivo().equals("COLUMNAS_DE_MAS"),
                "asignatura con columna de mas");

        // 8. Promedios que Double.parseDouble acepta pero no son un numero decimal simple
        String[] raros = {"8.5f", "1e0", "0x1p3", "NaN", "Infinity", "8,5", " "};
        for (String promedio : raros) {
            Cola<String[]> c = new Cola<>();
            c.encolar(new String[]{"0000000040", "Ana", "Vera", "20", "Software", "2", promedio});
            Transform t6 = new Transform();
            t6.estudiantes(c);
            comprobar(t6.getEstudiantes().estaVacia() && t6.getErrores().cima().getMotivo().equals("FORMATO_NUMERICO"),
                    "promedio con formato invalido: " + promedio);
        }
        Cola<String[]> validos = new Cola<>();
        validos.encolar(new String[]{"0000000041", "Ana", "Vera", "20", "Software", "2", " 9 "});
        validos.encolar(new String[]{"0000000042", "Ana", "Vera", "20", "Software", "2", "9.75"});
        validos.encolar(new String[]{"0000000043", "Ana", "Vera", "20", "Software", "2", "-1"});
        Transform t7 = new Transform();
        t7.estudiantes(validos);
        comprobar(t7.getEstudiantes().tamanio() == 2 && t7.getErrores().cima().getMotivo().equals("RANGO_PROMEDIO"),
                "9 y 9.75 validos; -1 fuera de rango");

        // 9. Matricula o prerrequisito con un campo vacio: CAMPO_OBLIGATORIO, no referencia inconsistente
        Cola<String[]> matriculas = new Cola<>();
        matriculas.encolar(new String[]{"0000000001", "", "2026A", "ACTIVA"});
        matriculas.encolar(new String[]{"", "IS101", "2026A", "ACTIVA"});
        matriculas.encolar(new String[]{"0000000001", "IS101", "2026A", " "});
        matriculas.encolar(new String[]{"0000000099", "IS101", "2026A", "ACTIVA"});
        Cola<String[]> relaciones = new Cola<>();
        relaciones.encolar(new String[]{"IS101", ""});
        etl.Transform t8 = new etl.Transform();
        t8.estudiantes(etl.Extract.leerCSV("data/estudiantes.csv"));
        t8.asignaturas(etl.Extract.leerCSV("data/asignaturas.csv"));
        int erroresBase = t8.getErrores().tamanio();
        t8.matriculas(matriculas);
        t8.prerequisitos(relaciones);
        String[] esperados = {"CAMPO_OBLIGATORIO", "REFERENCIA_INCONSISTENTE", "CAMPO_OBLIGATORIO",
            "CAMPO_OBLIGATORIO", "CAMPO_OBLIGATORIO"};
        comprobar(t8.getErrores().tamanio() == erroresBase + 5, "cinco errores nuevos");
        for (String motivo : esperados) {
            comprobar(t8.getErrores().desapilar().getMotivo().equals(motivo), "motivo " + motivo);
        }
        // 10. Conteo de errores por motivo
        comprobar(t2.getCantidadErrores("RANGO_PROMEDIO") == 0 && t7.getCantidadErrores("RANGO_PROMEDIO") == 1,
        "conteo por motivo");

        System.out.println("OK: casos borde del ETL y de la lista enlazada");
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
