package gui;

import estructuras.ArbolBST;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.NodoArbol;
import model.Estudiante;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Dibuja el BST. La posicion horizontal de cada nodo es su orden en el recorrido
 * InOrden y la vertical es su profundidad; asi el dibujo respeta la propiedad del
 * BST: todo lo que queda a la izquierda de un nodo es menor que el.
 */
@SuppressWarnings({"serial", "this-escape"})
public class PanelArbol extends JPanel {

    private int radio = 26;
    private static final int ESPACIO_Y = 78;
    private static final Color CAMINO = new Color(0xFDEBD0);

    /** Con arboles grandes solo se dibujan los primeros niveles. */
    private static final int MAX_NIVELES = 4;

    private ArbolBST<String, Estudiante> arbol;
    private ListaEnlazada<String> camino = new ListaEnlazada<>();
    private String destino;
    private int siguienteColumna;
    private int espacioX = 64;

    public PanelArbol() {
        setBackground(Tema.PANEL);
        setPreferredSize(new Dimension(720, 460));
    }

    /** Muestra el arbol y resalta el camino de busqueda indicado (puede ser null). */
    public void mostrar(ArbolBST<String, Estudiante> arbol, ListaEnlazada<String> caminoResaltado) {
        this.arbol = arbol;
        this.camino = caminoResaltado == null ? new ListaEnlazada<>() : caminoResaltado;
        this.destino = null;
        for (Nodo<String> n = camino.getCabeza(); n != null; n = n.siguiente) {
            destino = n.dato;
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setFont(Tema.NORMAL);

        if (arbol == null || arbol.estaVacio()) {
            g2.setColor(Tema.SUAVE);
            g2.drawString("Ejecute el ETL para construir el BST y verlo aqui.", 30, 40);
            return;
        }
        // Reparte el ancho disponible entre los nodos visibles (una columna por nodo en InOrden)
        int visibles = contarVisibles(arbol.getRaiz(), 0);
        radio = visibles > 10 ? 21 : 26;
        espacioX = Math.max(2 * radio + 4, (getWidth() - 80) / Math.max(1, visibles - 1));
        siguienteColumna = 0;
        dibujar(g2, arbol.getRaiz(), 0);
        if (arbol.altura() > MAX_NIVELES) {
            g2.setColor(Tema.SUAVE);
            g2.drawString("Se muestran los primeros " + MAX_NIVELES + " niveles de " + arbol.altura()
                    + " (" + arbol.contarNodos() + " nodos en total)", 20, getHeight() - 15);
        }
    }

    /**
     * Recorre en InOrden: primero el subarbol izquierdo, luego el nodo (toma la
     * siguiente columna) y luego el derecho. Devuelve la x del nodo dibujado.
     */
    private int contarVisibles(NodoArbol<String, Estudiante> nodo, int profundidad) {
        if (nodo == null || profundidad >= MAX_NIVELES) {
            return 0;
        }
        return 1 + contarVisibles(nodo.getIzquierdo(), profundidad + 1) + contarVisibles(nodo.getDerecho(), profundidad + 1);
    }

    private int dibujar(Graphics2D g2, NodoArbol<String, Estudiante> nodo, int profundidad) {
        int y = 50 + profundidad * ESPACIO_Y;
        boolean hayMasNiveles = profundidad + 1 < MAX_NIVELES;
        int xIzquierdo = nodo.getIzquierdo() == null || !hayMasNiveles ? -1 : dibujar(g2, nodo.getIzquierdo(), profundidad + 1);
        int x = 40 + siguienteColumna * espacioX;
        siguienteColumna++;
        int xDerecho = nodo.getDerecho() == null || !hayMasNiveles ? -1 : dibujar(g2, nodo.getDerecho(), profundidad + 1);

        g2.setStroke(new BasicStroke(2f));
        if (xIzquierdo >= 0) {
            arista(g2, nodo.getClave(), nodo.getIzquierdo().getClave(), x, y, xIzquierdo, y + ESPACIO_Y);
        }
        if (xDerecho >= 0) {
            arista(g2, nodo.getClave(), nodo.getDerecho().getClave(), x, y, xDerecho, y + ESPACIO_Y);
        }

        boolean enCamino = camino.contiene(nodo.getClave());
        boolean esDestino = nodo.getClave().equals(destino);
        g2.setColor(esDestino ? Tema.ACTUAL : enCamino ? CAMINO : Tema.NODO);
        g2.fillOval(x - radio, y - radio, radio * 2, radio * 2);
        g2.setColor(enCamino ? Tema.ACTUAL : Tema.ACENTO);
        g2.drawOval(x - radio, y - radio, radio * 2, radio * 2);

        // Los IDs tienen 10 digitos: se muestran los ultimos 4 para que quepan en el circulo
        String clave = nodo.getClave();
        String etiqueta = clave.length() > 4 ? clave.substring(clave.length() - 4) : clave;
        g2.setColor(Tema.TEXTO);
        g2.drawString(etiqueta, x - g2.getFontMetrics().stringWidth(etiqueta) / 2, y + 5);
        return x;
    }

    private void arista(Graphics2D g2, String padre, String hijo, int x1, int y1, int x2, int y2) {
        boolean resaltada = camino.contiene(padre) && camino.contiene(hijo);
        g2.setColor(resaltada ? Tema.ACTUAL : Tema.BORDE);
        g2.drawLine(x1, y1 + radio, x2, y2 - radio);
    }
}
