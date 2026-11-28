import algoritmos.BFS;
import algoritmos.ConstructorEstructuras;
import estructuras.ArbolBST;
import estructuras.Grafo;
import etl.Extract;
import etl.Transform;
import ia.AnalizadorIA;
import ia.Diagrama;
import ia.GeneradorDocumentacion;
import ia.GeneradorFlujograma;
import ia.GeneradorPrompt;
import ia.Json;
import model.Estudiante;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Capa de IA en modo local: flujogramas dinamicos, prompts sin datos personales y evidencias. */
public class IATest {
    public static void main(String[] args) throws Exception {
        AnalizadorIA.usarSoloModoLocal(true);

        Transform t = new Transform();
        t.estudiantes(Extract.leerCSV("data/estudiantes.csv"));
        t.asignaturas(Extract.leerCSV("data/asignaturas.csv"));
        t.matriculas(Extract.leerCSV("data/matriculas.csv"));
        t.prerequisitos(Extract.leerCSV("data/prerrequisitos.csv"));
        ArbolBST<String, Estudiante> arbol = ConstructorEstructuras.construirBST(t.getEstudiantes());
        Grafo<String> grafo = ConstructorEstructuras.construirGrafo(t.getAsignaturas(), t.getPrerequisitos());

        Diagrama bfs = GeneradorFlujograma.bfs(BFS.recorrer(grafo, "IS101"));
        comprobar(bfs.esDinamico() && bfs.getMermaid().contains("cola=[IS102]"), "BFS dibuja la cola real");
        comprobar(GeneradorFlujograma.etl(t).getMermaid().contains("8 errores"), "ETL con conteos reales");
        comprobar(GeneradorFlujograma.bst(arbol, "0000000003").getMermaid().contains("class n_0000000003 camino"),
                "BST resalta el camino");

        String promptArbol = GeneradorPrompt.explicarArbol(arbol);
        String promptGrafo = GeneradorPrompt.explicarGrafo(grafo, null);
        String promptErrores = GeneradorPrompt.analizarErrores(t);
        String promptFlujo = GeneradorPrompt.flujogramaDesdeTraza("BFS", BFS.recorrer(grafo, "IS101").getTraza());
        String[] prompts = {promptArbol, promptGrafo, promptErrores, promptFlujo};
        comprobarPrompts(prompts);

        // Cada prompt habla de la estructura concreta de esta ejecucion
        String raiz = String.format("E%02d", arbol.clavesInOrden().posicionDe(arbol.getRaiz().getClave()) + 1);
        comprobar(promptArbol.contains("Nodos: " + arbol.contarNodos())
                && promptArbol.contains("la raiz es el nivel 1): " + arbol.altura())
                && promptArbol.contains("Raiz: " + raiz) && promptArbol.contains(raiz + " -> "),
                "prompt del arbol con su raiz, altura y nodos reales");
        comprobar(promptGrafo.contains("IS101 -> [IS102]") && promptGrafo.contains("ED201 -> [BD201, AL301, SO301]")
                && promptGrafo.contains("Ciclo detectado por DFS: ninguno")
                && promptGrafo.contains("no llega ninguna arista: IS101, MD101"), "prompt del grafo con su adyacencia real");
        comprobar(promptErrores.contains("Total de errores: 8") && promptErrores.contains("DUPLICADO: 1")
                && promptErrores.contains("Porcentaje descartado: 18.6 %"), "prompt de errores con conteos reales");
        comprobar(promptFlujo.contains("1. Encolar IS101") && promptFlujo.contains("Cola vacia: fin del recorrido")
                && promptFlujo.contains("```mermaid"), "prompt del flujograma con la traza real");

        comprobar(AnalizadorIA.explicarGrafo(grafo, null).texto.contains("ED201"), "explicacion menciona el grafo real");

        Path doc = GeneradorDocumentacion.generar(t, arbol, grafo, "IS101");
        comprobar(Files.readString(doc, StandardCharsets.UTF_8).contains("```mermaid"), "documentacion con mermaid");
        String[] esperados = {"etl", "cola", "pila", "lista", "bst", "bfs", "dfs", "grafo"};
        for (String nombre : esperados) {
            Path archivo = Path.of("output/diagramas", nombre + ".md");
            comprobar(Files.exists(archivo) && Files.readString(archivo).contains("```mermaid"), "diagrama " + nombre);
        }
        comprobar(Files.exists(Path.of("output/ia/explicacion_arbol.md")), "evidencia de prompt guardada");

        String json = "{\"content\":[{\"type\":\"text\",\"text\":\"Hola \\\"mundo\\\"\\nlinea\"}]}";
        comprobar(Json.extraerTextos(json).equals("Hola \"mundo\"\nlinea"), "lectura de respuesta JSON");

        System.out.println("OK: IA genera 8 diagramas Mermaid, explicaciones y evidencias");
    }

    /** Secciones fijas y ningun dato personal del CSV (IDs, nombres, apellidos ni promedios). */
    private static void comprobarPrompts(String[] prompts) throws Exception {
        String[] secciones = {"## ROL", "## CONTEXTO", "## DATOS", "## TAREA", "## RESTRICCIONES",
            "## FORMATO DE SALIDA", "## EJEMPLO DE RESPUESTA"};
        for (String prompt : prompts) {
            int anterior = -1;
            for (String seccion : secciones) {
                int posicion = prompt.indexOf(seccion);
                comprobar(posicion > anterior, "prompt con la seccion " + seccion + " en orden");
                anterior = posicion;
            }
        }
        comprobar(prompts[0].contains("definiciones genericas") && prompts[0].contains("1. Forma:"),
                "prompt con restricciones y formato definido");

        java.util.List<String> lineas = Files.readAllLines(Path.of("data/estudiantes.csv"), StandardCharsets.UTF_8);
        for (String linea : lineas.subList(1, lineas.size())) {
            String[] c = linea.split(",", -1);
            String[] sensibles = {c[0], c[1], c[2], c[6]};
            for (String dato : sensibles) {
                if (dato.isBlank()) {
                    continue;
                }
                java.util.regex.Pattern patron = java.util.regex.Pattern.compile(
                        "(?<![\\w.])" + java.util.regex.Pattern.quote(dato) + "(?![\\w.])");
                for (String prompt : prompts) {
                    comprobar(!patron.matcher(prompt).find(), "prompt sin el dato personal " + dato);
                }
            }
        }
    }

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
