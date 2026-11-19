package gui;

import estructuras.Cola;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.ListaSecuencial;
import estructuras.Nodo;
import estructuras.Vertice;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;

/**
 * Dibuja el grafo de prerrequisitos por niveles: cada asignatura se ubica en la
 * columna igual a la longitud del camino más largo desde una asignatura sin
 * prerrequisitos. Colorea los vértices visitados por BFS/DFS, el vértice actual,
 * una ruta y un ciclo.
 */
@SuppressWarnings({"serial", "this-escape"})
public class PanelGrafo extends JPanel {

    private static final int ANCHO_NODO = 92;
    private static final int ALTO_NODO = 36;
    private static final int ESPACIO_Y = 70;

    private Grafo<String> grafo;
    private ListaSecuencial<String> codigos = new ListaSecuencial<>();
    private int[] nivel = new int[0];
    private int maxNivel;
    private int[] posX = new int[0];
    private int[] posY = new int[0];

    private ListaEnlazada<String> visitados = new ListaEnlazada<>();
    private String actual;
    private ListaEnlazada<String> resaltados = new ListaEnlazada<>();
    private Color colorResaltado = Tema.ACTUAL;

    public PanelGrafo() {
        setBackground(Tema.PANEL);
        setPreferredSize(new Dimension(720, 460));
    }

    public void mostrar(Grafo<String> grafo) {
        this.grafo = grafo;
        limpiarMarcas();
        calcularPosiciones();
        repaint();
    }

    public void limpiarMarcas() {
        visitados = new ListaEnlazada<>();
        actual = null;
        resaltados = new ListaEnlazada<>();
        repaint();
    }

    /** Estado de la animación: vértices ya visitados y el que se procesa ahora. */
    public void marcarRecorrido(ListaEnlazada<String> visitados, String actual) {
        this.visitados = visitados;
        this.actual = actual;
        repaint();
    }

    /** Resalta una secuencia de vértices consecutivos (ruta o ciclo). */
    public void resaltarCamino(ListaEnlazada<String> camino, Color color) {
        this.resaltados = camino;
        this.colorResaltado = color;
        repaint();
    }

    /**
     * Nivel (columna) de cada vértice.
     * 1) Orden topológico de Kahn con la cola propia: nivel = camino más largo desde una
     *    asignatura sin prerrequisitos, así toda flecha apunta hacia la derecha.
     * 2) Los vértices que quedan sin procesar forman parte de un ciclo; se ubican con un
     *    BFS desde los ya ubicados (distancia mínima) para poder dibujar también ese caso.
     */
    private void calcularPosiciones() {
        codigos = new ListaSecuencial<>();
        if (grafo == null) {
            return;
        }
        for (Nodo<Vertice<String>> v = grafo.getVertices().getCabeza(); v != null; v = v.siguiente) {
            codigos.insertar(v.dato.getDato());
        }
        int n = codigos.tamanio();
        nivel = new int[n];
        int[] entrantes = new int[n];
        for (int i = 0; i < n; i++) {
            entrantes[i] = grafo.predecesores(codigos.obtener(i)).tamanio();
        }

        boolean[] ubicado = new boolean[n];
        Cola<Integer> cola = new Cola<>();
        for (int i = 0; i < n; i++) {
            if (entrantes[i] == 0) {
                cola.encolar(i);
            }
        }
        while (!cola.estaVacia()) {
            int i = cola.desencolar();
            ubicado[i] = true;
            for (Nodo<Vertice<String>> a = adyacentes(i); a != null; a = a.siguiente) {
                int j = indice(a.dato.getDato());
                nivel[j] = Math.max(nivel[j], nivel[i] + 1);
                entrantes[j]--;
                if (entrantes[j] == 0) {
                    cola.encolar(j);
                }
            }
        }

        // Vértices de un ciclo: se ubican por distancia desde los ya ubicados
        for (int i = 0; i < n; i++) {
            if (ubicado[i]) {
                cola.encolar(i);
            }
        }
        while (!cola.estaVacia()) {
            int i = cola.desencolar();
            for (Nodo<Vertice<String>> a = adyacentes(i); a != null; a = a.siguiente) {
                int j = indice(a.dato.getDato());
                if (!ubicado[j]) {
                    ubicado[j] = true;
                    nivel[j] = nivel[i] + 1;
                    cola.encolar(j);
                }
            }
        }

        posX = new int[n];
        posY = new int[n];
        int[] ocupados = new int[n];
        maxNivel = 0;
        for (int i = 0; i < n; i++) {
            posY[i] = 50 + ocupados[nivel[i]] * ESPACIO_Y;
            ocupados[nivel[i]]++;
            maxNivel = Math.max(maxNivel, nivel[i]);
        }
    }

    private Nodo<Vertice<String>> adyacentes(int indice) {
        return grafo.buscarVertice(codigos.obtener(indice)).getAdyacentes().getCabeza();
    }

    private int indice(String codigo) {
        for (int i = 0; i < codigos.tamanio(); i++) {
            if (codigos.obtener(i).equals(codigo)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(Tema.NEGRITA);

        if (grafo == null || grafo.estaVacio()) {
            g2.setColor(Tema.SUAVE);
            g2.drawString("Ejecute el ETL para construir el grafo de prerrequisitos.", 30, 40);
            return;
        }

        // La x se calcula al dibujar para repartir las columnas en el ancho disponible
        int espacioX = Math.max(ANCHO_NODO + 24, (getWidth() - ANCHO_NODO - 40) / Math.max(1, maxNivel));
        for (int i = 0; i < codigos.tamanio(); i++) {
            posX[i] = 20 + ANCHO_NODO / 2 + nivel[i] * espacioX;
        }

        // Aristas
        for (int i = 0; i < codigos.tamanio(); i++) {
            for (Nodo<Vertice<String>> a = grafo.buscarVertice(codigos.obtener(i)).getAdyacentes().getCabeza();
                 a != null; a = a.siguiente) {
                int j = indice(a.dato.getDato());
                boolean resaltada = sonConsecutivos(codigos.obtener(i), a.dato.getDato());
                g2.setColor(resaltada ? colorResaltado : Tema.SUAVE);
                g2.setStroke(new BasicStroke(resaltada ? 3.5f : 1.6f));
                flecha(g2, posX[i] + ANCHO_NODO / 2, posY[i], posX[j] - ANCHO_NODO / 2, posY[j]);
            }
        }

        // Vértices
        for (int i = 0; i < codigos.tamanio(); i++) {
            String codigo = codigos.obtener(i);
            Color relleno = codigo.equals(actual) ? Tema.ACTUAL
                    : visitados.contiene(codigo) ? Tema.VISITADO
                    : resaltados.contiene(codigo) ? new Color(0xFDEBD0) : Tema.NODO;
            g2.setColor(relleno);
            g2.fillRoundRect(posX[i] - ANCHO_NODO / 2, posY[i] - ALTO_NODO / 2, ANCHO_NODO, ALTO_NODO, 14, 14);
            g2.setColor(Tema.PRIMARIO);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(posX[i] - ANCHO_NODO / 2, posY[i] - ALTO_NODO / 2, ANCHO_NODO, ALTO_NODO, 14, 14);
            g2.setColor(visitados.contiene(codigo) || codigo.equals(actual) ? Color.WHITE : Tema.TEXTO);
            g2.drawString(codigo, posX[i] - g2.getFontMetrics().stringWidth(codigo) / 2, posY[i] + 5);
        }
    }

    private boolean sonConsecutivos(String origen, String destino) {
        for (Nodo<String> n = resaltados.getCabeza(); n != null && n.siguiente != null; n = n.siguiente) {
            if (n.dato.equals(origen) && n.siguiente.dato.equals(destino)) {
                return true;
            }
        }
        return false;
    }

    /** Línea con punta de flecha. Si el destino está a la izquierda (arista de un ciclo), se curva por arriba. */
    private void flecha(Graphics2D g2, int x1, int y1, int x2, int y2) {
        if (x2 < x1) {
            int arriba = Math.min(y1, y2) - 45;
            int xa = x1 - ANCHO_NODO / 2;
            int xb = x2 + ANCHO_NODO / 2;
            g2.drawLine(xa + 20, y1 - ALTO_NODO / 2, xa + 20, arriba);
            g2.drawLine(xa + 20, arriba, xb - 20, arriba);
            g2.drawLine(xb - 20, arriba, xb - 20, y2 - ALTO_NODO / 2);
            punta(g2, xb - 20, arriba, xb - 20, y2 - ALTO_NODO / 2);
            return;
        }
        g2.drawLine(x1, y1, x2, y2);
        punta(g2, x1, y1, x2, y2);
    }

    private void punta(Graphics2D g2, int x1, int y1, int x2, int y2) {
        double angulo = Math.atan2(y2 - y1, x2 - x1);
        AffineTransform original = g2.getTransform();
        g2.translate(x2, y2);
        g2.rotate(angulo);
        g2.fillPolygon(new int[]{0, -11, -11}, new int[]{0, -6, 6}, 3);
        g2.setTransform(original);
    }
}
