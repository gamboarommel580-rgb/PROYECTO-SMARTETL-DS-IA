package gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.Border;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;

/** Colores, fuentes y componentes con el estilo común de la interfaz. */
public class Tema {

    public static final Color FONDO = new Color(0xF4F6FA);
    public static final Color PANEL = Color.WHITE;
    public static final Color PRIMARIO = new Color(0x1F4E79);
    public static final Color ACENTO = new Color(0x2E86C1);
    public static final Color TEXTO = new Color(0x1C2833);
    public static final Color SUAVE = new Color(0x7F8C8D);
    public static final Color BORDE = new Color(0xD5DBE3);
    public static final Color VISITADO = new Color(0x27AE60);
    public static final Color ACTUAL = new Color(0xF39C12);
    public static final Color ERROR = new Color(0xC0392B);
    public static final Color NODO = new Color(0xEAF2F8);

    public static final Font TITULO = new Font("SansSerif", Font.BOLD, 18);
    public static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font NEGRITA = new Font("SansSerif", Font.BOLD, 13);
    public static final Font MONO = new Font("Monospaced", Font.PLAIN, 13);

    public static JButton boton(String texto) {
        JButton boton = new JButton(texto);
        boton.setFont(NEGRITA);
        boton.setFocusPainted(false);
        boton.setBackground(PRIMARIO);
        boton.setForeground(Color.WHITE);
        boton.setOpaque(true);
        boton.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        return boton;
    }

    public static JTextArea areaTexto() {
        JTextArea area = new JTextArea();
        area.setFont(MONO);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return area;
    }

    public static Border margen() {
        return BorderFactory.createEmptyBorder(12, 12, 12, 12);
    }

    /** Tarjeta con un número grande y su descripción (ej. "8 / Errores"). */
    public static JPanel tarjeta(JLabel valor, String descripcion, Color color) {
        JPanel tarjeta = new JPanel(new BorderLayout());
        tarjeta.setBackground(PANEL);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 5, 0, 0, color),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        valor.setFont(new Font("SansSerif", Font.BOLD, 26));
        valor.setForeground(color);
        JLabel texto = new JLabel(descripcion);
        texto.setFont(NORMAL);
        texto.setForeground(SUAVE);
        tarjeta.add(valor, BorderLayout.CENTER);
        tarjeta.add(texto, BorderLayout.SOUTH);
        return tarjeta;
    }
}
