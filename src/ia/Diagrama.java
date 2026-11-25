package ia;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Un flujograma Mermaid con su titulo y una explicacion corta. */
public class Diagrama {

    public static final String CARPETA = "output/diagramas";

    private final String nombreArchivo;
    private final String titulo;
    private final String descripcion;
    private final String mermaid;
    private final boolean dinamico;

    public Diagrama(String nombreArchivo, String titulo, String descripcion, String mermaid, boolean dinamico) {
        this.nombreArchivo = nombreArchivo;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.mermaid = mermaid;
        this.dinamico = dinamico;
    }

    /** Contenido Markdown: GitHub y VS Code dibujan el bloque ```mermaid. */
    public String comoMarkdown() {
        return "# " + titulo + "\n\n"
                + descripcion + "\n\n"
                + (dinamico ? "_Generado a partir de los datos de esta ejecucion._\n\n"
                            : "_Flujograma del algoritmo._\n\n")
                + "```mermaid\n" + mermaid + "```\n";
    }

    /** Escribe output/diagramas/&lt;nombre&gt;.md y devuelve la ruta. */
    public Path guardar() throws IOException {
        Path archivo = Path.of(CARPETA, nombreArchivo + ".md");
        Files.createDirectories(archivo.getParent());
        Files.writeString(archivo, comoMarkdown(), StandardCharsets.UTF_8);
        return archivo;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getMermaid() {
        return mermaid;
    }

    public boolean esDinamico() {
        return dinamico;
    }
}
