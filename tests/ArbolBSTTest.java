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
