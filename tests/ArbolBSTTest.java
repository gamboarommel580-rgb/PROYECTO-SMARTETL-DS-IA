import estructuras.ArbolBST;
import estructuras.ListaEnlazada;
import estructuras.Nodo;

/** Insercion, busqueda, los tres casos de eliminacion, recorridos y altura del BST. */
public class ArbolBSTTest {
    public static void main(String[] args) {
        ArbolBST<Integer, String> arbol = new ArbolBST<>();
        int[] claves = {50, 30, 70, 20, 40, 60, 80, 35};
        for (int clave : claves) {
            arbol.insertar(clave, "v" + clave);
        }
        comprobar(!arbol.insertar(50, "repetido"), "no admite repetidos");
        comprobar(arbol.contarNodos() == 8, "contar nodos");
        comprobar(texto(arbol.inOrden()).equals("v20 v30 v35 v40 v50 v60 v70 v80"), "inOrden ordenado");
        comprobar(texto(arbol.preOrden()).equals("v50 v30 v20 v40 v35 v70 v60 v80"), "preOrden");
        comprobar(texto(arbol.postOrden()).equals("v20 v35 v40 v30 v60 v80 v70 v50"), "postOrden");
        comprobar(arbol.altura() == 4, "altura en niveles");
        comprobar(arbol.contarHojas() == 4, "hojas");

        comprobar("v35".equals(arbol.buscar(35)) && arbol.getUltimasComparaciones() == 4, "buscar 35");
        comprobar(arbol.buscar(99) == null, "buscar inexistente");
        comprobar(texto(arbol.caminoDeBusqueda(35)).equals("50 30 40 35"), "camino de busqueda");

        comprobar(arbol.eliminar(20), "eliminar hoja");
        comprobar(arbol.eliminar(40), "eliminar nodo con un hijo");
        comprobar(arbol.eliminar(50), "eliminar raiz con dos hijos");
        comprobar(!arbol.eliminar(50), "eliminar inexistente");
        comprobar(arbol.getRaiz().getClave() == 60, "sucesor inorden en la raiz");
        comprobar(texto(arbol.inOrden()).equals("v30 v35 v60 v70 v80"), "inOrden tras eliminar");
        comprobar(arbol.contarNodos() == 5, "conteo tras eliminar");

        // Claves ordenadas: el arbol se vuelve una lista (altura = n)
        ArbolBST<Integer, Integer> degenerado = new ArbolBST<>();
        for (int i = 1; i <= 3000; i++) {
            degenerado.insertar(i, i);
        }
        comprobar(degenerado.altura() == 3000, "arbol degenerado");
        comprobar(degenerado.alturaMinimaPosible() == 12, "altura minima posible");
        degenerado.buscar(3000);
        comprobar(degenerado.getUltimasComparaciones() == 3000, "peor caso O(n)");

        // Operaciones sobre un arbol degenerado grande sin desbordar la pila de llamadas
        ArbolBST<Integer, Integer> enorme = new ArbolBST<>();
        for (int i = 1; i <= 50000; i++) {
            enorme.insertar(i, i);
        }
        comprobar(enorme.preOrden().tamanio() == 50000 && enorme.postOrden().tamanio() == 50000, "recorridos iterativos");
        comprobar(enorme.contarHojas() == 1 && enorme.eliminar(25000) && enorme.contarNodos() == 49999, "sin recursion");

        // Arbol vacio
        ArbolBST<Integer, String> vacio = new ArbolBST<>();
        comprobar(vacio.estaVacio() && vacio.altura() == 0 && vacio.contarHojas() == 0, "arbol vacio");
        comprobar(vacio.inOrden().estaVacia() && vacio.preOrden().estaVacia() && vacio.postOrden().estaVacia(),
                "recorridos de arbol vacio");
        comprobar(!vacio.eliminar(10) && vacio.buscar(10) == null, "eliminar y buscar en arbol vacio");
        comprobar(vacio.minimo() == null && vacio.maximo() == null, "minimo y maximo de arbol vacio");

        // Minimo, maximo y rango
        ArbolBST<Integer, String> otro = new ArbolBST<>();
        for (int clave : claves) {
            otro.insertar(clave, "v" + clave);
        }
        comprobar(otro.minimo() == 20 && otro.maximo() == 80, "minimo y maximo");
        comprobar(texto(otro.buscarRango(33, 65)).equals("v35 v40 v50 v60"), "rango 33 a 65");
        comprobar(texto(otro.buscarRango(20, 20)).equals("v20"), "rango de una sola clave");
        comprobar(otro.buscarRango(81, 99).estaVacia(), "rango sin resultados");
        comprobar(otro.buscarRango(70, 30).estaVacia(), "rango invertido");

        // Eliminar todos los nodos hasta dejarlo vacio
        for (int clave : claves) {
            comprobar(otro.eliminar(clave), "eliminar " + clave);
        }
        comprobar(otro.estaVacio() && otro.contarNodos() == 0 && otro.getRaiz() == null, "vaciar el arbol");

        // Clave null: se rechaza con un mensaje claro
        boolean rechazada = false;
        try {
            otro.insertar(null, "x");
        } catch (IllegalArgumentException e) {
            rechazada = true;
        }
        comprobar(rechazada, "clave null rechazada");

        System.out.println("OK: BST insertar, buscar, eliminar (3 casos), recorridos y altura");
    }

    private static <T> String texto(ListaEnlazada<T> lista) {
        StringBuilder sb = new StringBuilder();
        for (Nodo<T> n = lista.getCabeza(); n != null; n = n.siguiente) {
            sb.append(sb.length() == 0 ? "" : " ").append(n.dato);
        }
        return sb.toString();
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
