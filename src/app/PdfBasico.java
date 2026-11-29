package app;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * Escritor de PDF minimo, sin librerias: texto (Helvetica y Courier), titulos, parrafos con
 * salto de linea automatico, tablas de texto fijo e imagenes. Pasa de pagina solo cuando
 * hace falta y numera las hojas.
 *
 * Un PDF es un archivo de objetos numerados (catalogo, paginas, fuentes, imagenes y el
 * contenido de cada pagina) mas una tabla xref con la posicion de cada objeto.
 */
public class PdfBasico {

    private static final double ANCHO_PAGINA = 595;
    private static final double ALTO_PAGINA = 842;
    private static final double MARGEN = 42;
    private static final double MARGEN_INFERIOR = 54;
    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    /** Anchos de Helvetica (milesimas de em) para los caracteres 32 a 126. */
    private static final int[] ANCHOS = {
        278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
        556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
        1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
        667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
        333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
        556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584};

    private final ByteArrayOutputStream cuerpo = new ByteArrayOutputStream();
    private final StringBuilder[] contenidos = new StringBuilder[400];
    private final String[][] imagenesPagina = new String[400][40];
    private final int[] cantidadImagenesPagina = new int[400];
    private final byte[][] imagenesDatos = new byte[400][];
    private final int[][] imagenesMedidas = new int[400][];
    private int totalImagenes;
    private int totalPaginas;
    private double y;
    private final String pie;

    public PdfBasico(String pie) {
        this.pie = pie;
        nuevaPagina();
    }

    public int getPaginas() {
        return totalPaginas;
    }

    // ------------------------------------------------------------------
    // Operaciones de alto nivel
    // ------------------------------------------------------------------

    public void nuevaPagina() {
        if (totalPaginas >= contenidos.length) {
            return;
        }
        contenidos[totalPaginas] = new StringBuilder();
        totalPaginas++;
        y = ALTO_PAGINA - MARGEN;
    }

    public void titulo(String texto, double tamanio) {
        asegurarEspacio(tamanio * 2.2);
        y -= tamanio;
        escribir(texto, MARGEN, y, "F2", tamanio, "0.12 0.31 0.47");
        y -= tamanio * 0.6;
    }

    public void seccion(String texto) {
        asegurarEspacio(60);
        y -= 8;
        titulo(texto, 15);
        linea();
    }

    public void subtitulo(String texto) {
        asegurarEspacio(34);
        y -= 4;
        y -= 12;
        escribir(texto, MARGEN, y, "F2", 11.5, "0.18 0.52 0.76");
        y -= 6;
    }

    public void parrafo(String texto) {
        parrafo(texto, 10, "F1");
    }

    public void parrafo(String texto, double tamanio, String fuente) {
        double ancho = ANCHO_PAGINA - 2 * MARGEN;
        for (String linea : ajustar(texto, ancho, tamanio, fuente.equals("F3"))) {
            asegurarEspacio(tamanio * 1.5);
            y -= tamanio * 1.35;
            escribir(linea, MARGEN, y, fuente, tamanio, "0.11 0.16 0.20");
        }
        y -= 4;
    }

    /** Texto de ancho fijo (tablas y salidas de consola). */
    public void mono(String texto) {
        double ancho = ANCHO_PAGINA - 2 * MARGEN;
        int masLarga = 1;
        for (String bruta : texto.split("\n", -1)) {
            masLarga = Math.max(masLarga, bruta.length());
        }
        // Si hay una linea muy larga se achica la letra para que no se corte
        double tamanio = Math.max(5.6, Math.min(7.6, ancho / (masLarga * 0.6)));
        int maximo = (int) (ancho / (tamanio * 0.6));
        for (String bruta : texto.split("\n", -1)) {
            // Dividir en renglones conserva las trazas largas del reporte.
            for (int inicio = 0; inicio < Math.max(1, bruta.length()); inicio += maximo) {
                String linea = bruta.substring(inicio, Math.min(inicio + maximo, bruta.length()));
                asegurarEspacio(tamanio * 1.6);
                y -= tamanio * 1.3;
                escribir(linea, MARGEN, y, "F3", tamanio, "0.11 0.16 0.20");
            }
        }
        y -= 6;
    }

    public void linea() {
        contenidos[totalPaginas - 1].append("0.84 0.86 0.89 RG 0.8 w ")
                .append(num(MARGEN)).append(' ').append(num(y)).append(" m ")
                .append(num(ANCHO_PAGINA - MARGEN)).append(' ').append(num(y)).append(" l S\n");
        y -= 8;
    }

    /** Pasa de pagina si no quedan al menos estos puntos libres (evita titulos huerfanos). */
    public void reservar(double puntos) {
        asegurarEspacio(puntos);
    }

    /** Alto que ocupara la imagen en la hoja, para poder reservar espacio antes de dibujarla. */
    public static double altoImagen(BufferedImage imagen) {
        double anchoMax = ANCHO_PAGINA - 2 * MARGEN;
        double altoMax = ALTO_PAGINA - MARGEN - MARGEN_INFERIOR - 30;
        double escala = Math.min(Math.min(anchoMax / imagen.getWidth(), altoMax / imagen.getHeight()), 1.15);
        return imagen.getHeight() * escala;
    }

    public void espacio(double puntos) {
        y -= puntos;
    }

    /** Inserta una imagen ajustada al ancho de la hoja (y a su alto si es muy alta). */
    public void imagen(BufferedImage imagen, String leyenda) {
        double anchoMax = ANCHO_PAGINA - 2 * MARGEN;
        double altoMax = ALTO_PAGINA - MARGEN - MARGEN_INFERIOR - 30;
        double escala = Math.min(anchoMax / imagen.getWidth(), altoMax / imagen.getHeight());
        escala = Math.min(escala, 1.15);
        double w = imagen.getWidth() * escala;
        double h = imagen.getHeight() * escala;
        asegurarEspacio(h + (leyenda != null ? 20 : 6));
        if (totalImagenes >= imagenesDatos.length) {
            return;
        }
        String nombre = "Im" + totalImagenes;
        imagenesDatos[totalImagenes] = comprimir(imagen);
        imagenesMedidas[totalImagenes] = new int[]{imagen.getWidth(), imagen.getHeight()};
        int pagina = totalPaginas - 1;
        imagenesPagina[pagina][cantidadImagenesPagina[pagina]++] = nombre;
        totalImagenes++;

        double x = MARGEN + (anchoMax - w) / 2;
        y -= h;
        contenidos[pagina].append("q ").append(num(w)).append(" 0 0 ").append(num(h)).append(' ')
                .append(num(x)).append(' ').append(num(y)).append(" cm /").append(nombre).append(" Do Q\n");
        if (leyenda != null) {
            y -= 12;
            escribir(leyenda, MARGEN, y, "F1", 8.5, "0.45 0.5 0.53");
        }
        y -= 10;
    }

    // ------------------------------------------------------------------
    // Texto
    // ------------------------------------------------------------------

    private void asegurarEspacio(double necesario) {
        if (y - necesario < MARGEN_INFERIOR) {
            nuevaPagina();
        }
    }

    private void escribir(String texto, double x, double yy, String fuente, double tamanio, String color) {
        contenidos[totalPaginas - 1].append("BT ").append(color).append(" rg /").append(fuente).append(' ')
                .append(num(tamanio)).append(" Tf ").append(num(x)).append(' ').append(num(yy)).append(" Td ")
                .append(literal(texto)).append(" Tj ET\n");
    }

    /** Cadena PDF entre parentesis con los caracteres especiales escapados y en WinAnsi. */
    private static String literal(String texto) {
        byte[] bytes = texto.getBytes(WIN_ANSI);
        StringBuilder sb = new StringBuilder("(");
        for (byte b : bytes) {
            int c = b & 0xFF;
            if (c == '(' || c == ')' || c == '\\') {
                sb.append('\\').append((char) c);
            } else if (c < 32 || c > 126) {
                sb.append(String.format("\\%03o", c));
            } else {
                sb.append((char) c);
            }
        }
        return sb.append(')').toString();
    }

    private static double anchoTexto(String texto, double tamanio, boolean monoespaciada) {
        if (monoespaciada) {
            return texto.length() * 0.6 * tamanio;
        }
        double total = 0;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            total += c >= 32 && c <= 126 ? ANCHOS[c - 32] : 556;
        }
        return total * tamanio / 1000.0;
    }

    private static String[] ajustar(String texto, double ancho, double tamanio, boolean monoespaciada) {
        String[] resultado = new String[Math.max(4, texto.length() / 8 + 4)];
        int cantidad = 0;
        for (String parrafo : texto.split("\n", -1)) {
            StringBuilder actual = new StringBuilder();
            for (String palabra : parrafo.split(" ")) {
                String prueba = actual.length() == 0 ? palabra : actual + " " + palabra;
                if (actual.length() > 0 && anchoTexto(prueba, tamanio, monoespaciada) > ancho) {
                    if (cantidad == resultado.length) {
                        resultado = java.util.Arrays.copyOf(resultado, cantidad * 2);
                    }
                    resultado[cantidad++] = actual.toString();
                    actual = new StringBuilder(palabra);
                } else {
                    actual = new StringBuilder(prueba);
                }
            }
            if (cantidad == resultado.length) {
                resultado = java.util.Arrays.copyOf(resultado, cantidad * 2);
            }
            resultado[cantidad++] = actual.toString();
        }
        return java.util.Arrays.copyOf(resultado, cantidad);
    }

    private static String num(double valor) {
        return String.format(java.util.Locale.ROOT, "%.2f", valor);
    }

    // ------------------------------------------------------------------
    // Imagenes y archivo
    // ------------------------------------------------------------------

    /** RGB sin comprimir pasado por Deflate (el filtro FlateDecode de PDF). */
    private static byte[] comprimir(BufferedImage imagen) {
        int w = imagen.getWidth();
        int h = imagen.getHeight();
        byte[] rgb = new byte[w * h * 3];
        int[] fila = new int[w];
        int p = 0;
        for (int yy = 0; yy < h; yy++) {
            imagen.getRGB(0, yy, w, 1, fila, 0, w);
            for (int xx = 0; xx < w; xx++) {
                rgb[p++] = (byte) (fila[xx] >> 16);
                rgb[p++] = (byte) (fila[xx] >> 8);
                rgb[p++] = (byte) fila[xx];
            }
        }
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try (DeflaterOutputStream d = new DeflaterOutputStream(salida, new Deflater(Deflater.BEST_COMPRESSION))) {
            d.write(rgb);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return salida.toByteArray();
    }

    public void guardar(Path destino) throws IOException {
        // Numeracion: 1 catalogo, 2 paginas, 3-5 fuentes, luego imagenes, luego (pagina, contenido) por hoja
        int primeraImagen = 6;
        int primeraPagina = primeraImagen + totalImagenes;
        long[] posicion = new long[primeraPagina + totalPaginas * 2 + 1];
        ByteArrayOutputStream f = cuerpo;
        f.reset();
        escribirBytes(f, "%PDF-1.4\n%âãÏÓ\n");

        objeto(f, posicion, 1, "<< /Type /Catalog /Pages 2 0 R >>");
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < totalPaginas; i++) {
            kids.append(primeraPagina + i * 2).append(" 0 R ");
        }
        objeto(f, posicion, 2, "<< /Type /Pages /Kids [" + kids + "] /Count " + totalPaginas + " >>");
        objeto(f, posicion, 3, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>");
        objeto(f, posicion, 4, "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>");
        objeto(f, posicion, 5, "<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>");

        for (int i = 0; i < totalImagenes; i++) {
            posicion[primeraImagen + i] = f.size();
            escribirBytes(f, (primeraImagen + i) + " 0 obj\n<< /Type /XObject /Subtype /Image /Width " + imagenesMedidas[i][0]
                    + " /Height " + imagenesMedidas[i][1] + " /ColorSpace /DeviceRGB /BitsPerComponent 8"
                    + " /Filter /FlateDecode /Length " + imagenesDatos[i].length + " >>\nstream\n");
            f.write(imagenesDatos[i]);
            escribirBytes(f, "\nendstream\nendobj\n");
        }

        for (int i = 0; i < totalPaginas; i++) {
            int idPagina = primeraPagina + i * 2;
            int idContenido = idPagina + 1;
            StringBuilder recursos = new StringBuilder("/Font << /F1 3 0 R /F2 4 0 R /F3 5 0 R >>");
            if (cantidadImagenesPagina[i] > 0) {
                recursos.append(" /XObject <<");
                for (int k = 0; k < cantidadImagenesPagina[i]; k++) {
                    String nombre = imagenesPagina[i][k];
                    recursos.append(" /").append(nombre).append(' ')
                            .append(primeraImagen + Integer.parseInt(nombre.substring(2))).append(" 0 R");
                }
                recursos.append(" >>");
            }
            objeto(f, posicion, idPagina, "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << "
                    + recursos + " >> /Contents " + idContenido + " 0 R >>");
            StringBuilder texto = new StringBuilder(contenidos[i]);
            texto.append("BT 0.45 0.5 0.53 rg /F1 8 Tf ").append(num(MARGEN)).append(" 28 Td ")
                    .append(literal(pie)).append(" Tj ET\n");
            texto.append("BT 0.45 0.5 0.53 rg /F1 8 Tf ").append(num(ANCHO_PAGINA - MARGEN - 40)).append(" 28 Td ")
                    .append(literal("Pagina " + (i + 1) + " de " + totalPaginas)).append(" Tj ET\n");
            byte[] datos = texto.toString().getBytes(WIN_ANSI);
            posicion[idContenido] = f.size();
            escribirBytes(f, idContenido + " 0 obj\n<< /Length " + datos.length + " >>\nstream\n");
            f.write(datos);
            escribirBytes(f, "\nendstream\nendobj\n");
        }

        long inicioXref = f.size();
        int total = posicion.length;
        escribirBytes(f, "xref\n0 " + total + "\n0000000000 65535 f \n");
        for (int i = 1; i < total; i++) {
            escribirBytes(f, String.format("%010d 00000 n \n", posicion[i]));
        }
        escribirBytes(f, "trailer\n<< /Size " + total + " /Root 1 0 R >>\nstartxref\n" + inicioXref + "\n%%EOF\n");
        Files.createDirectories(destino.toAbsolutePath().getParent());
        Files.write(destino, f.toByteArray());
    }

    private static void objeto(ByteArrayOutputStream f, long[] posicion, int id, String contenido) throws IOException {
        posicion[id] = f.size();
        escribirBytes(f, id + " 0 obj\n" + contenido + "\nendobj\n");
    }

    private static void escribirBytes(ByteArrayOutputStream f, String texto) throws IOException {
        f.write(texto.getBytes(StandardCharsets.ISO_8859_1));
    }
}
