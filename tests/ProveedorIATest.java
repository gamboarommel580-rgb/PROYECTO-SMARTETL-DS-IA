import algoritmos.BFS;
import algoritmos.ConstructorEstructuras;
import com.sun.net.httpserver.HttpServer;
import estructuras.Grafo;
import etl.Extract;
import etl.Transform;
import ia.AnalizadorIA;
import ia.Diagrama;
import ia.GeneradorFlujograma;
import ia.Json;
import web.ServidorWeb;

import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Proveedores de IA sin internet: la configuracion se pasa como el texto de un .env y la
 * API compatible con OpenAI es un servidor falso en 127.0.0.1 que guarda lo que recibe.
 */
public class ProveedorIATest {

    /** Lo que recibio el servidor falso en la ultima peticion. */
    private static String ultimaRuta;
    private static String ultimaAutorizacion;
    private static String ultimoCuerpo;

    /** Lo que respondera el servidor falso. */
    private static int codigoRespuesta = 200;
    private static String cuerpoRespuesta = "";

    public static void main(String[] args) throws Exception {
        AnalizadorIA.usarSoloModoLocal(false);
        HttpServer falso = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        falso.createContext("/", ex -> {
            ultimaRuta = ex.getRequestURI().getPath();
            ultimaAutorizacion = ex.getRequestHeaders().getFirst("Authorization");
            ultimoCuerpo = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] datos = cuerpoRespuesta.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "application/json");
            ex.sendResponseHeaders(codigoRespuesta, datos.length);
            try (OutputStream salida = ex.getResponseBody()) {
                salida.write(datos);
            }
        });
        falso.start();
        String base = "http://127.0.0.1:" + falso.getAddress().getPort() + "/openai/v1";
        try {
            configuracion();
            llamadas(base);
            interfazWeb(base);
        } finally {
            falso.stop(0);
            AnalizadorIA.usarConfiguracionDePrueba(null);
            AnalizadorIA.usarSoloModoLocal(true);
        }
        System.out.println("OK: proveedor Anthropic u OpenAI compatible desde .env, llamadas y respaldo local sin internet");
    }

    /** Que proveedor y modelo se eligen segun el .env. */
    private static void configuracion() {
        AnalizadorIA.usarConfiguracionDePrueba("");
        comprobar(AnalizadorIA.proveedor().equals("anthropic") && !AnalizadorIA.apiConfigurada()
                && AnalizadorIA.modelo().equals("claude-haiku-5-5")
                && AnalizadorIA.descripcion().equals("Modo local (sin clave de API configurada)"),
                "sin .env sigue Anthropic en modo local");

        AnalizadorIA.usarConfiguracionDePrueba("ANTHROPIC_API_KEY=clave-a\n# SMARTETL_IA_MODELO=no-se-lee\n");
        comprobar(AnalizadorIA.apiConfigurada() && AnalizadorIA.nombreProveedor().equals("Anthropic")
                && AnalizadorIA.descripcion().equals("API Anthropic, modelo claude-haiku-5-5"),
                "con ANTHROPIC_API_KEY usa Anthropic y la linea comentada no cuenta");
        AnalizadorIA.usarConfiguracionDePrueba("ANTHROPIC_API_KEY=clave-a\nSMARTETL_IA_MODELO=otro-modelo\n");
        comprobar(AnalizadorIA.modelo().equals("otro-modelo"), "modelo de Anthropic configurable");

        AnalizadorIA.usarConfiguracionDePrueba("IA_PROVEEDOR=openai\nIA_URL=https://api.groq.com/openai/v1\n"
                + "IA_MODELO=llama-3.3-70b-versatile\nIA_CLAVE=gsk_prueba\n");
        comprobar(AnalizadorIA.apiConfigurada() && AnalizadorIA.proveedor().equals("openai")
                && AnalizadorIA.modelo().equals("llama-3.3-70b-versatile")
                && AnalizadorIA.descripcion().equals("API OpenAI compatible (api.groq.com), modelo llama-3.3-70b-versatile"),
                "Groq como proveedor compatible con OpenAI");

        AnalizadorIA.usarConfiguracionDePrueba("IA_PROVEEDOR= OpenAI \nIA_URL=https://openrouter.ai/api/v1/chat/completions\n"
                + "IA_MODELO=meta-llama/llama-3.3-70b-instruct\nIA_CLAVE=\"sk-or-prueba\"\n");
        comprobar(AnalizadorIA.apiConfigurada() && AnalizadorIA.nombreProveedor().equals("OpenAI compatible (openrouter.ai)"),
                "mayusculas, espacios, comillas y URL completa");

        AnalizadorIA.usarConfiguracionDePrueba("IA_PROVEEDOR=openai\nIA_URL=https://api.mistral.ai/v1\nIA_MODELO=\n"
                + "ANTHROPIC_API_KEY=clave-a\n");
        comprobar(!AnalizadorIA.apiConfigurada()
                && AnalizadorIA.descripcion().equals("Modo local (IA_PROVEEDOR=openai, pero falta IA_MODELO, IA_CLAVE)"),
                "si falta algo avisa que falta y no cae en Anthropic");

        AnalizadorIA.usarConfiguracionDePrueba("IA_PROVEEDOR=gemini\nANTHROPIC_API_KEY=clave-a\n");
        comprobar(!AnalizadorIA.apiConfigurada() && AnalizadorIA.descripcion().contains("proveedor desconocido"),
                "proveedor desconocido queda en modo local");

        AnalizadorIA.usarConfiguracionDePrueba("ANTHROPIC_API_KEY=clave-a\n");
        AnalizadorIA.usarSoloModoLocal(true);
        comprobar(!AnalizadorIA.apiConfigurada() && AnalizadorIA.descripcion().startsWith("Modo local"),
                "el modo solo local manda sobre la configuracion");
        AnalizadorIA.usarSoloModoLocal(false);

        comprobar(Json.extraerContenidoChat("{\"id\":\"x\",\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\","
                + "\"content\": \"Hola \\\"mundo\\\"\\n\\u00e1rbol\"}}]}").equals("Hola \"mundo\"\nárbol"),
                "lectura de content con espacios y escapes");
        comprobar(Json.extraerContenidoChat("{\"choices\":[{\"message\":{\"content\":[{\"type\":\"text\",\"text\":\"A[Inicio] --> B\"}]}}]}")
                .equals("A[Inicio] --> B"), "content como lista de partes");
        comprobar(Json.extraerContenidoChat("{\"choices\":[{\"message\":{\"content\":null}}]}").isEmpty()
                && Json.extraerContenidoChat("{\"error\":{\"message\":\"x\"}}").isEmpty(), "sin content no hay texto");
    }

    /** Llamadas reales al servidor falso: peticion enviada, respuesta leida y respaldo local. */
    private static void llamadas(String base) throws Exception {
        AnalizadorIA.usarConfiguracionDePrueba("IA_PROVEEDOR=openai\nIA_URL=" + base + "/\nIA_MODELO=modelo-falso\n"
                + "IA_CLAVE=clave-falsa\n");
        codigoRespuesta = 200;
        cuerpoRespuesta = respuestaChat("Respuesta \\\"del\\\" modelo\\nsegunda linea");

        AnalizadorIA.Respuesta r = AnalizadorIA.consultar("prueba_openai", "Explica la cola [IS101]", "respaldo local");
        comprobar(r.vieneDeApi() && r.texto.equals("Respuesta \"del\" modelo\nsegunda linea"), "lee la respuesta del modelo");
        comprobar(r.origen.equals("API OpenAI compatible (127.0.0.1), modelo modelo-falso"), "origen con proveedor y modelo");
        comprobar("/openai/v1/chat/completions".equals(ultimaRuta), "agrega /chat/completions a la URL base");
        comprobar("Bearer clave-falsa".equals(ultimaAutorizacion), "envia la clave como Bearer");
        comprobar(ultimoCuerpo.contains("\"model\":\"modelo-falso\"") && ultimoCuerpo.contains("\"role\":\"user\"")
                && ultimoCuerpo.contains("Explica la cola [IS101]") && ultimoCuerpo.contains("\"max_tokens\":900"),
                "cuerpo en formato chat/completions");
        String evidencia = Files.readString(Path.of(AnalizadorIA.CARPETA_EVIDENCIAS, "prueba_openai.md"), StandardCharsets.UTF_8);
        comprobar(evidencia.contains("API OpenAI compatible") && !evidencia.contains("clave-falsa"),
                "la evidencia guarda el proveedor pero nunca la clave");

        // El prompt real del arbol llega estructurado y sin datos personales
        Transform t = new Transform();
        t.estudiantes(Extract.leerCSV("data/estudiantes.csv"));
        t.asignaturas(Extract.leerCSV("data/asignaturas.csv"));
        t.prerequisitos(Extract.leerCSV("data/prerrequisitos.csv"));
        AnalizadorIA.explicarArbol(ConstructorEstructuras.construirBST(t.getEstudiantes()));
        comprobar(ultimoCuerpo.contains("## ROL") && ultimoCuerpo.contains("## FORMATO DE SALIDA")
                && !ultimoCuerpo.contains("0000000001") && !ultimoCuerpo.contains("Alumno"),
                "el prompt del arbol llega al proveedor sin IDs ni nombres");

        // Flujograma: si el modelo devuelve un bloque Mermaid se usa como version de la IA
        Grafo<String> grafo = ConstructorEstructuras.construirGrafo(t.getAsignaturas(), t.getPrerequisitos());
        Diagrama programa = GeneradorFlujograma.bfs(BFS.recorrer(grafo, "IS101"));
        cuerpoRespuesta = respuestaChat("```mermaid\\nflowchart TD\\n    A([Inicio]) --> B[Encolar IS101]\\n```");
        Diagrama propuesto = AnalizadorIA.flujogramaConIA("bfs", "BFS", BFS.recorrer(grafo, "IS101").getTraza(), programa);
        comprobar(propuesto != programa && propuesto.getMermaid().startsWith("flowchart TD")
                && propuesto.getDescripcion().contains("modelo-falso"), "flujograma propuesto por el proveedor");

        // Errores del proveedor: se vuelve al modo local con el motivo
        codigoRespuesta = 401;
        cuerpoRespuesta = "{\"error\":{\"message\":\"Invalid API Key\"}}";
        r = AnalizadorIA.consultar("prueba_openai", "hola", "respaldo local");
        comprobar(!r.vieneDeApi() && r.texto.equals("respaldo local")
                && r.origen.equals("Modo local (la API no respondio: codigo HTTP 401)"), "clave rechazada usa el respaldo");
        codigoRespuesta = 200;
        cuerpoRespuesta = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":null}}]}";
        r = AnalizadorIA.consultar("prueba_openai", "hola", "respaldo local");
        comprobar(r.origen.equals("Modo local (la API no respondio: respuesta vacia)"), "respuesta vacia usa el respaldo");
        comprobar(AnalizadorIA.flujogramaConIA("bfs", "BFS", BFS.recorrer(grafo, "IS101").getTraza(), programa) == programa,
                "sin respuesta util se queda el flujograma del programa");

        AnalizadorIA.usarConfiguracionDePrueba("IA_PROVEEDOR=openai\nIA_URL=http://127.0.0.1:1/v1\nIA_MODELO=m\nIA_CLAVE=c\n");
        r = AnalizadorIA.consultar("prueba_openai", "hola", "respaldo local");
        comprobar(r.texto.equals("respaldo local") && r.origen.startsWith("Modo local (la API no respondio"),
                "sin conexion usa el respaldo");
    }

    /** La web informa el proveedor y el modelo activos. */
    private static void interfazWeb(String base) throws Exception {
        AnalizadorIA.usarConfiguracionDePrueba("IA_PROVEEDOR=openai\nIA_URL=" + base + "\nIA_MODELO=modelo-falso\n"
                + "IA_CLAVE=clave-falsa\n");
        ServidorWeb web = new ServidorWeb(new app.SistemaSmartETL());
        String url = web.iniciar(0);
        try {
            String estado = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create(url + "api/estado")).build(),
                    HttpResponse.BodyHandlers.ofString()).body();
            comprobar(estado.contains("\"iaApi\":true") && estado.contains("\"proveedor\":\"OpenAI compatible (127.0.0.1)\"")
                    && estado.contains("\"modelo\":\"modelo-falso\"") && !estado.contains("clave-falsa"),
                    "la web muestra proveedor y modelo sin la clave");
        } finally {
            web.detener();
        }
    }

    private static String respuestaChat(String contenidoEscapado) {
        return "{\"id\":\"chatcmpl-1\",\"object\":\"chat.completion\",\"model\":\"modelo-falso\",\"choices\":[{\"index\":0,"
                + "\"message\":{\"role\":\"assistant\",\"content\":\"" + contenidoEscapado + "\"},\"finish_reason\":\"stop\"}],"
                + "\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":5}}";
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
