# SmartETL-DS Web (datos del proyecto)

Versión web del sistema Java: mismo caso académico (estudiantes, asignaturas, matrículas y prerrequisitos), mismas reglas de validación de `Transform.java` y mismas estructuras propias (Lista, Cola, Pila, BST, Grafo).

## Cómo abrirla
- Doble clic en `index.html`, o `python -m http.server 8000` dentro de esta carpeta y abrir http://localhost:8000
- GitHub Pages: el workflow `.github/workflows/pages.yml` publica `web/estatica/` en cada push a `main`.

## Datos
- **Base:** copia de `data/*.csv` (17 estudiantes; resultado esperado 43 procesados, 35 válidos y 8 errores).
- **Masivo:** se genera en el navegador (10.000 a 80.000 estudiantes, ficticios), como `GeneradorDataset.java`.
- **Tus CSV:** botón "cargar tus CSV" en la pestaña Datos (selecciona los 4 archivos a la vez).

## Carpetas
| Archivo | Contenido |
|---|---|
| `index.html`, `css/style.css` | Interfaz (Datos, ETL, Estructuras, Grafo, IA), tema claro y oscuro |
| `data/base.js` | CSV base del proyecto |
| `js/estructuras.js` | Lista, Cola, Pila y BST (con recorridos iterativos) |
| `js/generador.js` | Carga del base y generador masivo |
| `js/etl.js` | Extract, Transform, Load y descargas |
| `js/algoritmos.js` | Burbuja, inserción, selección, mezcla, búsquedas, BST |
| `js/grafo.js` | Malla curricular, BFS/DFS, ruta, orden topológico, ciclos |
| `js/ia.js` | IA local, diagramas Mermaid y prompt |
| `js/main.js` | Arranque y eventos |

El orden de los `<script>` importa: comparten variables globales. Los diagramas Mermaid se dibujan con conexión a internet; sin ella se muestra el código.
