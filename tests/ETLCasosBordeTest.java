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
        comprobar(transformacion.estudiantes.tamanio() == 1, "segunda aparicion valida aceptada");
        comprobar(transformacion.errores.tamanio() == 2, "edad invalida + duplicado real");
        comprobar(transformacion.getProcesados() == 3, "contador de procesados");

        // 3. Nombres normalizados
        comprobar(transformacion.estudiantes.obtener(0).getNombres().equals("Luis"), "normalizacion");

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

        System.out.println("OK: casos borde del ETL y de la lista enlazada");
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
