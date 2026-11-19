package ia;

/** Ayudas para escribir diagramas Mermaid validos. */
public class Mermaid {

    /** Prepara un texto para ir dentro de ["..."] en Mermaid. */
    public static String etiqueta(Object texto) {
        return "\"" + String.valueOf(texto).replace("\"", "'").replace("\n", " ") + "\"";
    }

    /** Convierte un dato en un identificador de nodo valido (solo letras, numeros y _). */
    public static String id(Object dato) {
        return "n_" + String.valueOf(dato).replaceAll("[^A-Za-z0-9]", "_");
    }
}
