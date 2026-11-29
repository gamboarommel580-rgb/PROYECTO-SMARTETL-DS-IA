import estructuras.ListaDoble;

/** Pruebas de la lista doblemente enlazada. */
public class ListaDobleTest {
    public static void main(String[] args) {
        ListaDoble<String> lista = new ListaDoble<>();
        comprobar(lista.estaVacia() && lista.tamanio() == 0, "lista nueva vacia");
        comprobar(lista.eliminarPrimero() == null && lista.eliminarUltimo() == null, "eliminar en lista vacia");
        comprobar(lista.obtener(0) == null && lista.primero() == null && lista.ultimo() == null, "consultas en lista vacia");
        comprobar(lista.contenido().equals("[]") && lista.contenidoInverso().equals("[]"), "contenido vacio");

        lista.agregarAlFinal("B");
        lista.agregarAlFinal("C");
        lista.agregarAlInicio("A");
        comprobar(lista.contenido().equals("[A, B, C]"), "orden normal");
        comprobar(lista.contenidoInverso().equals("[C, B, A]"), "orden inverso");
        comprobar(lista.tamanio() == 3, "tamanio 3");
        comprobar("A".equals(lista.primero()) && "C".equals(lista.ultimo()), "primero y ultimo");
        comprobar("A".equals(lista.obtener(0)) && "B".equals(lista.obtener(1)) && "C".equals(lista.obtener(2)),
                "obtener por indice");
        comprobar(lista.obtener(3) == null && lista.obtener(-1) == null, "indice fuera de rango");

        comprobar("A".equals(lista.eliminarPrimero()), "eliminar primero");
        comprobar(lista.contenido().equals("[B, C]") && lista.contenidoInverso().equals("[C, B]"), "enlaces tras eliminar primero");
        comprobar("C".equals(lista.eliminarUltimo()), "eliminar ultimo");
        comprobar(lista.contenido().equals("[B]") && lista.contenidoInverso().equals("[B]"), "queda un elemento");
        comprobar("B".equals(lista.eliminarUltimo()) && lista.estaVacia(), "vaciar por el final");

        lista.agregarAlInicio("X");
        comprobar("X".equals(lista.eliminarPrimero()) && lista.estaVacia() && lista.ultimo() == null, "reutilizar tras vaciar");

        ListaDoble<Integer> grande = new ListaDoble<>();
        for (int i = 0; i < 1000; i++) {
            grande.agregarAlFinal(i);
        }
        comprobar(grande.tamanio() == 1000 && grande.obtener(0) == 0 && grande.obtener(999) == 999
                && grande.obtener(500) == 500, "1000 elementos y acceso por ambos extremos");

        System.out.println("OK: lista doble (insertar, eliminar, recorrer en ambos sentidos)");
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
