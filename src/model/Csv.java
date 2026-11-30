package model;

/** Ayuda para escribir campos CSV que Extract pueda volver a leer. */
public class Csv {

    /** Si el texto tiene coma, comillas o salto de linea, lo encierra entre comillas y duplica las comillas internas. */
    public static String campo(String texto) {
        if (texto == null) {
            return "";
        }
        if (texto.contains(",") || texto.contains("\"") || texto.contains("\n")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }
}
