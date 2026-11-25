package ia;

import estructuras.ArbolBST;
import estructuras.Cola;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.NodoArbol;
import estructuras.Vertice;
import etl.Transform;
import model.ConteoError;

/**
 * Construye los prompts que se envian a la IA con el ESTADO REAL de cada estructura.
 *
 * Todos siguen el mismo esquema: ROL, CONTEXTO, DATOS, TAREA, RESTRICCIONES,
 * FORMATO DE SALIDA y EJEMPLO DE RESPUESTA. El ejemplo usa datos inventados y
 * solo muestra la forma de la respuesta.
 *
 * Privacidad: los IDs se reemplazan por alias y solo se envian codigos de asignatura
 * y conteos agregados. Nunca se envian IDs, nombres, edades ni promedios.
 */
public class GeneradorPrompt {

    private static final String ROL = "Eres un docente de Estructuras de Datos que revisa, en una defensa, "
            + "el proyecto Java SmartETL-DS de un grupo de tercer semestre. Explicas con palabras sencillas "
            + "lo que muestra la estructura concreta que te envian.";

    /** Reglas comunes a las explicaciones de arbol, grafo y errores. */
    private static final String RESTRICCIONES = "- Responde en espanol, en un maximo de 12 lineas.\n"
            + "- Usa solo la informacion de la seccion DATOS; no inventes nodos, vertices ni cifras.\n"
            + "- Cada punto debe citar al menos un elemento concreto de DATOS (alias, codigo o conteo).\n"
            + "- No escribas definiciones genericas de libro ni teoria que no se aplique a estos datos.\n"
            + "- No intentes deducir datos personales: los alias no corresponden a personas.\n"
            + "- Sin saludo, sin introduccion y sin conclusion fuera del formato pedido.";

    /** Maximo de nodos que se describen en el prompt, para no enviar textos enormes. */
    private static final int MAX_NODOS_PROMPT = 60;

    /** Maximo de pasos de la traza que se envian para pedir un flujograma. */
    private static final int MAX_PASOS_PROMPT = 40;

    /**
     * Describe el BST nodo por nodo: clave, hijo izquierdo y derecho.
     * Las claves (IDs) se reemplazan por alias E01, E02... segun su orden InOrden, asi
     * la IA ve la forma real del arbol pero no recibe ningun identificador.
     */
    public static <K extends Comparable<K>, V> String explicarArbol(ArbolBST<K, V> arbol) {
        ListaEnlazada<K> ordenadas = arbol.clavesInOrden();
        StringBuilder datos = new StringBuilder();
        datos.append("Nodos: ").append(arbol.contarNodos())
                .append(" | altura (en niveles, la raiz es el nivel 1): ").append(arbol.altura())
                .append(" | altura minima posible: ").append(arbol.alturaMinimaPosible())
                .append(" | hojas: ").append(arbol.contarHojas()).append('\n');
        datos.append("Raiz: ").append(arbol.estaVacio() ? "ninguna" : alias(ordenadas, arbol.getRaiz().getClave())).append('\n');
        datos.append("Estructura por niveles (nodo -> izquierdo, derecho):\n");

        if (!arbol.estaVacio()) {
            Cola<NodoArbol<K, V>> cola = new Cola<>();
            cola.encolar(arbol.getRaiz());
            int descritos = 0;
            while (!cola.estaVacia() && descritos < MAX_NODOS_PROMPT) {
                NodoArbol<K, V> nodo = cola.desencolar();
                datos.append("- ").append(alias(ordenadas, nodo.getClave())).append(" -> ")
                        .append(nodo.getIzquierdo() == null ? "null" : alias(ordenadas, nodo.getIzquierdo().getClave()))
                        .append(", ")
                        .append(nodo.getDerecho() == null ? "null" : alias(ordenadas, nodo.getDerecho().getClave()))
                        .append('\n');
                if (nodo.getIzquierdo() != null) {
                    cola.encolar(nodo.getIzquierdo());
                }
                if (nodo.getDerecho() != null) {
                    cola.encolar(nodo.getDerecho());
                }
                descritos++;
            }
            if (arbol.contarNodos() > MAX_NODOS_PROMPT) {
                datos.append("(se omiten ").append(arbol.contarNodos() - MAX_NODOS_PROMPT).append(" nodos)\n");
            }
        }

        return armar(ROL,
                "El programa indexa en un arbol binario de busqueda (BST) los estudiantes validos que dejo el ETL. "
                        + "La clave es el ID del estudiante. Los IDs se reemplazaron por alias E01, E02, ... que "
                        + "respetan el orden de las claves (E01 es la menor). El BST se compara con la busqueda "
                        + "secuencial en una lista enlazada.",
                datos.toString(),
                "1. Di si este arbol esta balanceado, casi balanceado o degenerado, comparando su altura real con la minima.\n"
                        + "2. Calcula cuantas comparaciones cuesta en el peor caso buscar un ID en este arbol y "
                        + "comparalo con la busqueda secuencial sobre los mismos nodos.\n"
                        + "3. Explica que pasaria con este arbol si los IDs se insertaran ya ordenados.",
                RESTRICCIONES,
                "Exactamente tres lineas numeradas, cada una con su etiqueta:\n"
                        + "1. Forma: ...\n2. Costo de busqueda: ...\n3. Insercion ordenada: ...",
                "1. Forma: con 7 nodos y altura 3 el arbol esta balanceado; la raiz K04 tiene como hijos a K02 y K06.\n"
                        + "2. Costo de busqueda: buscar K07 cuesta 3 comparaciones (K04, K06, K07) frente a 7 en la lista.\n"
                        + "3. Insercion ordenada: si llegaran K01..K07 en orden, cada nodo tendria solo hijo derecho "
                        + "y la altura subiria a 7.");
    }

    /** Alias E01, E02... segun la posicion de la clave en el recorrido InOrden. */
    private static <K> String alias(ListaEnlazada<K> ordenadas, K clave) {
        return String.format("E%02d", ordenadas.posicionDe(clave) + 1);
    }

    /** Describe el grafo con su lista de adyacencia y el resultado de la busqueda de ciclos. */
    public static <T> String explicarGrafo(Grafo<T> grafo, ListaEnlazada<T> ciclo) {
        StringBuilder datos = new StringBuilder();
        datos.append("Vertices: ").append(grafo.cantidadVertices())
                .append(" | aristas: ").append(grafo.cantidadAristas()).append('\n');
        datos.append("Lista de adyacencia:\n").append(grafo.conexiones());
        datos.append("Asignaturas a las que no llega ninguna arista: ").append(texto(sinPrerrequisitos(grafo), ", ")).append('\n');
        datos.append("Ciclo detectado por DFS: ")
                .append(ciclo == null || ciclo.estaVacia() ? "ninguno" : texto(ciclo, " -> ")).append('\n');

        return armar(ROL,
                "El programa representa la malla curricular como un grafo dirigido con listas de adyacencia propias. "
                        + "Cada vertice es el codigo de una asignatura y la arista A -> [B] significa que A es "
                        + "prerrequisito de B. BFS usa la cola del proyecto y DFS usa la pila.",
                datos.toString(),
                "1. Indica que asignaturas se pueden cursar sin prerrequisitos.\n"
                        + "2. Senala la asignatura mas critica de este grafo (de la que dependen mas materias, directa "
                        + "o indirectamente) y que se bloquea si se reprueba.\n"
                        + "3. Explica el resultado de la busqueda de ciclos y que significaria un ciclo para un estudiante.",
                RESTRICCIONES,
                "Exactamente tres lineas numeradas, cada una con su etiqueta:\n"
                        + "1. Puntos de entrada: ...\n2. Asignatura critica: ...\n3. Ciclos: ...",
                "1. Puntos de entrada: AAA100 y BBB100 no tienen prerrequisitos.\n"
                        + "2. Asignatura critica: AAA200, porque de ella dependen AAA300 y AAA400.\n"
                        + "3. Ciclos: no hay; si existiera AAA300 -> AAA200 nadie podria cursar ninguna de las dos.");
    }

    /** Solo envia los conteos agregados de errores, nunca los registros. */
    public static String analizarErrores(Transform t) {
        int errores = t.getErrores().tamanio();
        double porcentaje = t.getProcesados() == 0 ? 0 : 100.0 * errores / t.getProcesados();
        StringBuilder datos = new StringBuilder();
        datos.append("Registros procesados: ").append(t.getProcesados()).append('\n');
        datos.append("Registros validos: ").append(t.getValidos()).append('\n');
        datos.append("Total de errores: ").append(errores).append('\n');
        datos.append("Porcentaje descartado: ").append(Math.round(porcentaje * 10) / 10.0).append(" %\n");
        datos.append("Errores por motivo:\n");
        for (Nodo<ConteoError> n = t.getEstadisticas().getCabeza(); n != null; n = n.siguiente) {
            datos.append(n.dato.getMotivo()).append(": ").append(n.dato.getCantidad()).append('\n');
        }

        return armar(ROL,
                "El programa ejecuto un ETL sobre archivos CSV de un sistema academico (estudiantes, asignaturas, "
                        + "matriculas y prerrequisitos). Transform valida cada registro: los validos van a una lista "
                        + "enlazada y los invalidos a una pila de errores. Antes de consultarte, el programa ya conto "
                        + "los errores por motivo; solo recibes esos conteos.",
                datos.toString(),
                "1. Resume cuantos registros se descartaron y que porcentaje representan.\n"
                        + "2. Interpreta el motivo mas frecuente y que dice de la calidad de la fuente.\n"
                        + "3. Propone dos mejoras concretas para la fuente de datos, ligadas a los motivos observados.",
                RESTRICCIONES,
                "Exactamente cuatro lineas numeradas, cada una con su etiqueta:\n"
                        + "1. Resumen: ...\n2. Patron principal: ...\n3. Mejora 1: ...\n4. Mejora 2: ...",
                "1. Resumen: de 400 registros se descartaron 100 (25,0 %).\n"
                        + "2. Patron principal: el promedio invalido es el motivo mas comun (45 casos), asi que la "
                        + "fuente no controla el rango 0 a 10.\n"
                        + "3. Mejora 1: validar el promedio en el formulario de origen antes de exportar.\n"
                        + "4. Mejora 2: exigir el identificador con su formato para bajar los 30 casos incorrectos.");
    }

    /** Pide a la IA un flujograma Mermaid a partir de la traza real de un proceso. */
    public static String flujogramaDesdeTraza(String proceso, ListaEnlazada<String> traza) {
        StringBuilder datos = new StringBuilder("Traza real de ejecucion, en orden:\n");
        int pasos = 0;
        for (Nodo<String> n = traza.getCabeza(); n != null && pasos < MAX_PASOS_PROMPT; n = n.siguiente, pasos++) {
            datos.append(pasos + 1).append(". ").append(n.dato).append('\n');
        }
        if (traza.tamanio() > MAX_PASOS_PROMPT) {
            datos.append("(se omiten ").append(traza.tamanio() - MAX_PASOS_PROMPT).append(" pasos)\n");
        }

        return armar("Eres un asistente que dibuja flujogramas en sintaxis Mermaid para el proyecto de Estructuras "
                        + "de Datos SmartETL-DS. Tu salida se dibuja directamente, por eso debe ser Mermaid valido.",
                "El programa ejecuto el recorrido " + proceso + " sobre el grafo de prerrequisitos y registro cada "
                        + "operacion sobre su estructura (la cola en BFS, la pila en DFS). Los codigos son asignaturas.",
                datos.toString(),
                "Dibuja un flowchart TD que represente este proceso " + proceso + " paso a paso, tal como ocurrio "
                        + "en la traza: cada operacion de encolar, desencolar, apilar o desapilar y el contenido de "
                        + "la estructura despues de ella.",
                "- Usa solo los pasos y codigos de la traza; no agregues vertices que no aparecen.\n"
                        + "- Inicio y fin con ([texto]); decisiones con {texto}; pasos con [texto].\n"
                        + "- Identificadores de nodo cortos y sin espacios (P1, P2, ...).\n"
                        + "- Dentro de los textos no uses comillas, corchetes, llaves ni parentesis.\n"
                        + "- Como maximo 45 nodos.",
                "Solo un bloque de codigo ```mermaid que empiece con flowchart TD, sin texto antes ni despues.",
                "```mermaid\nflowchart TD\n    I([Inicio]) --> P1[Encolar X1 - cola X1]\n"
                        + "    P1 --> P2[Desencolar y visitar X1 - cola vacia]\n"
                        + "    P2 --> P3[Encolar X2 vecino de X1 - cola X2]\n"
                        + "    P3 --> D{Cola vacia?}\n    D -->|No| P2\n    D -->|Si| F([Fin])\n```");
    }

    /** Une las siete secciones del prompt con encabezados fijos. */
    private static String armar(String rol, String contexto, String datos, String tarea, String restricciones,
                                String formato, String ejemplo) {
        return "## ROL\n" + rol + "\n\n"
                + "## CONTEXTO\n" + contexto + "\n\n"
                + "## DATOS\n" + datos.trim() + "\n\n"
                + "## TAREA\n" + tarea + "\n\n"
                + "## RESTRICCIONES\n" + restricciones + "\n\n"
                + "## FORMATO DE SALIDA\n" + formato + "\n\n"
                + "## EJEMPLO DE RESPUESTA (datos inventados, solo muestra la forma)\n" + ejemplo;
    }

    private static <T> String texto(ListaEnlazada<T> lista, String separador) {
        StringBuilder sb = new StringBuilder();
        for (Nodo<T> n = lista.getCabeza(); n != null; n = n.siguiente) {
            sb.append(sb.length() == 0 ? "" : separador).append(n.dato);
        }
        return sb.length() == 0 ? "ninguna" : sb.toString();
    }

    /** Asignaturas sin prerrequisitos (nadie apunta a ellas). Lo usa tambien la explicacion local. */
    public static <T> ListaEnlazada<T> sinPrerrequisitos(Grafo<T> grafo) {
        ListaEnlazada<T> resultado = new ListaEnlazada<>();
        for (Nodo<Vertice<T>> v = grafo.getVertices().getCabeza(); v != null; v = v.siguiente) {
            if (grafo.predecesores(v.dato.getDato()).estaVacia()) {
                resultado.insertarFinal(v.dato.getDato());
            }
        }
        return resultado;
    }
}
