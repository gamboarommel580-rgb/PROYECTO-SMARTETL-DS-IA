package app;

import algoritmos.ComparacionAlgoritmos;
import estructuras.ArbolBST;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import etl.Transform;
import model.Estudiante;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Reporte tecnico con los resultados de todas las estructuras (opcion 32). */
public class ReporteTecnico {

    public static Path generar(SistemaSmartETL sistema) throws IOException {
        Transform t = sistema.getTransformacion();
        ArbolBST<String, Estudiante> arbol = sistema.getArbol();
        Grafo<String> grafo = sistema.getGrafo();
        ListaEnlazada<String> ciclo = sistema.detectarCiclo();

        StringBuilder r = new StringBuilder();
        r.append("# Reporte tecnico - SmartETL-DS + IA\n\n");
        r.append("Generado: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .append("\n\n");

        r.append("## 1. Proceso ETL\n\n```text\n").append(t.resumen()).append("```\n\n");

        r.append("## 2. Arbol BST (indice por ID)\n\n");
        r.append("| Metrica | Valor |\n|---|---|\n");
        r.append("| Nodos | ").append(arbol.contarNodos()).append(" |\n");
        r.append("| Hojas | ").append(arbol.contarHojas()).append(" |\n");
        r.append("| Altura | ").append(arbol.altura()).append(" |\n");
        r.append("| Altura minima posible | ").append(arbol.alturaMinimaPosible()).append(" |\n");
        r.append("| Raiz | ").append(arbol.estaVacio() ? "-" : arbol.getRaiz().getClave()).append(" |\n\n");
        ListaEnlazada<String> claves = arbol.clavesInOrden();
        r.append("Primeras claves en InOrden: ");
        int k = 0;
        for (estructuras.Nodo<String> n = claves.getCabeza(); n != null && k < 20; n = n.siguiente, k++) {
            r.append(k == 0 ? "" : ", ").append(n.dato);
        }
        r.append(claves.tamanio() > 20 ? " ... (" + claves.tamanio() + " en total)" : "").append("\n\n");

        r.append("## 3. Grafo de prerrequisitos\n\n");
        r.append(grafo.cantidadVertices()).append(" vertices y ").append(grafo.cantidadAristas()).append(" aristas.\n\n");
        r.append("```text\n").append(grafo.conexiones()).append("```\n\n");
        r.append("Ciclos: ").append(ciclo.estaVacia() ? "ninguno" : SistemaSmartETL.unir(ciclo, " -> ")).append("\n\n");

        r.append("## 4. Busqueda y ordenamiento\n\n```text\n").append(ComparacionAlgoritmos.ejecutar()).append("```\n");

        Path archivo = Path.of("output", "reporte_tecnico.md");
        Files.createDirectories(archivo.getParent());
        Files.writeString(archivo, r.toString(), StandardCharsets.UTF_8);
        return archivo;
    }
}
