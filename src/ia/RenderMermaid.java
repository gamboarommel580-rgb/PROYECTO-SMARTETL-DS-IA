package ia;

import estructuras.ListaSecuencial;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

/**
 * Dibuja en una imagen los flujogramas que genera GeneradorFlujograma.
 * Entiende solo el subconjunto de Mermaid que usa el proyecto: flowchart TD/LR, nodos
 * [caja], ([estadio]), {rombo} y ((circulo)), flechas --> y -.-> con etiqueta |texto|,
 * subgraph ... end, classDef/class y linkStyle. No necesita internet ni librerias.
 *
 * Cada subgraph (y los nodos sueltos) se dibuja como un bloque aparte, para que en el PDF
 * y en la web cada bloque quepa en una hoja y se lea bien.
 */
public class RenderMermaid {

    private static final int CAJA = 0;
    private static final int ESTADIO = 1;
    private static final int ROMBO = 2;
    private static final int CIRCULO = 3;

    private static final Font FUENTE = new Font("SansSerif", Font.PLAIN, 13);
    private static final Font FUENTE_TITULO = new Font("SansSerif", Font.BOLD, 14);
    private static final Font FUENTE_ARISTA = new Font("SansSerif", Font.PLAIN, 11);
    private static final int MAX_CARACTERES_LINEA = 24;
    private static final int PLIEGUE = 9;

    private static class NodoDibujo {
        String id;
        String etiqueta;
        int forma = CAJA;
        int grupo;
        String clase;
        int capa;
        double x;
        double y;
        double ancho;
        double alto;
        String[] lineas;
    }

    private static class AristaDibujo {
        int de;
        int a;
        String etiqueta;
        boolean punteada;
        Color color;
    }

    private final ListaSecuencial<NodoDibujo> nodos = new ListaSecuencial<>();
    private final ListaSecuencial<AristaDibujo> aristas = new ListaSecuencial<>();
    private final ListaSecuencial<String> titulosGrupo = new ListaSecuencial<>();
    private final ListaSecuencial<String[]> clases = new ListaSecuencial<>();
    private boolean horizontal;

    // ------------------------------------------------------------------
    // API
    // ------------------------------------------------------------------

    /** Una imagen por bloque (cada subgraph y los nodos sueltos). */
    public static ListaSecuencial<BufferedImage> dibujarBloques(String mermaid) {
        RenderMermaid r = new RenderMermaid();
        r.leer(mermaid);
        ListaSecuencial<BufferedImage> imagenes = new ListaSecuencial<>();
        for (int g = 0; g < r.titulosGrupo.tamanio(); g++) {
            BufferedImage imagen = r.dibujarGrupo(g);
            if (imagen != null) {
                imagenes.insertar(imagen);
            }
        }
        return imagenes;
    }

    /** Todos los bloques en una sola imagen (uno al lado del otro). */
    public static BufferedImage dibujar(String mermaid) {
        ListaSecuencial<BufferedImage> bloques = dibujarBloques(mermaid);
        if (bloques.estaVacia()) {
            return new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        }
        int ancho = 0;
        int alto = 0;
        for (int i = 0; i < bloques.tamanio(); i++) {
            ancho += bloques.obtener(i).getWidth() + 16;
            alto = Math.max(alto, bloques.obtener(i).getHeight());
        }
        BufferedImage total = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = total.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);
        int x = 0;
        for (int i = 0; i < bloques.tamanio(); i++) {
            g.drawImage(bloques.obtener(i), x, 0, null);
            x += bloques.obtener(i).getWidth() + 16;
        }
        g.dispose();
        return total;
    }

    // ------------------------------------------------------------------
    // Lectura del texto Mermaid
    // ------------------------------------------------------------------

    private void leer(String mermaid) {
        titulosGrupo.insertar("");   // grupo 0: nodos sueltos
        int grupoActual = 0;
        String[] lineas = mermaid.split("\n");
        for (String cruda : lineas) {
            String linea = cruda.trim();
            if (linea.isEmpty() || linea.startsWith("%%")) {
                continue;
            }
            if (linea.startsWith("flowchart") || linea.startsWith("graph")) {
                horizontal = linea.contains("LR") || linea.contains("RL");
            } else if (linea.startsWith("direction")) {
                continue;
            } else if (linea.startsWith("subgraph")) {
                titulosGrupo.insertar(linea.substring(8).trim().replace('_', ' '));
                grupoActual = titulosGrupo.tamanio() - 1;
            } else if (linea.equals("end")) {
                grupoActual = 0;
            } else if (linea.startsWith("classDef")) {
                String[] partes = linea.split("\\s+", 3);
                if (partes.length == 3) {
                    clases.insertar(new String[]{partes[1], partes[2]});
                }
            } else if (linea.startsWith("class ")) {
                String[] partes = linea.split("\\s+");
                if (partes.length >= 3) {
                    NodoDibujo n = buscarNodo(partes[1]);
                    if (n != null) {
                        n.clase = partes[2];
                    }
                }
            } else if (linea.startsWith("linkStyle")) {
                aplicarEstiloArista(linea);
            } else {
                leerSentencia(linea, grupoActual);
            }
        }
    }

    private void aplicarEstiloArista(String linea) {
        String[] partes = linea.split("\\s+", 3);
        if (partes.length < 3) {
            return;
        }
        try {
            int indice = Integer.parseInt(partes[1]);
            String color = propiedad(partes[2], "stroke");
            if (color != null && indice >= 0 && indice < aristas.tamanio()) {
                aristas.obtener(indice).color = color(color);
            }
        } catch (NumberFormatException e) {
            // estilo no valido: se ignora
        }
    }

    /** Convierte #rgb o #rrggbb en un color. */
    private static Color color(String hex) {
        String h = hex.trim();
        if (h.length() == 4 && h.startsWith("#")) {
            h = "#" + h.charAt(1) + h.charAt(1) + h.charAt(2) + h.charAt(2) + h.charAt(3) + h.charAt(3);
        }
        return Color.decode(h);
    }

    private static String propiedad(String texto, String nombre) {
        for (String parte : texto.split(",")) {
            String[] kv = parte.trim().split(":", 2);
            if (kv.length == 2 && kv[0].trim().equals(nombre)) {
                return kv[1].trim();
            }
        }
        return null;
    }

    /** Lee una sentencia: un nodo solo, o una cadena nodo flecha nodo flecha nodo... */
    private void leerSentencia(String s, int grupo) {
        int[] pos = {0};
        int anterior = leerNodo(s, pos, grupo);
        while (anterior >= 0) {
            saltarEspacios(s, pos);
            if (pos[0] >= s.length()) {
                return;
            }
            boolean punteada;
            if (s.startsWith("-.->", pos[0])) {
                punteada = true;
                pos[0] += 4;
            } else if (s.startsWith("-->", pos[0]) || s.startsWith("==>", pos[0])) {
                punteada = false;
                pos[0] += 3;
            } else {
                return;
            }
            String etiqueta = null;
            if (pos[0] < s.length() && s.charAt(pos[0]) == '|') {
                int fin = s.indexOf('|', pos[0] + 1);
                if (fin < 0) {
                    return;
                }
                etiqueta = s.substring(pos[0] + 1, fin).trim();
                pos[0] = fin + 1;
            }
            saltarEspacios(s, pos);
            int siguiente = leerNodo(s, pos, grupo);
            if (siguiente < 0) {
                return;
            }
            AristaDibujo arista = new AristaDibujo();
            arista.de = anterior;
            arista.a = siguiente;
            arista.etiqueta = etiqueta;
            arista.punteada = punteada;
            aristas.insertar(arista);
            anterior = siguiente;
        }
    }

    private static void saltarEspacios(String s, int[] pos) {
        while (pos[0] < s.length() && s.charAt(pos[0]) == ' ') {
            pos[0]++;
        }
    }

    /** Lee "id" o "id[texto]" y devuelve el indice del nodo (lo crea si hace falta). */
    private int leerNodo(String s, int[] pos, int grupo) {
        saltarEspacios(s, pos);
        int inicio = pos[0];
        while (pos[0] < s.length() && (Character.isLetterOrDigit(s.charAt(pos[0])) || s.charAt(pos[0]) == '_')) {
            pos[0]++;
        }
        if (pos[0] == inicio) {
            return -1;
        }
        String id = s.substring(inicio, pos[0]);
        int forma = -1;
        String cierre = null;
        if (s.startsWith("([", pos[0])) {
            forma = ESTADIO;
            cierre = "])";
            pos[0] += 2;
        } else if (s.startsWith("((", pos[0])) {
            forma = CIRCULO;
            cierre = "))";
            pos[0] += 2;
        } else if (pos[0] < s.length() && s.charAt(pos[0]) == '[') {
            forma = CAJA;
            cierre = "]";
            pos[0] += 1;
        } else if (pos[0] < s.length() && s.charAt(pos[0]) == '{') {
            forma = ROMBO;
            cierre = "}";
            pos[0] += 1;
        }
        String etiqueta = null;
        if (forma >= 0) {
            int fin = buscarCierre(s, pos[0], cierre);
            if (fin < 0) {
                return -1;
            }
            etiqueta = s.substring(pos[0], fin).trim();
            if (etiqueta.length() >= 2 && etiqueta.startsWith("\"") && etiqueta.endsWith("\"")) {
                etiqueta = etiqueta.substring(1, etiqueta.length() - 1);
            }
            pos[0] = fin + cierre.length();
        }
        NodoDibujo nodo = buscarNodo(id);
        if (nodo == null) {
            nodo = new NodoDibujo();
            nodo.id = id;
            nodo.etiqueta = id;
            nodo.grupo = grupo;
            nodos.insertar(nodo);
        }
        if (forma >= 0) {
            nodo.forma = forma;
            nodo.etiqueta = etiqueta;
        }
        return indiceNodo(id);
    }

    /** Busca el cierre respetando las comillas (una etiqueta puede contener ] o }). */
    private static int buscarCierre(String s, int desde, String cierre) {
        boolean enComillas = false;
        for (int i = desde; i < s.length(); i++) {
            if (s.charAt(i) == '"') {
                enComillas = !enComillas;
            } else if (!enComillas && s.startsWith(cierre, i)) {
                return i;
            }
        }
        return -1;
    }

    private NodoDibujo buscarNodo(String id) {
        int i = indiceNodo(id);
        return i < 0 ? null : nodos.obtener(i);
    }

    private int indiceNodo(String id) {
        for (int i = 0; i < nodos.tamanio(); i++) {
            if (nodos.obtener(i).id.equals(id)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // Medidas y distribucion
    // ------------------------------------------------------------------

    private static String[] partirEtiqueta(String texto) {
        ListaSecuencial<String> lineas = new ListaSecuencial<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.split(" ")) {
            if (actual.length() > 0 && actual.length() + 1 + palabra.length() > MAX_CARACTERES_LINEA) {
                lineas.insertar(actual.toString());
                actual = new StringBuilder();
            }
            if (actual.length() > 0) {
                actual.append(' ');
            }
            actual.append(palabra);
        }
        lineas.insertar(actual.toString());
        String[] resultado = new String[lineas.tamanio()];
        for (int i = 0; i < resultado.length; i++) {
            resultado[i] = lineas.obtener(i);
        }
        return resultado;
    }

    private void medir(NodoDibujo n, FontMetrics fm) {
        n.lineas = partirEtiqueta(n.etiqueta);
        int ancho = 0;
        for (String l : n.lineas) {
            ancho = Math.max(ancho, fm.stringWidth(l));
        }
        double alto = n.lineas.length * (fm.getHeight() + 1) + 14;
        double w = ancho + 26;
        switch (n.forma) {
            case ROMBO -> {
                n.ancho = w * 1.55;
                n.alto = alto * 1.7;
            }
            case CIRCULO -> {
                double lado = Math.max(w, alto) + 4;
                n.ancho = lado;
                n.alto = lado;
            }
            case ESTADIO -> {
                n.ancho = w + 10;
                n.alto = alto;
            }
            default -> {
                n.ancho = w;
                n.alto = alto;
            }
        }
    }

    private BufferedImage dibujarGrupo(int grupo) {
        // Indices de los nodos del grupo
        int[] miembros = new int[nodos.tamanio()];
        int cuantos = 0;
        int[] posicionEnGrupo = new int[nodos.tamanio()];
        for (int i = 0; i < nodos.tamanio(); i++) {
            if (nodos.obtener(i).grupo == grupo) {
                posicionEnGrupo[i] = cuantos;
                miembros[cuantos++] = i;
            } else {
                posicionEnGrupo[i] = -1;
            }
        }
        if (cuantos == 0) {
            return null;
        }

        BufferedImage medida = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        Graphics2D gm = medida.createGraphics();
        gm.setFont(FUENTE);
        FontMetrics fm = gm.getFontMetrics();
        for (int k = 0; k < cuantos; k++) {
            medir(nodos.obtener(miembros[k]), fm);
        }
        gm.dispose();

        // Aristas internas del grupo
        int numAristas = 0;
        int[] origen = new int[aristas.tamanio()];
        int[] destino = new int[aristas.tamanio()];
        AristaDibujo[] interna = new AristaDibujo[aristas.tamanio()];
        for (int i = 0; i < aristas.tamanio(); i++) {
            AristaDibujo a = aristas.obtener(i);
            if (posicionEnGrupo[a.de] >= 0 && posicionEnGrupo[a.a] >= 0) {
                origen[numAristas] = posicionEnGrupo[a.de];
                destino[numAristas] = posicionEnGrupo[a.a];
                interna[numAristas] = a;
                numAristas++;
            }
        }

        int[] capa = asignarCapas(cuantos, numAristas, origen, destino);
        int maxCapa = 0;
        for (int k = 0; k < cuantos; k++) {
            maxCapa = Math.max(maxCapa, capa[k]);
        }

        // Si es una cadena larga (la traza de BFS/DFS) se pliega en varias columnas
        boolean cadena = maxCapa + 1 == cuantos && cuantos > PLIEGUE + 3;
        double[] x = new double[cuantos];
        double[] y = new double[cuantos];
        if (cadena) {
            plegarCadena(cuantos, miembros, x, y);
        } else {
            distribuirPorCapas(cuantos, miembros, capa, maxCapa, numAristas, origen, destino, x, y);
        }
        return pintar(grupo, miembros, cuantos, x, y, numAristas, origen, destino, interna, capa, cadena);
    }

    /**
     * Capa = camino mas largo desde un nodo inicial, ignorando las aristas que cierran un ciclo.
     * Ademas, lo que sale de un ciclo (la rama "Si" de "Cola vacia?") se baja por debajo de todo
     * el cuerpo del ciclo, como en un flujograma normal.
     */
    private static int[] asignarCapas(int n, int m, int[] origen, int[] destino) {
        boolean[] atras = aristasDeRetroceso(n, m, origen, destino);
        boolean[][] alcanza = alcance(n, m, origen, destino, atras);
        int[] capa = new int[n];
        int[] minimo = new int[n];
        for (int ronda = 0; ronda < 3; ronda++) {
            relajar(n, m, origen, destino, atras, capa, minimo);
            boolean[] atendido = new boolean[n];
            for (int e = 0; e < m; e++) {
                if (!atras[e] || atendido[destino[e]]) {
                    continue;
                }
                // Un ciclo puede cerrarse por varias aristas hacia el mismo nodo: se juntan en un solo ciclo
                int t = destino[e];
                atendido[t] = true;
                boolean[] enCiclo = new boolean[n];
                int mayor = 0;
                for (int v = 0; v < n; v++) {
                    boolean llegaAlCierre = false;
                    for (int f = 0; f < m; f++) {
                        if (atras[f] && destino[f] == t && (v == origen[f] || alcanza[v][origen[f]])) {
                            llegaAlCierre = true;
                        }
                    }
                    enCiclo[v] = (v == t || alcanza[t][v]) && llegaAlCierre;
                    if (enCiclo[v]) {
                        mayor = Math.max(mayor, capa[v]);
                    }
                }
                for (int f = 0; f < m; f++) {
                    if (!atras[f] && enCiclo[origen[f]] && !enCiclo[destino[f]]) {
                        minimo[destino[f]] = Math.max(minimo[destino[f]], mayor + 1);
                    }
                }
            }
        }
        relajar(n, m, origen, destino, atras, capa, minimo);
        return capa;
    }

    private static void relajar(int n, int m, int[] origen, int[] destino, boolean[] atras,
                                int[] capa, int[] minimo) {
        boolean cambio = true;
        int vueltas = 0;
        while (cambio && vueltas++ <= n + 2) {
            cambio = false;
            for (int e = 0; e < m; e++) {
                if (!atras[e] && capa[destino[e]] < capa[origen[e]] + 1) {
                    capa[destino[e]] = capa[origen[e]] + 1;
                    cambio = true;
                }
            }
            for (int v = 0; v < n; v++) {
                if (capa[v] < minimo[v]) {
                    capa[v] = minimo[v];
                    cambio = true;
                }
            }
        }
    }

    /** alcanza[a][b] = se puede llegar de a a b usando solo aristas que no cierran ciclos. */
    private static boolean[][] alcance(int n, int m, int[] origen, int[] destino, boolean[] atras) {
        boolean[][] alcanza = new boolean[n][n];
        for (int inicio = 0; inicio < n; inicio++) {
            int[] pendientes = new int[n];
            int cabeza = 0;
            int cola = 0;
            pendientes[cola++] = inicio;
            while (cabeza < cola) {
                int v = pendientes[cabeza++];
                for (int e = 0; e < m; e++) {
                    if (!atras[e] && origen[e] == v && !alcanza[inicio][destino[e]]) {
                        alcanza[inicio][destino[e]] = true;
                        pendientes[cola++] = destino[e];
                    }
                }
            }
        }
        return alcanza;
    }

    /** DFS iterativo con 3 colores: una arista hacia un nodo gris cierra un ciclo. */
    private static boolean[] aristasDeRetroceso(int n, int m, int[] origen, int[] destino) {
        boolean[] atras = new boolean[m];
        int[] color = new int[n];
        int[] siguienteArista = new int[n];
        int[] pila = new int[n + 1];
        for (int inicio = 0; inicio < n; inicio++) {
            if (color[inicio] != 0) {
                continue;
            }
            int tope = 0;
            pila[tope++] = inicio;
            color[inicio] = 1;
            while (tope > 0) {
                int v = pila[tope - 1];
                boolean avanzo = false;
                while (siguienteArista[v] < m) {
                    int e = siguienteArista[v]++;
                    if (origen[e] != v) {
                        continue;
                    }
                    int w = destino[e];
                    if (color[w] == 1) {
                        atras[e] = true;
                    } else if (color[w] == 0) {
                        color[w] = 1;
                        pila[tope++] = w;
                        avanzo = true;
                        break;
                    }
                }
                if (!avanzo) {
                    color[v] = 2;
                    tope--;
                }
            }
        }
        return atras;
    }

    private void plegarCadena(int cuantos, int[] miembros, double[] x, double[] y) {
        double anchoColumna = 0;
        for (int k = 0; k < cuantos; k++) {
            anchoColumna = Math.max(anchoColumna, nodos.obtener(miembros[k]).ancho);
        }
        double paso = 0;
        for (int k = 0; k < cuantos; k++) {
            paso = Math.max(paso, nodos.obtener(miembros[k]).alto);
        }
        paso += 34;
        for (int k = 0; k < cuantos; k++) {
            int columna = k / PLIEGUE;
            int fila = columna % 2 == 0 ? k % PLIEGUE : PLIEGUE - 1 - k % PLIEGUE;
            x[k] = columna * (anchoColumna + 40) + anchoColumna / 2;
            y[k] = fila * paso + paso / 2;
        }
    }

    private void distribuirPorCapas(int cuantos, int[] miembros, int[] capa, int maxCapa,
                                    int numAristas, int[] origen, int[] destino, double[] x, double[] y) {
        // Cuantos nodos hay en cada capa y su orden inicial (el de aparicion en el texto)
        int[] enCapa = new int[maxCapa + 1];
        int[] orden = new int[cuantos];
        for (int k = 0; k < cuantos; k++) {
            orden[k] = enCapa[capa[k]]++;
        }
        double[] centro = new double[cuantos];   // coordenada a lo largo de la capa
        double[] anchoCapa = new double[maxCapa + 1];
        double[] altoCapa = new double[maxCapa + 1];
        for (int k = 0; k < cuantos; k++) {
            NodoDibujo n = nodos.obtener(miembros[k]);
            double a = horizontal ? n.alto : n.ancho;
            double b = horizontal ? n.ancho : n.alto;
            anchoCapa[capa[k]] += a + 30;
            altoCapa[capa[k]] = Math.max(altoCapa[capa[k]], b);
        }
        double mayor = 0;
        for (double a : anchoCapa) {
            mayor = Math.max(mayor, a);
        }
        // Posicion inicial: cada capa centrada
        double[] acumulado = new double[maxCapa + 1];
        for (int k = 0; k < cuantos; k++) {
            NodoDibujo n = nodos.obtener(miembros[k]);
            double a = horizontal ? n.alto : n.ancho;
            int c = capa[k];
            centro[k] = (mayor - anchoCapa[c]) / 2 + acumulado[c] + a / 2 + 15;
            acumulado[c] += a + 30;
        }
        // Reordenar con el promedio de los vecinos (barycenter) y separar para que no se pisen
        for (int vuelta = 0; vuelta < 6; vuelta++) {
            for (int c = 0; c <= maxCapa; c++) {
                ajustarCapa(c, cuantos, miembros, capa, centro, numAristas, origen, destino, vuelta % 2 == 0);
            }
            for (int c = maxCapa; c >= 0; c--) {
                ajustarCapa(c, cuantos, miembros, capa, centro, numAristas, origen, destino, vuelta % 2 == 1);
            }
        }
        // Coordenadas finales
        double[] inicioCapa = new double[maxCapa + 1];
        double actual = 30;
        for (int c = 0; c <= maxCapa; c++) {
            inicioCapa[c] = actual + altoCapa[c] / 2;
            actual += altoCapa[c] + 56;
        }
        double minimo = Double.MAX_VALUE;
        for (int k = 0; k < cuantos; k++) {
            NodoDibujo n = nodos.obtener(miembros[k]);
            minimo = Math.min(minimo, centro[k] - (horizontal ? n.alto : n.ancho) / 2);
        }
        for (int k = 0; k < cuantos; k++) {
            double a = centro[k] - minimo + 20;
            double b = inicioCapa[capa[k]];
            x[k] = horizontal ? b : a;
            y[k] = horizontal ? a : b;
        }
    }

    /** Acerca cada nodo de la capa al promedio de sus vecinos y evita que se solapen. */
    private void ajustarCapa(int c, int cuantos, int[] miembros, int[] capa, double[] centro,
                             int m, int[] origen, int[] destino, boolean mirarPadres) {
        int[] indices = new int[cuantos];
        int total = 0;
        for (int k = 0; k < cuantos; k++) {
            if (capa[k] == c) {
                indices[total++] = k;
            }
        }
        if (total == 0) {
            return;
        }
        double[] deseado = new double[cuantos];
        for (int t = 0; t < total; t++) {
            int k = indices[t];
            double suma = 0;
            int cantidad = 0;
            for (int e = 0; e < m; e++) {
                int vecino = -1;
                if (mirarPadres && destino[e] == k && capa[origen[e]] < c) {
                    vecino = origen[e];
                } else if (!mirarPadres && origen[e] == k && capa[destino[e]] > c) {
                    vecino = destino[e];
                }
                if (vecino >= 0) {
                    suma += centro[vecino];
                    cantidad++;
                }
            }
            deseado[k] = cantidad > 0 ? suma / cantidad : centro[k];
        }
        // Orden estable por posicion deseada (insercion)
        for (int i = 1; i < total; i++) {
            int actual = indices[i];
            int j = i - 1;
            while (j >= 0 && deseado[indices[j]] > deseado[actual]) {
                indices[j + 1] = indices[j];
                j--;
            }
            indices[j + 1] = actual;
        }
        double borde = -1e9;
        for (int t = 0; t < total; t++) {
            int k = indices[t];
            NodoDibujo n = nodos.obtener(miembros[k]);
            double a = horizontal ? n.alto : n.ancho;
            double x = Math.max(deseado[k], borde + a / 2 + 18);
            centro[k] = x;
            borde = x + a / 2 + 18;
        }
    }

    // ------------------------------------------------------------------
    // Pintado
    // ------------------------------------------------------------------

    private BufferedImage pintar(int grupo, int[] miembros, int cuantos, double[] x, double[] y,
                                 int numAristas, int[] origen, int[] destino, AristaDibujo[] interna,
                                 int[] capa, boolean cadena) {
        double maxX = 0;
        double maxY = 0;
        for (int k = 0; k < cuantos; k++) {
            NodoDibujo n = nodos.obtener(miembros[k]);
            maxX = Math.max(maxX, x[k] + n.ancho / 2);
            maxY = Math.max(maxY, y[k] + n.alto / 2);
        }
        boolean conMarco = grupo > 0;
        int margen = conMarco ? 54 : 30;
        int ancho = (int) Math.ceil(maxX) + margen + 90;   // espacio para flechas que vuelven
        int alto = (int) Math.ceil(maxY) + margen + (conMarco ? 10 : 0);
        double desplazamiento = conMarco ? 28 : 14;

        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);

        if (conMarco) {
            g.setColor(new Color(0xF4F6FA));
            g.fillRoundRect(4, 4, ancho - 8, alto - 8, 18, 18);
            g.setColor(new Color(0x90A4AE));
            g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
            g.drawRoundRect(4, 4, ancho - 8, alto - 8, 18, 18);
            g.setFont(FUENTE_TITULO);
            g.setColor(new Color(0x1F4E79));
            g.drawString(titulosGrupo.obtener(grupo), 18, 25);
        }

        // Aristas primero para que los nodos queden encima
        for (int e = 0; e < numAristas; e++) {
            dibujarArista(g, miembros, cuantos, x, y, origen[e], destino[e], interna[e], capa, desplazamiento, cadena, e);
        }
        for (int k = 0; k < cuantos; k++) {
            dibujarNodo(g, nodos.obtener(miembros[k]), x[k] + desplazamiento, y[k] + desplazamiento);
        }
        g.dispose();
        return imagen;
    }

    private void dibujarNodo(Graphics2D g, NodoDibujo n, double cx, double cy) {
        Color relleno;
        Color borde;
        switch (n.forma) {
            case ROMBO -> {
                relleno = new Color(0xFDEBD0);
                borde = new Color(0xE67E22);
            }
            case ESTADIO -> {
                relleno = new Color(0xD5F5E3);
                borde = new Color(0x27AE60);
            }
            default -> {
                relleno = new Color(0xEAF2F8);
                borde = new Color(0x2E86C1);
            }
        }
        float grosor = 1.6f;
        if (n.clase != null) {
            for (int i = 0; i < clases.tamanio(); i++) {
                String[] c = clases.obtener(i);
                if (c[0].equals(n.clase)) {
                    String fill = propiedad(c[1], "fill");
                    String stroke = propiedad(c[1], "stroke");
                    relleno = fill != null ? color(fill) : relleno;
                    borde = stroke != null ? color(stroke) : borde;
                    grosor = 2.4f;
                }
            }
        }
        double x = cx - n.ancho / 2;
        double y = cy - n.alto / 2;
        g.setStroke(new BasicStroke(grosor));
        java.awt.Shape forma;
        switch (n.forma) {
            case ROMBO -> {
                Path2D.Double rombo = new Path2D.Double();
                rombo.moveTo(cx, y);
                rombo.lineTo(x + n.ancho, cy);
                rombo.lineTo(cx, y + n.alto);
                rombo.lineTo(x, cy);
                rombo.closePath();
                forma = rombo;
            }
            case CIRCULO -> forma = new java.awt.geom.Ellipse2D.Double(x, y, n.ancho, n.alto);
            case ESTADIO -> forma = new java.awt.geom.RoundRectangle2D.Double(x, y, n.ancho, n.alto, n.alto, n.alto);
            default -> forma = new java.awt.geom.RoundRectangle2D.Double(x, y, n.ancho, n.alto, 10, 10);
        }
        g.setColor(relleno);
        g.fill(forma);
        g.setColor(borde);
        g.draw(forma);
        g.setFont(FUENTE);
        g.setColor(new Color(0x1C2833));
        FontMetrics fm = g.getFontMetrics();
        double alturaTexto = n.lineas.length * (fm.getHeight() + 1);
        double base = cy - alturaTexto / 2 + fm.getAscent();
        for (int i = 0; i < n.lineas.length; i++) {
            g.drawString(n.lineas[i], (float) (cx - fm.stringWidth(n.lineas[i]) / 2.0),
                    (float) (base + i * (fm.getHeight() + 1)));
        }
    }

    private void dibujarArista(Graphics2D g, int[] miembros, int cuantos, double[] x, double[] y, int de, int a,
                               AristaDibujo arista, int[] capa, double desplazamiento, boolean cadena, int indice) {
        NodoDibujo nd = nodos.obtener(miembros[de]);
        NodoDibujo na = nodos.obtener(miembros[a]);
        double x1 = x[de] + desplazamiento;
        double y1 = y[de] + desplazamiento;
        double x2 = x[a] + desplazamiento;
        double y2 = y[a] + desplazamiento;
        Color color = arista.color != null ? arista.color : new Color(0x546E7A);
        g.setColor(color);
        boolean resaltada = arista.color != null;
        g.setStroke(arista.punteada
                ? new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{5f, 4f}, 0f)
                : new BasicStroke(resaltada ? 3f : 1.5f));

        boolean retroceso = capa[a] <= capa[de] && !cadena;
        boolean larga = capa[a] - capa[de] > 1 && !cadena;
        double escalon = 14 * (indice % 4);

        if (retroceso && de != a) {
            // Flecha que vuelve: rodea los nodos por un costado y entra al destino
            Path2D.Double curva = new Path2D.Double();
            if (horizontal) {
                double ex1 = x1;
                double ey1 = y1 + nd.alto / 2;
                double ex2 = x2;
                double ey2 = y2 + na.alto / 2;
                double fuera = Math.max(ey1, ey2) + 42 + escalon;
                curva.moveTo(ex1, ey1);
                curva.curveTo(ex1, fuera, ex2, fuera, ex2, ey2);
                g.draw(curva);
                punta(g, ex2, fuera, ex2, ey2);
                etiquetaArista(g, arista.etiqueta, (ex1 + ex2) / 2, fuera - 8);
            } else {
                double ex1 = x1 + nd.ancho / 2;
                double ex2 = x2 + na.ancho / 2;
                double fuera = Math.max(ex1, ex2) + 42 + escalon;
                curva.moveTo(ex1, y1);
                curva.curveTo(fuera, y1, fuera, y2, ex2, y2);
                g.draw(curva);
                punta(g, fuera, y2, ex2, y2);
                etiquetaArista(g, arista.etiqueta, fuera - 6, (y1 + y2) / 2);
            }
            return;
        }
        if (larga) {
            // Flecha que salta capas: se desvia por fuera para no cruzar los nodos del medio
            Path2D.Double curva = new Path2D.Double();
            if (horizontal) {
                double ex1 = x1 + nd.ancho / 2;
                double ex2 = x2 - na.ancho / 2;
                double limite = Math.max(y1 + nd.alto / 2, y2 + na.alto / 2);
                for (int k = 0; k < cuantos; k++) {
                    if (capa[k] > capa[de] && capa[k] < capa[a]) {
                        limite = Math.max(limite, y[k] + desplazamiento + nodos.obtener(miembros[k]).alto / 2);
                    }
                }
                double fuera = limite + 48 + escalon;
                curva.moveTo(ex1, y1);
                curva.curveTo(ex1 + 40, fuera, ex2 - 40, fuera, ex2, y2);
                g.draw(curva);
                punta(g, ex2 - 14, fuera - (fuera - y2) * 0.2, ex2, y2);
                etiquetaArista(g, arista.etiqueta, (ex1 + ex2) / 2, y1 + (fuera - y1) * 0.75);
            } else {
                double limite = Math.max(x1 + nd.ancho / 2, x2 + na.ancho / 2);
                for (int k = 0; k < cuantos; k++) {
                    if (capa[k] > capa[de] && capa[k] < capa[a]) {
                        limite = Math.max(limite, x[k] + desplazamiento + nodos.obtener(miembros[k]).ancho / 2);
                    }
                }
                double fuera = limite + 60 + escalon;
                double ex1 = x1 + nd.ancho / 2;
                double ex2 = x2 + na.ancho / 2;
                curva.moveTo(ex1, y1);
                curva.curveTo(fuera, y1, fuera, y2, ex2, y2);
                g.draw(curva);
                punta(g, fuera - 8, y2, ex2, y2);
                etiquetaArista(g, arista.etiqueta, x1 + (fuera - x1) * 0.75, (y1 + y2) / 2);
            }
            return;
        }

        double ex1;
        double ey1;
        double ex2;
        double ey2;
        if (horizontal) {
            ex1 = x1 + nd.ancho / 2;
            ey1 = y1;
            ex2 = x2 - na.ancho / 2;
            ey2 = y2;
        } else if (cadena) {
            // Cadena plegada en serpentina: se conecta por el lado que mira al otro nodo
            if (Math.abs(y1 - y2) < 1) {
                double signo = x2 > x1 ? 1 : -1;
                ex1 = x1 + signo * nd.ancho / 2;
                ey1 = y1;
                ex2 = x2 - signo * na.ancho / 2;
                ey2 = y2;
            } else {
                double signo = y2 > y1 ? 1 : -1;
                ex1 = x1;
                ey1 = y1 + signo * nd.alto / 2;
                ex2 = x2;
                ey2 = y2 - signo * na.alto / 2;
            }
        } else {
            ex1 = x1;
            ey1 = y1 + nd.alto / 2;
            ex2 = x2;
            ey2 = y2 - na.alto / 2;
        }
        g.draw(new java.awt.geom.Line2D.Double(ex1, ey1, ex2, ey2));
        punta(g, ex1, ey1, ex2, ey2);
        etiquetaArista(g, arista.etiqueta, (ex1 + ex2) / 2, (ey1 + ey2) / 2);
    }

    private static void punta(Graphics2D g, double x1, double y1, double x2, double y2) {
        double angulo = Math.atan2(y2 - y1, x2 - x1);
        double largo = 10;
        Path2D.Double flecha = new Path2D.Double();
        flecha.moveTo(x2, y2);
        flecha.lineTo(x2 - largo * Math.cos(angulo - 0.4), y2 - largo * Math.sin(angulo - 0.4));
        flecha.lineTo(x2 - largo * Math.cos(angulo + 0.4), y2 - largo * Math.sin(angulo + 0.4));
        flecha.closePath();
        g.setStroke(new BasicStroke(1f));
        g.fill(flecha);
    }

    private static void etiquetaArista(Graphics2D g, String texto, double x, double y) {
        if (texto == null || texto.isEmpty()) {
            return;
        }
        g.setFont(FUENTE_ARISTA);
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(texto);
        g.setColor(Color.WHITE);
        g.fillRoundRect((int) (x - w / 2.0 - 3), (int) (y - fm.getAscent() / 2.0 - 3), w + 6, fm.getHeight() + 1, 6, 6);
        g.setColor(new Color(0x37474F));
        g.drawString(texto, (float) (x - w / 2.0), (float) (y + fm.getAscent() / 2.0 - 1));
    }
}
