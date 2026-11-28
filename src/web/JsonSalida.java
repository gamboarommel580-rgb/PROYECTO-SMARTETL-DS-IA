package web;

import ia.Json;

/** Arma texto JSON a mano (sin librerias): objetos, listas y valores simples. */
public class JsonSalida {

    private final StringBuilder texto = new StringBuilder();
    private boolean primero = true;

    public static String cadena(String valor) {
        return "\"" + Json.escapar(valor == null ? "" : valor) + "\"";
    }

    /** Inicia un objeto: abre { */
    public JsonSalida objeto() {
        separar();
        texto.append('{');
        primero = true;
        return this;
    }

    public JsonSalida finObjeto() {
        texto.append('}');
        primero = false;
        return this;
    }

    public JsonSalida lista(String nombre) {
        clave(nombre);
        texto.append('[');
        primero = true;
        return this;
    }

    public JsonSalida finLista() {
        texto.append(']');
        primero = false;
        return this;
    }

    /** Abre un objeto como elemento de una lista o como valor de una clave. */
    public JsonSalida objeto(String nombre) {
        clave(nombre);
        texto.append('{');
        primero = true;
        return this;
    }

    public JsonSalida campo(String nombre, String valor) {
        clave(nombre);
        texto.append(cadena(valor));
        return this;
    }

    public JsonSalida campo(String nombre, long valor) {
        clave(nombre);
        texto.append(valor);
        return this;
    }

    public JsonSalida campo(String nombre, double valor) {
        clave(nombre);
        texto.append(Double.isFinite(valor) ? String.format(java.util.Locale.ROOT, "%.4f", valor) : "0");
        return this;
    }

    public JsonSalida campo(String nombre, boolean valor) {
        clave(nombre);
        texto.append(valor);
        return this;
    }

    /** Valor suelto dentro de una lista. */
    public JsonSalida valor(String valor) {
        separar();
        texto.append(cadena(valor));
        return this;
    }

    /** Inserta JSON ya armado como valor de una clave. */
    public JsonSalida crudo(String nombre, String json) {
        clave(nombre);
        texto.append(json);
        return this;
    }

    private void clave(String nombre) {
        separar();
        texto.append(cadena(nombre)).append(':');
    }

    private void separar() {
        if (!primero) {
            texto.append(',');
        }
        primero = false;
    }

    @Override
    public String toString() {
        return texto.toString();
    }
}
