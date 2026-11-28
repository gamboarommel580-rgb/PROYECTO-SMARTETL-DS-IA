package ia;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Crea una pagina HTML que dibuja los flujogramas Mermaid en el navegador.
 * Necesita internet la primera vez para cargar la libreria Mermaid; los .md de
 * output/diagramas siguen sirviendo para verlos en VS Code o GitHub.
 */
public class VisorDiagramas {

    public static Path generar(Diagrama... diagramas) throws IOException {
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html lang=\"es\"><head><meta charset=\"utf-8\">")
                .append("<title>Flujogramas SmartETL-DS + IA</title>")
                .append("<style>body{font-family:Segoe UI,Arial,sans-serif;background:#f4f6fa;color:#1c2833;")
                .append("margin:0;padding:24px}h1{color:#1f4e79}section{background:#fff;border:1px solid #d5dbe3;")
                .append("border-radius:10px;padding:16px 20px;margin-bottom:20px}p{color:#566573}</style>")
                .append("</head><body><h1>Flujogramas SmartETL-DS + IA</h1>");
        for (Diagrama d : diagramas) {
            html.append("<section><h2>").append(escapar(d.getTitulo())).append("</h2>")
                    .append("<p>").append(d.esDinamico() ? "Generado con los datos de esta ejecucion."
                            : "Flujograma del algoritmo.").append("</p>")
                    .append("<pre class=\"mermaid\">").append(escapar(d.getMermaid())).append("</pre></section>");
        }
        html.append("<script type=\"module\">import mermaid from ")
                .append("'https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.esm.min.mjs';")
                .append("mermaid.initialize({startOnLoad:true});</script></body></html>");

        Path archivo = Path.of(Diagrama.CARPETA, "visor.html");
        Files.createDirectories(archivo.getParent());
        Files.writeString(archivo, html.toString(), StandardCharsets.UTF_8);
        return archivo;
    }

    private static String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
