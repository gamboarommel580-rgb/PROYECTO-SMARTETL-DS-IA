import app.ReportePdf;
import app.PdfBasico;
import app.SistemaSmartETL;
import ia.AnalizadorIA;
import ia.RenderMermaid;
import web.ServidorWeb;

import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Dibujo de flujogramas, reporte PDF unico y servidor web local (todo con el codigo real). */
public class WebPdfTest {
    public static void main(String[] args) throws Exception {
        AnalizadorIA.usarSoloModoLocal(true);

        // Renderizador de Mermaid propio
        BufferedImage img = RenderMermaid.dibujar(
                "flowchart TD\nA([Inicio]) --> B[Leer]\nB --> C{Hay datos?}\nC -- Si --> B\nC -- No --> D([Fin])");
        comprobar(img != null && img.getWidth() > 50 && img.getHeight() > 50, "RenderMermaid dibuja un diagrama con ciclo");

        // Una traza extensa debe continuar en la siguiente linea sin perder el final.
        Path pruebaMono = Path.of("output", "prueba_mono.pdf");
        try {
            PdfBasico documento = new PdfBasico("Prueba");
            documento.mono("A".repeat(400) + "MARCADOR_FINAL");
            documento.guardar(pruebaMono);
            String contenido = Files.readString(pruebaMono, StandardCharsets.ISO_8859_1);
            comprobar(contenido.contains("MARCADOR_FINAL"), "el PDF conserva el final de una linea larga");
        } finally {
            Files.deleteIfExists(pruebaMono);
        }

        // Reporte PDF: un solo archivo, siempre en output/
        SistemaSmartETL sistema = new SistemaSmartETL();
        var ruta = ReportePdf.generar(sistema);
        comprobar(ruta.equals(ReportePdf.RUTA), "el PDF se guarda en la ruta fija del proyecto");
        byte[] pdf = Files.readAllBytes(ruta);
        String cabecera = new String(pdf, 0, 8, StandardCharsets.ISO_8859_1);
        String cola = new String(pdf, Math.max(0, pdf.length - 16), Math.min(16, pdf.length), StandardCharsets.ISO_8859_1);
        comprobar(cabecera.startsWith("%PDF-1.") && cola.contains("%%EOF"), "el PDF tiene cabecera y fin validos");
        comprobar(pdf.length > 50_000, "el PDF incluye imagenes (arbol, grafo y flujogramas)");
        long antes = pdf.length;
        ReportePdf.generar(sistema);
        comprobar(Files.size(ruta) > 0 && Files.size(ruta) < antes * 2, "generar otra vez reemplaza el mismo archivo");

        // Servidor web: solo local, API real, POST protegido
        ServidorWeb web = new ServidorWeb(sistema);
        String url = web.iniciar(18080);
        try {
            HttpClient http = HttpClient.newHttpClient();
            comprobar(get(http, url + "api/estado").contains("\"etlListo\":true"), "/api/estado responde");
            comprobar(get(http, url).contains("<title>SmartETL-DS"), "sirve web/index.html");
            comprobar(get(http, url + "api/arbol?niveles=3").contains("\"raiz\":{"), "/api/arbol devuelve la raiz");
            comprobar(get(http, url + "api/grafo").contains("\"aristas\""), "/api/grafo devuelve aristas");
            comprobar(get(http, url + "api/recorrido?alg=bfs&origen=IS101").contains("Encolar IS101"), "BFS con traza real");

            HttpResponse<String> sinCabecera = http.send(HttpRequest.newBuilder(URI.create(url + "api/etl"))
                    .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
            comprobar(sinCabecera.statusCode() == 403, "POST sin cabecera X-SmartETL se rechaza");
            HttpResponse<String> conCabecera = http.send(HttpRequest.newBuilder(URI.create(url + "api/etl"))
                    .header("X-SmartETL", "1").POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString());
            comprobar(conCabecera.statusCode() == 200 && conCabecera.body().contains("\"validos\""), "POST /api/etl con cabecera funciona");

            HttpResponse<String> fuera = http.send(HttpRequest.newBuilder(URI.create(url + "%2e%2e/src/Main.java")).build(),
                    HttpResponse.BodyHandlers.ofString());
            comprobar(fuera.statusCode() == 404, "no se puede salir de la carpeta web/");
        } finally {
            web.detener();
        }
        System.out.println("WebPdfTest: OK");
    }

    private static String get(HttpClient http, String url) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofString()).body();
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }
}
