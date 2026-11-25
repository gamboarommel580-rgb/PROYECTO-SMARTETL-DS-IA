package ia;

import algoritmos.BFS;
import estructuras.ArbolBST;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.Vertice;
import etl.Transform;
import model.ConteoError;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Conecta el programa con un modelo de IA generativa.
 *
 * Si hay una clave configurada, envia el prompt con el estado real de la estructura
 * y devuelve la respuesta del modelo. Si no hay clave o no hay internet, genera una
 * explicacion en MODO LOCAL calculada por el programa a partir de la misma estructura,
 * para que la demostracion nunca dependa de la conexion.
 *
 * Cada consulta se guarda en output/ia/ (prompt, respuesta y origen) como evidencia,
 * tal como exige la guia del proyecto.
 *
 * Configuracion (variables de entorno o archivo .env en la raiz, que nunca se sube):
 *  - Por defecto, API de Anthropic con ANTHROPIC_API_KEY (modelo opcional en SMARTETL_IA_MODELO).
 *  - Con IA_PROVEEDOR=openai, cualquier API compatible con chat/completions de OpenAI
 *    (Groq, OpenRouter, Mistral...) con IA_URL, IA_MODELO e IA_CLAVE.
 */
public class AnalizadorIA {

    public static final String CARPETA_EVIDENCIAS = "output/ia";
    private static final String URL_API = "https://api.anthropic.com/v1/messages";
    private static final String MODELO_POR_DEFECTO = "claude-haiku-5-5";

    public static final String PROVEEDOR_ANTHROPIC = "anthropic";
    public static final String PROVEEDOR_OPENAI = "openai";
    private static final String RUTA_CHAT = "/chat/completions";

    /** Permite a las pruebas trabajar siempre sin red. */
    private static boolean soloLocal = false;

    /** Contenido de un .env de prueba; si no es null reemplaza al entorno y al archivo .env. */
    private static String configuracionDePrueba = null;

    /** Resultado de una consulta: el texto y de donde salio. */
    public static class Respuesta {
        public final String texto;
        public final String origen;

        Respuesta(String texto, String origen) {
            this.texto = texto;
            this.origen = origen;
        }

        public boolean vieneDeApi() {
            return origen.startsWith("API");
        }
    }

    public static void usarSoloModoLocal(boolean valor) {
        soloLocal = valor;
    }

    /** Las pruebas pasan el texto de un .env para no depender de la maquina; null vuelve a lo normal. */
    public static void usarConfiguracionDePrueba(String contenidoEnv) {
        configuracionDePrueba = contenidoEnv;
    }

    /** Proveedor elegido en IA_PROVEEDOR; si no esta, Anthropic como siempre. */
    public static String proveedor() {
        String valor = leerConfiguracion("IA_PROVEEDOR");
        return valor == null ? PROVEEDOR_ANTHROPIC : valor.toLowerCase();
    }

    /** Indica si el proveedor elegido tiene todo lo necesario para llamar a la API. */
    public static boolean apiConfigurada() {
        return !soloLocal && faltante() == null;
    }

    public static String modelo() {
        if (proveedor().equals(PROVEEDOR_OPENAI)) {
            String modelo = leerConfiguracion("IA_MODELO");
            return modelo != null ? modelo : "";
        }
        String modelo = leerConfiguracion("SMARTETL_IA_MODELO");
        return modelo != null ? modelo : MODELO_POR_DEFECTO;
    }

    /** Nombre del proveedor para mostrar: "Anthropic" o "OpenAI compatible (api.groq.com)". */
    public static String nombreProveedor() {
        return switch (proveedor()) {
            case PROVEEDOR_ANTHROPIC -> "Anthropic";
            case PROVEEDOR_OPENAI -> "OpenAI compatible (" + servidor(urlChat()) + ")";
            default -> "desconocido (" + proveedor() + ")";
        };
    }

    /**
     * Texto que ve el usuario sobre la IA activa: "API Anthropic, modelo ..." o, en modo local,
     * por que no se usa la API. Tambien es el origen que se guarda en cada evidencia.
     */
    public static String descripcion() {
        if (soloLocal) {
            return "Modo local (consultas a la API desactivadas)";
        }
        String falta = faltante();
        if (falta != null) {
            return "Modo local (" + falta + ")";
        }
        return "API " + nombreProveedor() + ", modelo " + modelo();
    }

    /** Que le falta a la configuracion del proveedor elegido, o null si esta completa. */
    private static String faltante() {
        switch (proveedor()) {
            case PROVEEDOR_ANTHROPIC:
                return leerConfiguracion("ANTHROPIC_API_KEY") == null ? "sin clave de API configurada" : null;
            case PROVEEDOR_OPENAI:
                StringBuilder falta = new StringBuilder();
                String[] claves = {"IA_URL", "IA_MODELO", "IA_CLAVE"};
                for (String clave : claves) {
                    if (leerConfiguracion(clave) == null) {
                        falta.append(falta.length() == 0 ? "" : ", ").append(clave);
                    }
                }
                return falta.length() == 0 ? null : "IA_PROVEEDOR=openai, pero falta " + falta;
            default:
                return "proveedor desconocido en IA_PROVEEDOR: " + proveedor();
        }
    }

    /** IA_URL completa: si se dio solo la base (https://.../v1) se agrega /chat/completions. */
    private static String urlChat() {
        String url = leerConfiguracion("IA_URL");
        if (url == null) {
            return "";
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url.endsWith(RUTA_CHAT) ? url : url + RUTA_CHAT;
    }

    /** Solo el nombre del servidor de una URL, para no mostrarla entera. */
    private static String servidor(String url) {
        try {
            String host = URI.create(url).getHost();
            return host != null ? host : url;
        } catch (IllegalArgumentException e) {
            return url;
        }
    }

    // ------------------------------------------------------------------
    // Consultas de alto nivel
    // ------------------------------------------------------------------

    public static <K extends Comparable<K>, V> Respuesta explicarArbol(ArbolBST<K, V> arbol) {
        return consultar("explicacion_arbol", GeneradorPrompt.explicarArbol(arbol), explicacionLocalArbol(arbol));
    }

    public static <T> Respuesta explicarGrafo(Grafo<T> grafo, ListaEnlazada<T> ciclo) {
        return consultar("explicacion_grafo", GeneradorPrompt.explicarGrafo(grafo, ciclo),
                explicacionLocalGrafo(grafo, ciclo));
    }

    public static Respuesta analizarErrores(Transform t) {
        return consultar("analisis_errores", GeneradorPrompt.analizarErrores(t), analisisLocalErrores(t));
    }

    /**
     * Pide a la IA un flujograma a partir de la traza. Si la API responde con un bloque
     * Mermaid se usa ese; si no, se usa el flujograma que el programa ya genero.
     */
    public static Diagrama flujogramaConIA(String nombre, String proceso, ListaEnlazada<String> traza,
                                           Diagrama generadoPorPrograma) {
        Respuesta respuesta = consultar("flujograma_" + nombre, GeneradorPrompt.flujogramaDesdeTraza(proceso, traza),
                generadoPorPrograma.getMermaid());
        String mermaid = extraerMermaid(respuesta.texto);
        if (!respuesta.vieneDeApi() || mermaid == null) {
            return generadoPorPrograma;
        }
        return new Diagrama(nombre + "_ia", generadoPorPrograma.getTitulo() + " (version generada por IA)",
                "Diagrama propuesto por el modelo " + modelo() + " a partir de la traza real. "
                        + "Debe revisarse contra el codigo antes de usarlo.", mermaid, true);
    }

    // ------------------------------------------------------------------
    // Nucleo: API o modo local, y evidencia
    // ------------------------------------------------------------------

    public static Respuesta consultar(String nombreEvidencia, String prompt, String respaldoLocal) {
        Respuesta respuesta;
        if (apiConfigurada()) {
            try {
                respuesta = new Respuesta(llamarApi(prompt), descripcion());
            } catch (IOException | InterruptedException | RuntimeException e) {
                respuesta = new Respuesta(respaldoLocal,
                        "Modo local (la API no respondio: " + e.getMessage() + ")");
            }
        } else {
            respuesta = new Respuesta(respaldoLocal, descripcion());
        }
        guardarEvidencia(nombreEvidencia, prompt, respuesta);
        return respuesta;
    }

    /**
     * Envia el prompt al proveedor elegido. Los dos formatos piden lo mismo (modelo, limite de
     * tokens y un mensaje del usuario); cambian la URL, la cabecera de la clave y donde viene
     * el texto en la respuesta.
     */
    private static String llamarApi(String prompt) throws IOException, InterruptedException {
        boolean openai = proveedor().equals(PROVEEDOR_OPENAI);
        String cuerpo = "{\"model\":\"" + Json.escapar(modelo()) + "\",\"max_tokens\":900,"
                + "\"messages\":[{\"role\":\"user\",\"content\":\"" + Json.escapar(prompt) + "\"}]}";

        HttpRequest.Builder solicitud = HttpRequest.newBuilder(URI.create(openai ? urlChat() : URL_API))
                .timeout(Duration.ofSeconds(40))
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo, StandardCharsets.UTF_8));
        if (openai) {
            solicitud.header("Authorization", "Bearer " + leerConfiguracion("IA_CLAVE"));
        } else {
            solicitud.header("x-api-key", leerConfiguracion("ANTHROPIC_API_KEY"))
                    .header("anthropic-version", "2023-06-01");
        }

        HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        HttpResponse<String> respuesta = cliente.send(solicitud.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        if (respuesta.statusCode() != 200) {
            throw new IOException("codigo HTTP " + respuesta.statusCode());
        }
        String texto = openai ? Json.extraerContenidoChat(respuesta.body()) : Json.extraerTextos(respuesta.body());
        if (texto.isBlank()) {
            throw new IOException("respuesta vacia");
        }
        return texto.trim();
    }

    private static void guardarEvidencia(String nombre, String prompt, Respuesta respuesta) {
        try {
            Path archivo = Path.of(CARPETA_EVIDENCIAS, nombre + ".md");
            Files.createDirectories(archivo.getParent());
            String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            String contenido = "# Evidencia de IA: " + nombre + "\n\n"
                    + "- Fecha: " + fecha + "\n- Origen: " + respuesta.origen + "\n\n"
                    + "## Prompt enviado\n\n```text\n" + prompt + "\n```\n\n"
                    + "## Respuesta\n\n" + respuesta.texto + "\n";
            Files.writeString(archivo, contenido, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.out.println("No se pudo guardar la evidencia de IA: " + e.getMessage());
        }
    }

    /**
     * Copia las evidencias de output/ia (que no se sube) a docs/evidencias_ia (que si se sube),
     * para que el docente pueda revisar los prompts y respuestas en GitHub.
     *
     * @return cantidad de archivos copiados
     */
    public static int copiarEvidencias(Path destino) throws IOException {
        Path origen = Path.of(CARPETA_EVIDENCIAS);
        if (!Files.isDirectory(origen)) {
            return 0;
        }
        Files.createDirectories(destino);
        int copiados = 0;
        try (java.nio.file.DirectoryStream<Path> archivos = Files.newDirectoryStream(origen, "*.md")) {
            for (Path archivo : archivos) {
                Files.copy(archivo, destino.resolve(archivo.getFileName()),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                copiados++;
            }
        }
        return copiados;
    }

    /** Lee primero la variable de entorno y luego el archivo .env de la raiz del proyecto. */
    private static String leerConfiguracion(String clave) {
        if (configuracionDePrueba != null) {
            return buscarEnEnv(configuracionDePrueba, clave);
        }
        String valor = System.getenv(clave);
        if (valor != null && !valor.isBlank()) {
            return valor.trim();
        }
        Path archivoEnv = Path.of(".env");
        if (Files.exists(archivoEnv)) {
            try {
                return buscarEnEnv(Files.readString(archivoEnv, StandardCharsets.UTF_8), clave);
            } catch (IOException e) {
                return null;
            }
        }
        return null;
    }

    /** Busca CLAVE=valor en el texto de un .env; las lineas con # son comentarios. Vacio cuenta como null. */
    private static String buscarEnEnv(String contenido, String clave) {
        for (String linea : contenido.split("\\R")) {
            String limpia = linea.trim();
            if (limpia.startsWith(clave + "=")) {
                String encontrado = limpia.substring(clave.length() + 1).trim().replace("\"", "");
                return encontrado.isEmpty() ? null : encontrado;
            }
        }
        return null;
    }

    /** Devuelve el contenido del primer bloque ```mermaid de un texto, o null. */
    static String extraerMermaid(String texto) {
        int inicio = texto.indexOf("```mermaid");
        if (inicio < 0) {
            return texto.trim().startsWith("flowchart") ? texto.trim() + "\n" : null;
        }
        int desde = texto.indexOf('\n', inicio) + 1;
        int fin = texto.indexOf("```", desde);
        return fin > desde ? texto.substring(desde, fin) : null;
    }

    // ------------------------------------------------------------------
    // Explicaciones en modo local (calculadas con la estructura real)
    // ------------------------------------------------------------------

    static <K extends Comparable<K>, V> String explicacionLocalArbol(ArbolBST<K, V> arbol) {
        if (arbol.estaVacio()) {
            return "El arbol esta vacio: primero construya el BST con los estudiantes validos.";
        }
        int nodos = arbol.contarNodos();
        int altura = arbol.altura();
        int minima = arbol.alturaMinimaPosible();
        ListaEnlazada<K> claves = arbol.clavesInOrden();

        String estado;
        if (nodos > 2 && altura == nodos) {
            estado = "esta DEGENERADO: cada nodo tiene un solo hijo y se comporta como una lista, "
                    + "asi que buscar cuesta lo mismo que en la lista secuencial.";
        } else if (altura == minima) {
            estado = "esta balanceado: su altura (" + altura + ") es la minima posible para " + nodos + " nodos.";
        } else if (altura == minima + 1) {
            estado = "esta casi balanceado: su altura (" + altura + ") supera en un nivel a la minima posible (" + minima + ").";
        } else {
            estado = "esta desbalanceado: su altura es " + altura + " cuando con " + nodos
                    + " nodos podria ser " + minima + ".";
        }

        return "El BST tiene " + nodos + " estudiantes indexados por ID y su raiz es " + arbol.getRaiz().getClave() + ".\n"
                + "Los IDs menores que la raiz quedaron en el subarbol izquierdo y los mayores en el derecho.\n"
                + "Tiene " + arbol.contarHojas() + (arbol.contarHojas() == 1 ? " hoja" : " hojas") + " y una altura de " + altura + " niveles, por lo que el arbol " + estado + "\n"
                + "En el peor caso, buscar un ID cuesta " + altura + " comparaciones, frente a " + nodos
                + " de la busqueda secuencial en la lista.\n"
                + "El recorrido InOrden devuelve los IDs ordenados, desde " + claves.obtener(0) + " hasta "
                + claves.obtener(claves.tamanio() - 1) + ".\n"
                + "Si los IDs se insertaran ya ordenados, el arbol tendria altura " + nodos
                + " y perderia su ventaja; un AVL lo evitaria rebalanceando.";
    }

    static <T> String explicacionLocalGrafo(Grafo<T> grafo, ListaEnlazada<T> ciclo) {
        if (grafo.estaVacio()) {
            return "El grafo esta vacio: primero construya el grafo de prerrequisitos.";
        }
        ListaEnlazada<T> iniciales = GeneradorPrompt.sinPrerrequisitos(grafo);

        T masCritica = null;
        int maxDependientes = -1;
        T masExigente = null;
        int maxPrerrequisitos = -1;
        for (Nodo<Vertice<T>> v = grafo.getVertices().getCabeza(); v != null; v = v.siguiente) {
            int dependientes = BFS.alcanzables(grafo, v.dato.getDato()).tamanio();
            if (dependientes > maxDependientes) {
                maxDependientes = dependientes;
                masCritica = v.dato.getDato();
            }
            int prerrequisitos = grafo.predecesores(v.dato.getDato()).tamanio();
            if (prerrequisitos > maxPrerrequisitos) {
                maxPrerrequisitos = prerrequisitos;
                masExigente = v.dato.getDato();
            }
        }

        StringBuilder texto = new StringBuilder();
        texto.append("El grafo tiene ").append(grafo.cantidadVertices()).append(" asignaturas y ")
                .append(grafo.cantidadAristas()).append(" relaciones de prerrequisito, guardadas en listas de adyacencia.\n");
        texto.append("Se pueden tomar sin requisitos: ").append(unir(iniciales)).append(".\n");
        texto.append("La asignatura mas critica es ").append(masCritica).append(": si se reprueba, se bloquean ")
                .append(maxDependientes).append(" asignaturas que dependen de ella directa o indirectamente.\n");
        texto.append(masExigente).append(" es la que tiene mas prerrequisitos directos (")
                .append(maxPrerrequisitos).append(").\n");
        if (ciclo == null || ciclo.estaVacia()) {
            texto.append("No hay dependencias circulares, asi que existe un orden valido para cursar toda la malla.");
        } else {
            texto.append("Hay una dependencia circular: ").append(unirCiclo(ciclo))
                    .append(". Ningun estudiante podria cursar esas materias, porque cada una exige haber aprobado la otra.");
        }
        return texto.toString();
    }

    static String analisisLocalErrores(Transform t) {
        int errores = t.getErrores().tamanio();
        int procesados = t.getProcesados();
        if (procesados == 0) {
            return "Todavia no se ha ejecutado el ETL.";
        }
        double porcentaje = 100.0 * errores / procesados;
        ConteoError mayor = null;
        for (Nodo<ConteoError> n = t.getEstadisticas().getCabeza(); n != null; n = n.siguiente) {
            if (mayor == null || n.dato.getCantidad() > mayor.getCantidad()) {
                mayor = n.dato;
            }
        }
        StringBuilder texto = new StringBuilder();
        texto.append(String.format("Se procesaron %d registros y se descartaron %d (%.1f %%).%n",
                procesados, errores, porcentaje));
        if (mayor != null) {
            texto.append("El motivo mas frecuente fue ").append(mayor.getMotivo()).append(" con ")
                    .append(mayor.getCantidad()).append(" casos.\n");
            texto.append("Desglose: ").append(unir(t.getEstadisticas())).append(".\n");
        }
        texto.append("Los errores de referencia indican matriculas que apuntan a estudiantes o asignaturas que no existen; ")
                .append("conviene validar esas claves en el sistema de origen antes de exportar.\n");
        texto.append("Los errores de rango y de formato sugieren agregar controles en el formulario de ingreso de datos.");
        return texto.toString();
    }

    private static <T> String unir(ListaEnlazada<T> lista) {
        StringBuilder sb = new StringBuilder();
        for (Nodo<T> n = lista.getCabeza(); n != null; n = n.siguiente) {
            sb.append(sb.length() == 0 ? "" : ", ").append(n.dato);
        }
        return sb.length() == 0 ? "ninguna" : sb.toString();
    }

    private static <T> String unirCiclo(ListaEnlazada<T> lista) {
        StringBuilder sb = new StringBuilder();
        for (Nodo<T> n = lista.getCabeza(); n != null; n = n.siguiente) {
            sb.append(sb.length() == 0 ? "" : " -> ").append(n.dato);
        }
        return sb.toString();
    }
}
