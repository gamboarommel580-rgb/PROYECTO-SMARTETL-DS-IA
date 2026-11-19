package etl;

import estructuras.Cola;
import estructuras.ListaEnlazada;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Fase EXTRACT del ETL.
 *
 * Lee un archivo CSV en UTF-8 y encola cada fila como un arreglo de campos.
 * Se usa una cola (FIFO) para que Transform procese los registros en el mismo
 * orden en que aparecen en el archivo.
 */
public class Extract {

    /** Cantidad de lineas de datos leidas en la ultima extraccion. */
    private static int ultimasLineasLeidas;

    /**
     * Lee el archivo indicado, omite la cabecera y las lineas vacias, y
     * devuelve una cola con los registros.
     */
    public static Cola<String[]> leerCSV(String rutaArchivo) {
        Cola<String[]> colaDatos = new Cola<>();
        ultimasLineasLeidas = 0;

        try (BufferedReader lector = Files.newBufferedReader(Path.of(rutaArchivo), StandardCharsets.UTF_8)) {
            String linea;
            boolean esCabecera = true;

            while ((linea = lector.readLine()) != null) {
                if (linea.isBlank()) {
                    continue;
                }
                if (esCabecera) {
                    esCabecera = false;
                    continue;
                }
                colaDatos.encolar(separarCampos(linea));
                ultimasLineasLeidas++;
            }
        } catch (IOException e) {
            System.out.println("No se pudo leer " + rutaArchivo + ": " + e.getMessage());
        }

        return colaDatos;
    }

    /** Devuelve cuantas filas de datos se leyeron en la ultima llamada a leerCSV. */
    public static int getUltimasLineasLeidas() {
        return ultimasLineasLeidas;
    }

    /**
     * Divide una linea CSV respetando los campos entre comillas.
     * Ejemplo: 1,"Vera, Soto",20 produce [1] [Vera, Soto] [20].
     * Las comillas dobles dentro de un campo se escriben como "".
     */
    public static String[] separarCampos(String linea) {
        ListaEnlazada<String> campos = new ListaEnlazada<>();
        StringBuilder campoActual = new StringBuilder();
        boolean dentroDeComillas = false;

        for (int i = 0; i < linea.length(); i++) {
            char caracter = linea.charAt(i);

            if (caracter == '"') {
                boolean comillaEscapada = dentroDeComillas
                        && i + 1 < linea.length()
                        && linea.charAt(i + 1) == '"';
                if (comillaEscapada) {
                    campoActual.append('"');
                    i++;
                } else {
                    dentroDeComillas = !dentroDeComillas;
                }
            } else if (caracter == ',' && !dentroDeComillas) {
                campos.insertarFinal(campoActual.toString());
                campoActual.setLength(0);
            } else {
                campoActual.append(caracter);
            }
        }
        campos.insertarFinal(campoActual.toString());

        String[] resultado = new String[campos.tamanio()];
        int posicion = 0;
        while (!campos.estaVacia()) {
            resultado[posicion++] = campos.eliminarInicio();
        }
        return resultado;
    }
}
