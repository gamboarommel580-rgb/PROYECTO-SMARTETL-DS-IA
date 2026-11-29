import app.ReportePdf;
import app.SistemaSmartETL;
import ia.AnalizadorIA;
import web.ServidorWeb;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pruebas de la interfaz web y su API con HttpClient del JDK, sin librerias.
 * Levanta el servidor real en un puerto libre y recorre cada endpoint: casos normales,
 * parametros vacios o invalidos, IDs inexistentes, insercion y eliminacion, modo masivo,
 * POST sin la cabecera X-SmartETL, rutas fuera de web/ y el reporte PDF.
 */
public class WebApiTest {

    /** Un caso devuelve true si paso; si lanza una excepcion tambien cuenta como fallo. */
    private interface Caso {
        boolean probar() throws Exception;
    }

    private static HttpClient http;
    private static String url;
    private static int puerto;
    private static int correctos;
    private static final StringBuilder fallas = new StringBuilder();

    public static void main(String[] args) throws Exception {
        AnalizadorIA.usarSoloModoLocal(true);
        correctos = 0;
        fallas.setLength(0);
        Files.deleteIfExists(ReportePdf.RUTA);

        ServidorWeb web = new ServidorWeb(new SistemaSmartETL());
        url = web.iniciar(0);
        puerto = URI.create(url).getPort();
        http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        try {
            arranque();
            archivosEstaticos();
            rutasFueraDeWeb();
            cabeceraYMetodos();
            sinEtl();
            etl();
            listaYBusqueda();
            ordenamiento();
            arbol();
            grafo();
            iaYDiagramas();
            insertarYEliminar();
            pdf();
            concurrencia();
            modoMasivo();
        } finally {
            web.detener();
        }

        int total = correctos + contarFallas();
        System.out.println("WebApiTest: " + correctos + " de " + total + " casos de la web y su API");
        if (contarFallas() > 0) {
            throw new AssertionError(contarFallas() + " casos fallidos:" + fallas);
        }
    }

    // ------------------------------------------------------------------
    // Grupos de casos
    // ------------------------------------------------------------------

    private static void arranque() {
        caso("iniciar(0) usa un puerto libre real", () -> puerto > 0 && url.equals("http://localhost:" + puerto + "/"));
        caso("puerto negativo se rechaza", () -> puertoInvalido(-1));
        caso("puerto mayor a 65535 se rechaza", () -> puertoInvalido(65536));
        caso("estado inicial sin ETL", () -> {
            String e = getJson("api/estado");
            return bool(e, "ok") && !bool(e, "etlListo") && num(e, "estudiantes") == 0 && !bool(e, "masivo");
        });
        caso("estado indica que todavia no hay PDF", () -> !bool(getJson("api/estado"), "hayPdf"));
        caso("estado trae el modelo y el limite cuadratico",
                () -> getJson("api/estado").contains("\"modelo\":") && num(getJson("api/estado"), "limiteCuadratico") == 20000);
    }

    private static boolean puertoInvalido(int candidato) {
        ServidorWeb prueba = new ServidorWeb(new SistemaSmartETL());
        try {
            prueba.iniciar(candidato);
            return false;
        } catch (IOException esperado) {
            return esperado.getMessage().contains("Puerto fuera del rango");
        } finally {
            prueba.detener();
        }
    }

    private static void archivosEstaticos() {
        caso("GET / sirve index.html", () -> {
            HttpResponse<String> r = get("");
            return r.statusCode() == 200 && r.body().contains("<title>SmartETL-DS") && tipo(r).startsWith("text/html");
        });
        caso("GET /index.html", () -> get("index.html").statusCode() == 200);
        caso("CSS con su content-type", () -> tipo(get("css/estilo.css")).startsWith("text/css"));
        caso("app.js con su content-type", () -> tipo(get("js/app.js")).startsWith("text/javascript"));
        caso("util.js y dibujo.js", () -> get("js/util.js").statusCode() == 200 && get("js/dibujo.js").statusCode() == 200);
        caso("subcarpeta estatica dentro de web/", () -> get("estatica/index.html").statusCode() == 200);
        caso("extension desconocida como octet-stream", () -> tipo(get("estatica/README.md")).equals("application/octet-stream"));
        caso("cabeceras nosniff y no-store", () -> {
            HttpResponse<String> r = get("index.html");
            return "nosniff".equals(r.headers().firstValue("X-Content-Type-Options").orElse(""))
                    && "no-store".equals(r.headers().firstValue("Cache-Control").orElse(""));
        });
        caso("archivo inexistente da 404", () -> get("no-existe.html").statusCode() == 404);
        caso("una carpeta no se sirve", () -> get("js/").statusCode() == 404);
        caso("/api sin barra final no es la API", () -> get("api").statusCode() == 404);
    }

    private static void rutasFueraDeWeb() {
        caso("../ literal", () -> get("../src/Main.java").statusCode() == 404);
        caso("%2e%2e codificado", () -> get("%2e%2e/src/Main.java").statusCode() == 404);
        caso("barras codificadas %2f", () -> get("js/..%2f..%2fsrc%2fMain.java").statusCode() == 404);
        caso("barra invertida codificada %5c", () -> get("..%5c..%5csrc%5cMain.java").statusCode() == 404);
        caso("ruta absoluta de Windows", () -> get("C:/Windows/win.ini").statusCode() == 404);
        caso("archivo .env de la raiz", () -> get("%2e%2e/.env.example").statusCode() == 404);
        caso("dos puntos dentro de la ruta", () -> get("js/a%3Ab.js").statusCode() == 404);
        caso("caracteres no validos en Windows", () -> get("%3Cscript%3E.html").statusCode() == 404);
        caso("byte nulo en la ruta", () -> get("index.html%00.js").statusCode() == 404);
        caso("barra invertida literal (socket)", () -> {
            int codigo = estado(crudo("GET /..\\..\\src\\Main.java HTTP/1.1", "localhost:" + puerto));
            return codigo == 400 || codigo == 404;
        });
        caso("Host ajeno se rechaza (socket)", () -> estado(crudo("GET /api/estado HTTP/1.1", "evil.example:" + puerto)) == 403);
        caso("Host 127.0.0.1 se acepta (socket)", () -> estado(crudo("GET /api/estado HTTP/1.1", "127.0.0.1:" + puerto)) == 200);
    }

    private static void cabeceraYMetodos() {
        String[] protegidas = {"api/etl", "api/dataset", "api/arbol/insertar?id=0000000077", "api/arbol/eliminar?id=0000000001",
            "api/pdf", "api/abrir-carpeta"};
        for (String ruta : protegidas) {
            caso("POST " + ruta + " sin X-SmartETL da 403", () -> metodo("POST", ruta, false).statusCode() == 403);
        }
        caso("el POST rechazado no ejecuto el ETL", () -> !bool(getJson("api/estado"), "etlListo"));
        String[] soloPost = {"api/etl", "api/dataset", "api/arbol/insertar", "api/arbol/eliminar", "api/abrir-carpeta"};
        for (String ruta : soloPost) {
            caso("GET " + ruta + " da 405", () -> get(ruta).statusCode() == 405 && json(get(ruta).body()));
        }
        caso("PUT /api/etl da 405", () -> metodo("PUT", "api/etl", true).statusCode() == 405);
        caso("DELETE /api/arbol/eliminar da 405", () -> metodo("DELETE", "api/arbol/eliminar?id=1", true).statusCode() == 405);
        caso("endpoint inexistente da 404 en JSON", () -> {
            HttpResponse<String> r = get("api/no-existe");
            return r.statusCode() == 404 && json(r.body()) && !bool(r.body(), "ok");
        });
        caso("respuestas de la API en JSON UTF-8", () -> tipo(get("api/estado")).equals("application/json; charset=utf-8"));
        caso("porcentaje mal codificado da 400 (socket)",
                () -> estado(crudo("GET /api/buscar?id=%zz HTTP/1.1", "localhost:" + puerto)) == 400);
        caso("HEAD /api/estado responde 200", () -> metodo("HEAD", "api/estado", false).statusCode() == 200);
        caso("HEAD de un archivo responde sin cuerpo (socket)", () -> {
            String linea = crudo("HEAD /index.html HTTP/1.1", "localhost:" + puerto);
            return estado(linea) == 200;
        });
        caso("POST de un archivo estatico da 405", () -> {
            HttpResponse<String> r = metodo("POST", "index.html", false);
            return r.statusCode() == 405 && "GET, HEAD".equals(r.headers().firstValue("Allow").orElse(""));
        });
        caso("PUT de un archivo estatico da 405", () -> metodo("PUT", "css/estilo.css", false).statusCode() == 405);
    }

    private static void sinEtl() {
        String[] rutas = {"api/lista", "api/buscar?id=0000000001", "api/arbol", "api/arbol/recorrido", "api/grafo",
            "api/recorrido?origen=IS101", "api/ruta?origen=IS101&destino=IS401", "api/ia", "api/diagramas"};
        for (String ruta : rutas) {
            caso(ruta + " sin ETL avisa sinEtl", () -> {
                String b = get(ruta).body();
                return json(b) && !bool(b, "ok") && bool(b, "sinEtl");
            });
        }
        caso("ordenar sin ETL da ok false", () -> !bool(getJson("api/ordenar?alg=4&crit=1"), "ok"));
        caso("diagrama sin ETL da 409", () -> get("api/diagrama?nombre=etl").statusCode() == 409);
        caso("grafo de prueba con ciclo no necesita ETL", () -> {
            HttpResponse<String> r = get("api/grafo?prueba=1");
            return r.statusCode() == 200 && bool(r.body(), "ok") && r.body().contains("\"ciclo\":[\"IS102\"");
        });
        caso("insertar sin ETL se rechaza", () -> !bool(postJson("api/arbol/insertar?id=0000000077"), "ok"));
        caso("eliminar sin ETL se rechaza", () -> !bool(postJson("api/arbol/eliminar?id=0000000001"), "ok"));
        caso("GET del PDF antes de generarlo da 404", () -> get("api/pdf").statusCode() == 404);
    }

    private static void etl() {
        caso("POST /api/etl con cabecera", () -> {
            String b = postJson("api/etl");
            return bool(b, "ok") && num(b, "procesados") == 43 && num(b, "validos") == 35 && num(b, "errores") == 8;
        });
        caso("ETL separa los cuatro archivos", () -> {
            String b = postJson("api/etl");
            return num(b, "estudiantes") == 12 && num(b, "asignaturas") == 8 && num(b, "matriculas") == 7
                    && num(b, "prerrequisitos") == 8;
        });
        caso("ETL dos veces da los mismos conteos", () -> num(postJson("api/etl"), "errores") == 8);
        caso("motivos de error por categoria", () -> {
            String b = postJson("api/etl");
            return b.contains("{\"motivo\":\"DUPLICADO\",\"cantidad\":1}") && cuenta(b, "\"motivo\":") >= 7 + 8;
        });
        caso("tope de la pila con los 8 errores", () -> cuenta(postJson("api/etl").split("\"pila\"")[1], "\"fuente\":") == 8);
        caso("estado despues del ETL", () -> {
            String e = getJson("api/estado");
            return bool(e, "etlListo") && num(e, "estudiantes") == 12 && "data".equals(texto(e, "carpeta"));
        });
        caso("salida lista los archivos de Load y sus diagramas", () -> {
            String b = getJson("api/salida");
            return b.contains("output/estudiantes_limpios.csv") && b.contains("output/errores_etl.txt")
                    && b.contains("output/reporte_etl.txt") && b.contains("output/diagramas/etl.md")
                    && b.contains("output/diagramas/dfs.md");
        });
    }

    private static void listaYBusqueda() {
        caso("lista por defecto", () -> {
            String b = getJson("api/lista");
            return num(b, "total") == 12 && cuenta(b, "\"nombres\":") == 12;
        });
        caso("lista con n=3", () -> cuenta(getJson("api/lista?n=3"), "\"nombres\":") == 3);
        caso("lista con n=0", () -> cuenta(getJson("api/lista?n=0"), "\"nombres\":") == 0);
        caso("lista con n negativo", () -> cuenta(getJson("api/lista?n=-5"), "\"nombres\":") == 0);
        caso("lista con n no numerico usa el valor por defecto", () -> cuenta(getJson("api/lista?n=abc"), "\"nombres\":") == 12);
        caso("buscar sin ID", () -> {
            String b = getJson("api/buscar?id=");
            return !bool(b, "ok") && b.contains("Escriba un ID");
        });
        caso("buscar con ID de solo espacios", () -> !bool(getJson("api/buscar?id=%20%20"), "ok"));
        caso("buscar ID existente", () -> {
            String b = getJson("api/buscar?id=0000000003");
            return bool(b, "encontrado") && b.contains("\"id\":\"0000000003\"") && num(b, "arbol") <= 4
                    && num(b, "secuencial") >= 1 && b.contains("\"camino\":[\"0000000008\"");
        });
        caso("buscar con espacios alrededor", () -> bool(getJson("api/buscar?id=%200000000003%20"), "encontrado"));
        caso("buscar ID inexistente", () -> {
            String b = getJson("api/buscar?id=9999999999");
            return bool(b, "ok") && !bool(b, "encontrado") && num(b, "secuencial") == 12;
        });
        caso("buscar ID con formato invalido", () -> !bool(getJson("api/buscar?id=ID_INVALIDO"), "encontrado"));
        caso("buscar texto con comillas", () -> json(getJson("api/buscar?id=" + codificar("a\"b\\c"))));
    }

    private static void ordenamiento() {
        String[] algoritmos = {"Bubble", "Insertion", "Selection", "Merge"};
        for (int alg = 1; alg <= 4; alg++) {
            int a = alg;
            caso("ordenar con " + algoritmos[alg - 1], () -> {
                String b = getJson("api/ordenar?alg=" + a + "&crit=1&n=12");
                return bool(b, "ok") && num(b, "elementos") == 12 && primerValor(b, "id").equals("0000000001");
            });
        }
        caso("ordenar por apellido", () -> bool(getJson("api/ordenar?alg=2&crit=2"), "ok"));
        caso("ordenar por promedio de mayor a menor", () -> primerValor(getJson("api/ordenar?alg=4&crit=3"), "id").equals("0000000003"));
        caso("ordenar asignaturas por codigo", () -> {
            String b = getJson("api/ordenar?alg=3&crit=4");
            return "asignaturas".equals(texto(b, "tipo")) && primerValor(b, "codigo").equals("AL301") && num(b, "elementos") == 8;
        });
        caso("algoritmo 0 no es valido", () -> !bool(getJson("api/ordenar?alg=0&crit=1"), "ok"));
        caso("algoritmo 5 no es valido", () -> !bool(getJson("api/ordenar?alg=5&crit=1"), "ok"));
        caso("criterio 9 no es valido", () -> getJson("api/ordenar?alg=4&crit=9").contains("Opcion no valida"));
        caso("algoritmo no numerico usa Merge", () -> getJson("api/ordenar?alg=x&crit=1").contains("Merge"));
        caso("ordenar con n=2 devuelve 2 filas", () -> cuenta(getJson("api/ordenar?alg=4&crit=1&n=2"), "\"id\":") == 2);
        caso("comparacion de algoritmos", () -> {
            String b = getJson("api/comparar");
            return bool(b, "ok") && b.contains("Merge") && b.contains("5000");
        });
    }

    private static void arbol() {
        caso("arbol completo", () -> {
            String b = getJson("api/arbol");
            return num(b, "nodos") == 12 && num(b, "altura") == 4 && num(b, "alturaMinima") == 4
                    && b.contains("\"raiz\":{\"k\":\"0000000008\"");
        });
        caso("arbol con un nivel queda cortado", () -> {
            String b = getJson("api/arbol?niveles=1");
            return bool(b, "cortado") && !b.contains("\"l\":") && bool(b, "masAbajo");
        });
        caso("niveles mayores que 6 se limitan", () -> num(getJson("api/arbol?niveles=99"), "niveles") == 6);
        caso("niveles negativos suben a 1", () -> num(getJson("api/arbol?niveles=-3"), "niveles") == 1);
        caso("camino de busqueda resaltado", () -> cuenta(getJson("api/arbol?camino=0000000003"), "\"enCamino\":true") == 4);
        caso("camino de un ID inexistente muestra hasta donde bajo", () -> {
            int resaltados = cuenta(getJson("api/arbol?camino=X"), "\"enCamino\":true");
            return resaltados >= 1 && resaltados <= 4;
        });
        caso("InOrden devuelve los IDs ordenados", () -> {
            String b = getJson("api/arbol/recorrido?tipo=1");
            return b.contains("InOrden") && primerValor(b, "ids").equals("0000000001") && num(b, "total") == 12;
        });
        caso("PreOrden empieza por la raiz", () -> primerValor(getJson("api/arbol/recorrido?tipo=2"), "ids").equals("0000000008"));
        caso("PostOrden termina en la raiz", () -> getJson("api/arbol/recorrido?tipo=3&n=100").endsWith("\"0000000008\"]}"));
        caso("tipo de recorrido desconocido usa InOrden", () -> getJson("api/arbol/recorrido?tipo=9").contains("InOrden"));
        caso("recorrido con n=2", () -> getJson("api/arbol/recorrido?n=2").contains("\"ids\":[\"0000000001\",\"0000000002\"]"));
    }

    private static void grafo() {
        caso("grafo con vertices y aristas", () -> {
            String b = getJson("api/grafo");
            return cuenta(b, "\"creditos\":") == 8 && cuenta(b, "\"de\":") == 8 && b.contains("\"ciclo\":[]")
                    && b.contains("Estructuras de Datos");
        });
        caso("grafo de prueba con ciclo", () -> {
            String b = getJson("api/grafo?prueba=1");
            return bool(b, "prueba") && b.contains("\"ciclo\":[\"IS102\",\"ED201\",\"AL301\",\"IS102\"]");
        });
        caso("BFS desde IS101", () -> {
            String b = getJson("api/recorrido?alg=bfs&origen=IS101");
            return "IS101 -> IS102 -> ED201 -> BD201 -> AL301 -> SO301 -> IS401".equals(texto(b, "texto"))
                    && b.contains("Encolar IS101 | cola=[IS101]");
        });
        caso("DFS desde IS101", () -> {
            String b = getJson("api/recorrido?alg=dfs&origen=IS101");
            return "IS101 -> IS102 -> ED201 -> BD201 -> IS401 -> AL301 -> SO301".equals(texto(b, "texto"))
                    && b.contains("DFS (Pila)") && b.contains("Apilar");
        });
        caso("alg=DFS en mayusculas tambien es DFS", () -> getJson("api/recorrido?alg=DFS&origen=IS101").contains("DFS (Pila)"));
        caso("algoritmo desconocido usa BFS", () -> getJson("api/recorrido?alg=xyz&origen=IS101").contains("BFS (Cola)"));
        caso("origen en minusculas", () -> "IS101".equals(texto(getJson("api/recorrido?origen=is101"), "origen")));
        caso("recorrido sin origen", () -> !bool(getJson("api/recorrido?alg=bfs"), "ok"));
        caso("recorrido con origen inexistente", () -> getJson("api/recorrido?origen=XX999").contains("No existe la asignatura XX999"));
        caso("origen con comillas se escapa en el JSON", () -> getJson("api/recorrido?origen=" + codificar("X\"Y")).contains("X\\\"Y"));
        caso("ruta existente", () -> {
            String b = getJson("api/ruta?origen=IS101&destino=IS401");
            return bool(b, "existe") && b.contains("\"camino\":[\"IS101\",\"IS102\",\"ED201\",\"BD201\",\"IS401\"]");
        });
        caso("sin ruta en sentido contrario", () -> {
            String b = getJson("api/ruta?origen=IS401&destino=IS101");
            return bool(b, "ok") && !bool(b, "existe") && b.contains("\"camino\":[]");
        });
        caso("ruta de una asignatura a si misma", () -> getJson("api/ruta?origen=ED201&destino=ED201").contains("\"camino\":[\"ED201\"]"));
        caso("ruta sin destino", () -> !bool(getJson("api/ruta?origen=IS101"), "ok"));
        caso("ruta sin parametros", () -> !bool(getJson("api/ruta"), "ok"));
        caso("ruta con asignatura inexistente", () -> getJson("api/ruta?origen=IS101&destino=ZZ000").contains("deben existir"));
    }

    private static void iaYDiagramas() {
        caso("IA explica el arbol en modo local", () -> {
            String b = getJson("api/ia?tipo=arbol");
            return bool(b, "ok") && !bool(b, "api") && texto(b, "origen").startsWith("Modo local") && b.contains("12 estudiantes");
        });
        caso("IA explica el grafo real", () -> getJson("api/ia?tipo=grafo").contains("IS101"));
        caso("IA analiza los errores", () -> getJson("api/ia?tipo=errores").contains("Se procesaron 43 registros"));
        caso("tipo de IA desconocido explica el arbol", () -> getJson("api/ia?tipo=otro").contains("El BST tiene"));
        caso("la consulta deja evidencia con el prompt estructurado", () -> {
            String evidencia = Files.readString(Path.of("output/ia/explicacion_arbol.md"), StandardCharsets.UTF_8);
            return evidencia.contains("## ROL") && evidencia.contains("## FORMATO DE SALIDA") && !evidencia.contains("Alumno");
        });
        caso("lista de diagramas con los 8 flujogramas", () -> {
            String b = getJson("api/diagramas");
            String[] nombres = {"etl", "cola", "pila", "lista", "bst", "bfs", "dfs", "grafo"};
            for (String n : nombres) {
                if (!b.contains("\"nombre\":\"" + n + "\"")) {
                    return false;
                }
            }
            return cuenta(b, "\"dinamico\":true") >= 1;
        });
        caso("diagrama como imagen PNG", () -> {
            HttpResponse<byte[]> r = bytes("api/diagrama?nombre=etl");
            byte[] b = r.body();
            return r.statusCode() == 200 && tipo(r).equals("image/png") && b.length > 1000
                    && (b[0] & 0xff) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
        });
        caso("diagrama inexistente da 404", () -> get("api/diagrama?nombre=no-existe").statusCode() == 404);
        caso("diagrama sin nombre da 404", () -> get("api/diagrama").statusCode() == 404);
        caso("bloque fuera de rango da 404", () -> get("api/diagrama?nombre=etl&bloque=99").statusCode() == 404);
        caso("bloque negativo da 404", () -> get("api/diagrama?nombre=etl&bloque=-1").statusCode() == 404);
        caso("bloque no numerico usa el primero", () -> get("api/diagrama?nombre=bfs&bloque=x").statusCode() == 200);
    }

    private static void insertarYEliminar() {
        String nuevo = "api/arbol/insertar?" + consulta("id", "0000000050", "nombres", "josé  luis", "apellidos", "PÉREZ",
                "edad", "20", "carrera", "Software", "semestre", "3", "promedio", "8.5");
        caso("insertar un estudiante valido", () -> {
            String b = postJson(nuevo);
            return bool(b, "ok") && b.contains("Insertado") && num(getJson("api/arbol"), "nodos") == 13;
        });
        caso("el insertado se normaliza y se guarda en UTF-8", () -> getJson("api/lista?n=100").contains("\"nombres\":\"José Luis\""));
        caso("el insertado se encuentra con las tres busquedas", () -> bool(getJson("api/buscar?id=0000000050"), "encontrado"));
        caso("insertar el mismo ID se rechaza", () -> postJson(nuevo).contains("ya existe"));
        caso("insertar con ID invalido", () -> postJson(estudiante("123", "20", "8")).contains("IDENTIFICADOR_INCORRECTO"));
        caso("insertar con edad fuera de rango", () -> postJson(estudiante("0000000051", "15", "8")).contains("RANGO_EDAD"));
        caso("insertar con promedio mayor a 10", () -> postJson(estudiante("0000000052", "20", "11")).contains("RANGO_PROMEDIO"));
        caso("insertar con promedio 8.5f", () -> postJson(estudiante("0000000053", "20", "8.5f")).contains("FORMATO_NUMERICO"));
        caso("insertar con nombre vacio", () -> postJson("api/arbol/insertar?" + consulta("id", "0000000054", "nombres", "",
                "apellidos", "Vera", "edad", "20", "carrera", "Software", "semestre", "3", "promedio", "8"))
                .contains("CAMPO_OBLIGATORIO"));
        caso("insertar sin parametros", () -> !bool(postJson("api/arbol/insertar"), "ok"));
        caso("los rechazados no entran al arbol", () -> num(getJson("api/arbol"), "nodos") == 13);

        caso("eliminar el insertado", () -> {
            String b = postJson("api/arbol/eliminar?id=0000000050");
            return bool(b, "ok") && b.contains("Nodos restantes: 12") && !bool(getJson("api/buscar?id=0000000050"), "encontrado");
        });
        caso("eliminar dos veces el mismo ID", () -> !bool(postJson("api/arbol/eliminar?id=0000000050"), "ok"));
        caso("eliminar sin ID", () -> !bool(postJson("api/arbol/eliminar"), "ok"));
        caso("eliminar ID inexistente", () -> postJson("api/arbol/eliminar?id=9999999999").contains("No existe"));
        caso("eliminar quita tambien sus matriculas", () -> postJson("api/arbol/eliminar?id=0000000001").contains("matricula"));
        caso("eliminar la raiz mantiene el BST ordenado", () -> {
            boolean ok = bool(postJson("api/arbol/eliminar?id=0000000008"), "ok");
            String b = getJson("api/arbol/recorrido?tipo=1&n=100");
            return ok && num(b, "total") == 10 && primerValor(b, "ids").equals("0000000002")
                    && !getJson("api/arbol").contains("\"raiz\":{\"k\":\"0000000008\"");
        });
        caso("la lista tambien pierde los eliminados", () -> num(getJson("api/lista"), "total") == 10);
        caso("un nuevo ETL restaura los datos", () -> num(postJson("api/etl"), "estudiantes") == 12);
    }

    private static void pdf() {
        caso("POST /api/pdf genera el reporte", () -> {
            String b = postJson("api/pdf");
            return bool(b, "ok") && "output/reporte_completo.pdf".equals(texto(b, "ruta")) && num(b, "bytes") > 50_000;
        });
        caso("GET /api/pdf entrega un PDF valido", () -> {
            HttpResponse<byte[]> r = bytes("api/pdf");
            byte[] b = r.body();
            String inicio = new String(b, 0, 8, StandardCharsets.ISO_8859_1);
            String fin = new String(b, b.length - 16, 16, StandardCharsets.ISO_8859_1);
            return r.statusCode() == 200 && tipo(r).equals("application/pdf") && inicio.startsWith("%PDF-1.") && fin.contains("%%EOF")
                    && r.headers().firstValue("Content-Disposition").orElse("").contains("reporte_completo.pdf");
        });
        caso("estado indica que ya hay PDF", () -> bool(getJson("api/estado"), "hayPdf"));
        caso("generar otra vez reemplaza el mismo archivo", () -> {
            double antes = num(postJson("api/pdf"), "bytes");
            return Files.size(ReportePdf.RUTA) == (long) antes;
        });
        caso("salida lista el PDF", () -> getJson("api/salida").contains("output/reporte_completo.pdf"));
    }

    private static void concurrencia() {
        caso("8 peticiones a la vez responden todas", () -> {
            @SuppressWarnings("unchecked")
            CompletableFuture<HttpResponse<String>>[] futuros = new CompletableFuture[8];
            for (int i = 0; i < futuros.length; i++) {
                String ruta = i % 2 == 0 ? "api/estado" : "api/grafo";
                futuros[i] = http.sendAsync(peticion(ruta).build(), HttpResponse.BodyHandlers.ofString());
            }
            for (CompletableFuture<HttpResponse<String>> f : futuros) {
                HttpResponse<String> r = f.get();
                if (r.statusCode() != 200 || !json(r.body())) {
                    return false;
                }
            }
            return true;
        });
    }

    private static void modoMasivo() {
        caso("cambiar al dataset masivo", () -> {
            String b = postJson("api/dataset?modo=masivo");
            return bool(b, "masivo") && !bool(b, "etlListo") && "data/masivo".equals(texto(b, "carpeta"));
        });
        caso("despues de cambiar hay que correr el ETL", () -> bool(getJson("api/lista"), "sinEtl"));
        caso("ETL con el dataset masivo", () -> num(postJson("api/etl"), "estudiantes") > SistemaSmartETL.LIMITE_CUADRATICO);
        caso("Bubble se rechaza con miles de registros", () -> getJson("api/ordenar?alg=1&crit=1").contains("O(n^2)"));
        caso("Merge ordena el dataset masivo", () -> num(getJson("api/ordenar?alg=4&crit=2"), "elementos") > 20000);
        caso("lista masiva limitada a 100 filas", () -> cuenta(getJson("api/lista?n=1000"), "\"nombres\":") == 100);
        caso("recorrido masivo limitado a 100 IDs", () -> {
            String b = getJson("api/arbol/recorrido?n=1000");
            return cuenta(b.split("\"ids\"")[1], "\",\"") == 99;
        });
        caso("arbol masivo se dibuja hasta 6 niveles", () -> {
            String b = getJson("api/arbol?niveles=6");
            return bool(b, "cortado") && num(b, "altura") > 6;
        });
        caso("buscar en el dataset masivo", () -> {
            String id = primerValor(getJson("api/lista?n=1"), "id");
            return bool(getJson("api/buscar?id=" + id), "encontrado");
        });
        caso("modo desconocido vuelve al dataset base", () -> !bool(postJson("api/dataset?modo=otro"), "masivo"));
        caso("volver al dataset base", () -> {
            boolean base = !bool(postJson("api/dataset?modo=base"), "masivo");
            return base && num(postJson("api/etl"), "estudiantes") == 12;
        });
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private static void caso(String nombre, Caso caso) {
        boolean paso;
        String detalle = "";
        try {
            paso = caso.probar();
        } catch (Throwable error) {
            paso = false;
            detalle = " (" + error + ")";
        }
        if (paso) {
            correctos++;
        } else {
            fallas.append("\n  - ").append(nombre).append(detalle);
        }
    }

    private static int contarFallas() {
        return cuenta(fallas.toString(), "\n  - ");
    }

    private static HttpRequest.Builder peticion(String ruta) {
        return HttpRequest.newBuilder(URI.create(url + ruta)).timeout(Duration.ofSeconds(120));
    }

    private static HttpResponse<String> get(String ruta) throws Exception {
        return http.send(peticion(ruta).build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static HttpResponse<byte[]> bytes(String ruta) throws Exception {
        return http.send(peticion(ruta).build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    private static HttpResponse<String> metodo(String metodo, String ruta, boolean conCabecera) throws Exception {
        HttpRequest.Builder b = peticion(ruta).method(metodo, HttpRequest.BodyPublishers.noBody());
        if (conCabecera) {
            b.header("X-SmartETL", "1");
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    /** GET que ademas exige respuesta 200 con JSON bien formado. */
    private static String getJson(String ruta) throws Exception {
        return validarJson(get(ruta));
    }

    /** POST con la cabecera X-SmartETL que exige respuesta 200 con JSON bien formado. */
    private static String postJson(String ruta) throws Exception {
        return validarJson(metodo("POST", ruta, true));
    }

    private static String validarJson(HttpResponse<String> r) {
        if (r.statusCode() != 200 || !json(r.body())) {
            throw new AssertionError("HTTP " + r.statusCode() + " o JSON invalido: " + r.body());
        }
        return r.body();
    }

    /** Envia una peticion escrita a mano, para casos que HttpClient no permite (Host ajeno, barra invertida). */
    private static String crudo(String lineaPeticion, String host) throws Exception {
        try (Socket socket = new Socket(InetAddress.getLoopbackAddress(), puerto)) {
            socket.setSoTimeout(10_000);
            OutputStream salida = socket.getOutputStream();
            salida.write((lineaPeticion + "\r\nHost: " + host + "\r\nConnection: close\r\n\r\n")
                    .getBytes(StandardCharsets.ISO_8859_1));
            salida.flush();
            BufferedReader lector = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.ISO_8859_1));
            String primera = lector.readLine();
            return primera == null ? "" : primera;
        }
    }

    private static int estado(String lineaEstado) {
        String[] partes = lineaEstado.split(" ");
        return partes.length > 1 ? Integer.parseInt(partes[1]) : -1;
    }

    private static String tipo(HttpResponse<?> r) {
        return r.headers().firstValue("Content-Type").orElse("");
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    /** Arma "a=1&b=2" codificando cada valor. */
    private static String consulta(String... pares) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 1 < pares.length; i += 2) {
            sb.append(sb.length() == 0 ? "" : "&").append(pares[i]).append('=').append(codificar(pares[i + 1]));
        }
        return sb.toString();
    }

    private static String estudiante(String id, String edad, String promedio) {
        return "api/arbol/insertar?" + consulta("id", id, "nombres", "Ana", "apellidos", "Vera", "edad", edad,
                "carrera", "Software", "semestre", "3", "promedio", promedio);
    }

    private static boolean bool(String json, String campo) {
        Matcher m = Pattern.compile("\"" + campo + "\":(true|false)").matcher(json);
        return m.find() && m.group(1).equals("true");
    }

    private static double num(String json, String campo) {
        Matcher m = Pattern.compile("\"" + campo + "\":(-?\\d+(\\.\\d+)?)").matcher(json);
        if (!m.find()) {
            throw new AssertionError("no hay campo numerico " + campo);
        }
        return Double.parseDouble(m.group(1));
    }

    private static String texto(String json, String campo) {
        Matcher m = Pattern.compile("\"" + campo + "\":\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }

    /** Primer valor de texto de un campo, o el primero de una lista: "ids":["a",... -> a. */
    private static String primerValor(String json, String campo) {
        Matcher m = Pattern.compile("\"" + campo + "\":\\[?\\{?\"?((?:[^\"\\\\]|\\\\.)*)\"").matcher(json);
        if (!m.find()) {
            throw new AssertionError("no hay campo " + campo);
        }
        return m.group(1);
    }

    private static int cuenta(String texto, String buscado) {
        int veces = 0;
        for (int i = texto.indexOf(buscado); i >= 0; i = texto.indexOf(buscado, i + buscado.length())) {
            veces++;
        }
        return veces;
    }

    // ------------------------------------------------------------------
    // Validador minimo de JSON (objetos, listas, textos, numeros, true, false, null)
    // ------------------------------------------------------------------

    private static boolean json(String texto) {
        int[] pos = {0};
        try {
            valor(texto, pos);
            espacios(texto, pos);
            return pos[0] == texto.length();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static void valor(String s, int[] p) {
        espacios(s, p);
        char c = s.charAt(p[0]);
        if (c == '{') {
            p[0]++;
            espacios(s, p);
            if (s.charAt(p[0]) == '}') {
                p[0]++;
                return;
            }
            while (true) {
                espacios(s, p);
                cadenaJson(s, p);
                espacios(s, p);
                esperar(s, p, ':');
                valor(s, p);
                espacios(s, p);
                if (s.charAt(p[0]) == ',') {
                    p[0]++;
                } else {
                    esperar(s, p, '}');
                    return;
                }
            }
        } else if (c == '[') {
            p[0]++;
            espacios(s, p);
            if (s.charAt(p[0]) == ']') {
                p[0]++;
                return;
            }
            while (true) {
                valor(s, p);
                espacios(s, p);
                if (s.charAt(p[0]) == ',') {
                    p[0]++;
                } else {
                    esperar(s, p, ']');
                    return;
                }
            }
        } else if (c == '"') {
            cadenaJson(s, p);
        } else if (s.startsWith("true", p[0]) || s.startsWith("null", p[0])) {
            p[0] += 4;
        } else if (s.startsWith("false", p[0])) {
            p[0] += 5;
        } else {
            Matcher m = Pattern.compile("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?").matcher(s).region(p[0], s.length());
            if (!m.lookingAt()) {
                throw new IllegalStateException("valor invalido en " + p[0]);
            }
            p[0] = m.end();
        }
    }

    private static void cadenaJson(String s, int[] p) {
        esperar(s, p, '"');
        while (s.charAt(p[0]) != '"') {
            char c = s.charAt(p[0]);
            if (c < 0x20) {
                throw new IllegalStateException("control sin escapar");
            }
            p[0] += c == '\\' ? 2 : 1;
        }
        p[0]++;
    }

    private static void esperar(String s, int[] p, char c) {
        if (s.charAt(p[0]) != c) {
            throw new IllegalStateException("se esperaba " + c + " en " + p[0]);
        }
        p[0]++;
    }

    private static void espacios(String s, int[] p) {
        while (p[0] < s.length() && Character.isWhitespace(s.charAt(p[0]))) {
            p[0]++;
        }
    }
}
