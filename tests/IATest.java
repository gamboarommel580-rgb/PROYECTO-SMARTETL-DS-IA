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
        comprobar(promptArbol.contains("E01") && !promptArbol.contains("0000000001")
                && !promptArbol.contains("Alumno"), "prompt sin IDs ni nombres");
        comprobar(GeneradorPrompt.analizarErrores(t).contains("DUPLICADO: 1"), "prompt de errores agregado");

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

    private static void comprobar(boolean condicion, String caso) {
        if (!condicion) {
            throw new AssertionError(caso);
        }
    }
}
