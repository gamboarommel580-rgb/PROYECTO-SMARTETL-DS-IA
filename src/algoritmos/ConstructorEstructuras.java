package algoritmos;

import estructuras.ArbolBST;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import model.Asignatura;
import model.Estudiante;
import model.Prerequisito;

/** Arma el BST y el grafo a partir de los datos limpios del ETL. */
public class ConstructorEstructuras {

    /** Inserta cada estudiante valido en el BST usando su ID como clave. */
    public static ArbolBST<String, Estudiante> construirBST(ListaEnlazada<Estudiante> estudiantes) {
        ArbolBST<String, Estudiante> arbol = new ArbolBST<>();
        for (Nodo<Estudiante> actual = estudiantes.getCabeza(); actual != null; actual = actual.siguiente) {
            arbol.insertar(actual.dato.getId(), actual.dato);
        }
        return arbol;
    }

    /**
     * Cada asignatura es un vertice y cada prerrequisito una arista origen -> dependiente.
     * Se agregan primero todas las asignaturas para incluir tambien las que no tienen relaciones.
     */
    public static Grafo<String> construirGrafo(ListaEnlazada<Asignatura> asignaturas,
                                               ListaEnlazada<Prerequisito> prerequisitos) {
        Grafo<String> grafo = new Grafo<>();
        for (Nodo<Asignatura> a = asignaturas.getCabeza(); a != null; a = a.siguiente) {
            grafo.agregarVertice(a.dato.getCodigo());
        }
        for (Nodo<Prerequisito> p = prerequisitos.getCabeza(); p != null; p = p.siguiente) {
            grafo.agregarArista(p.dato.getOrigen(), p.dato.getDependiente());
        }
        return grafo;
    }
}
