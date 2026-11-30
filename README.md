# SmartETL-DS + IA

Sistema en Java que procesa los datos de un caso académico (estudiantes, asignaturas, matrículas y prerrequisitos) con un ETL hecho sobre estructuras de datos propias: listas, cola, pila, árbol BST y grafo. Encima de eso tiene una capa de IA que genera los flujogramas de cada proceso a partir de lo que pasó en la ejecución y explica el árbol, el grafo y los errores encontrados.

Universidad Técnica de Ambato, FISEI. Estructuras de Datos, Ingeniería de Software, tercer semestre. Docente: José Caiza. Período 2026.

## Qué hace el sistema

Los cuatro archivos de `data/` traen datos con errores a propósito: IDs duplicados o mal formados, edades y promedios fuera de rango, campos vacíos y matrículas que apuntan a estudiantes o materias que no existen.

1. **Extract** lee cada CSV en UTF-8 y encola cada fila. Usamos una cola para que Transform procese los registros en el mismo orden en que llegan.
2. **Transform** desencola cada registro y lo valida. Si está bien, va a una lista enlazada; si no, se apila un `ErrorETL` con el motivo.
3. **Load** escribe en `output/` los CSV limpios, `errores_etl.txt` y `reporte_etl.txt`.
4. Con los estudiantes válidos se arma un **árbol BST** indexado por ID, y se compara su búsqueda con la secuencial y la binaria.
5. Con las asignaturas y prerrequisitos se arma un **grafo dirigido** (la malla curricular). Sobre él corren **BFS** con nuestra cola y **DFS** con nuestra pila, se buscan rutas y se detectan dependencias circulares.
6. La **capa de IA** genera los 7 flujogramas en Mermaid (ETL, cola, pila, lista, BST, BFS y DFS) más el dibujo del grafo, y redacta explicaciones del estado real de cada estructura.

Con el dataset incluido el resultado es: 43 registros procesados, 35 válidos (12 estudiantes, 8 asignaturas, 7 matrículas y 8 prerrequisitos) y 8 errores.

## Datos de prueba: base y masivo

El sistema trae dos conjuntos de datos y se cambia entre ellos con la opción 35 del menú o con el selector de la pestaña ETL.

- **Base** (`data/`): 17 estudiantes, con un error de cada tipo puesto a propósito. Es el que conviene para explicar cada validación en la defensa.
- **Masivo** (`data/masivo/`): 80 000 estudiantes y unas 160 000 matrículas, con cerca de un 3 % de filas erróneas. Se genera la primera vez que se elige y no se sube al repositorio. También se puede generar con otra cantidad: `java -cp bin herramientas.GeneradorDataset 50000`.

El dataset masivo es ficticio. Los nombres salen de combinar listas de nombres y apellidos comunes en Ecuador, y las cédulas cumplen el formato real (provincia, tercer dígito y dígito verificador por módulo 10), pero se generan al azar. Decidimos no descargar listas de personas reales de otras páginas: serían datos personales de gente que no dio su consentimiento, la guía pide evitarlos, y para probar el rendimiento lo que importa es la cantidad, no que las personas existan.

Con 80 000 estudiantes, el ETL completo (que también valida unas 160 000 matrículas y escribe los archivos) tarda unos 2 a 3 segundos.

## Integrantes y responsabilidades

| Integrante | GitHub | Módulo |
|---|---|---|
| Kerly | @kerlyespinoza298-dev | Extract y cola |
| Esteban | @Esteban-EVIL | Listas, modelo y Transform |
| Gabriel | @Gabriel143445 | Pila, errores, Load y dataset |
| Sebastián | @sr632252-crypto | Arquitectura, BST, búsqueda y ordenamiento |
| Rommel | @gamboarommel580-rgb | Grafo, BFS/DFS, IA, interfaz e integración |

Todos participamos en pruebas, documentación y defensa. Cada uno debe poder explicar cualquier parte del sistema, no solo la suya.

## Cómo ejecutarlo

Se necesita JDK 17 o superior. Todo se ejecuta desde la carpeta raíz del proyecto.

En PowerShell (Windows):

```powershell
Get-ChildItem -Recurse src, tests -Filter *.java | Resolve-Path -Relative | ForEach-Object { $_ -replace '\\','/' } | Set-Content -Encoding ascii sources.txt
javac -encoding UTF-8 -d bin "@sources.txt"

java -cp bin Main          # menu de consola (opciones 0 a 37)
java -cp bin Main --gui    # interfaz grafica
java -cp bin PruebasTodas  # todas las pruebas
```

En Linux o macOS:

```bash
find src tests -name "*.java" > sources.txt
javac -encoding UTF-8 -d bin @sources.txt
java -cp bin Main
```

`bin/`, `output/` y `sources.txt` se generan al compilar y ejecutar, por eso están en `.gitignore`.

### Interfaz gráfica

La ventana tiene cinco pestañas: ETL (tablas de válidos y de la pila de errores), búsqueda y ordenamiento, el árbol BST dibujado (resalta el camino de cada búsqueda), la malla curricular con el recorrido BFS o DFS animado paso a paso, y la IA. Está hecha con Swing, que viene incluido en Java, así que no necesita librerías externas.

### Interfaz web

`java -cp bin Main --web` abre el navegador en `http://localhost:8080`. Es un servidor del propio JDK (`com.sun.net.httpserver`, solo escucha en tu equipo) que responde con los datos que calcula el código Java de siempre: el mismo ETL, BST, grafo, BFS/DFS e IA. Trae las mismas pestañas que la ventana (ETL, búsqueda y orden, árbol, grafo con animación paso a paso, IA y flujogramas) y una más, Reporte PDF. También se abre desde el menú de consola (opción 36).

El PDF se genera siempre en `output/reporte_completo.pdf`, dentro del proyecto, y se reemplaza cada vez. Lleva el resumen del ETL, los errores, el árbol, el grafo, BFS y DFS, la comparación de algoritmos, los flujogramas y las explicaciones de la IA. Desde la consola es la opción 37.

La versión de `web/estatica/` es otra, solo JavaScript (sin servidor Java), pensada para publicarse en GitHub Pages con el workflow `pages.yml`. Ver `web/estatica/README.md`.

### IA con API

Sin configurar nada, la IA funciona en modo local: las explicaciones se calculan con la estructura real (altura del árbol, asignatura más crítica, porcentaje de errores, etc.). Para usar un modelo generativo se copia `.env.example` como `.env` en la raíz y se elige uno de los dos proveedores.

**Anthropic** (el de siempre, se usa si no hay `IA_PROVEEDOR`):

```
ANTHROPIC_API_KEY=su_clave
```

**Cualquier API compatible con `chat/completions` de OpenAI**, como Groq, OpenRouter o Mistral:

```
IA_PROVEEDOR=openai
IA_URL=https://api.groq.com/openai/v1
IA_MODELO=llama-3.3-70b-versatile
IA_CLAVE=su_clave
```

`IA_URL` puede ser la base (`.../v1`) o la ruta completa (`.../v1/chat/completions`). Para OpenRouter es `https://openrouter.ai/api/v1` y para Mistral `https://api.mistral.ai/v1`; el modelo se copia tal como lo muestra cada proveedor. Si falta alguna de las tres variables, el programa no cae en Anthropic: queda en modo local y dice cuál falta.

La consola, la ventana, la web y el PDF muestran qué proveedor y qué modelo se están usando (por ejemplo `OpenAI compatible (api.groq.com) · llama-3.3-70b-versatile`). El archivo `.env` está en `.gitignore` y nunca se sube. Si no hay internet o la clave es rechazada, el programa vuelve solo al modo local, así la demostración no depende de la conexión. Cada consulta queda guardada en `output/ia/` con el prompt, la respuesta y el proveedor, nunca con la clave.

## Estructura del proyecto

```
src/
  model/        Estudiante, Asignatura, Matricula, Prerequisito, ErrorETL, ConteoError, Csv
  estructuras/  Nodo, ListaEnlazada, ListaSecuencial, Cola, Pila, NodoArbol, ArbolBST, Vertice, Grafo
  etl/          Extract, Transform, Load
  algoritmos/   Busqueda, ResultadoBusqueda, Ordenamiento, CriteriosOrden, BFS, DFS, ResultadoRecorrido,
                ConstructorEstructuras, ComparacionAlgoritmos
  ia/           GeneradorFlujograma, Diagrama, Mermaid, GeneradorPrompt, AnalizadorIA, Json,
                GeneradorDocumentacion, VisorDiagramas, RenderMermaid (dibuja los flujogramas sin internet)
  herramientas/ GeneradorDataset (dataset masivo ficticio)
  app/          SistemaSmartETL (operaciones del menu y de la interfaz), ReporteTecnico, ReportePdf, PdfBasico, DiagramasProyecto
  gui/          VentanaPrincipal, PanelArbol, PanelGrafo, Tema
  web/          ServidorWeb, JsonSalida (interfaz web local sobre el codigo Java)
  Main.java     menu de consola
web/            interfaz web (HTML, CSS y JS) y web/estatica/ con la version solo JavaScript
data/           CSV de entrada y data/pruebas/ con un grafo que tiene un ciclo
docs/           arquitectura, informe y guia para la defensa
tests/          pruebas sin librerias externas
```

## Pruebas

`java -cp bin PruebasTodas` ejecuta las diez pruebas: ETL completo, casos borde del ETL y de la lista, BST (los tres casos de eliminación y el árbol degenerado), ordenamientos y búsqueda binaria, grafo (BFS, DFS, ruta, ciclo y casos borde), la capa de IA (que los 8 diagramas existan, que cada prompt tenga rol, contexto, restricciones, formato y ejemplo, y que no lleve IDs ni nombres), los proveedores de IA (`ProveedorIATest`, que lee la configuración como el texto de un `.env` y usa un servidor falso compatible con OpenAI en `127.0.0.1`, así que no necesita internet ni claves reales) y una prueba con 50 000 estudiantes ficticios que debe terminar en menos de 15 segundos. Después, `WebPdfTest` genera el PDF y hace una prueba rápida del servidor web, y `WebApiTest` levanta el servidor en un puerto libre y corre 168 casos con `HttpClient` del JDK: cada endpoint, parámetros vacíos o inválidos, IDs inexistentes, inserción y eliminación, el dataset masivo, POST sin la cabecera `X-SmartETL`, rutas que intentan salir de `web/` y el PDF. Todo tarda unos 30 segundos. También corren solas en GitHub Actions con cada push y Pull Request.

## Reglas que seguimos

- Cola, pila, listas, árbol y grafo son nuestros. No usamos `Stack`, `Queue`, `LinkedList`, `HashMap` ni `HashSet` de Java en el núcleo; para marcar visitados en BFS y DFS cada vértice guarda su propia marca.
- A la IA no se envían IDs, nombres, edades ni promedios. En el árbol los IDs van como alias (E01, E02...); del grafo se envían códigos de asignatura y de los errores solo los conteos.
- Las claves de API van en `.env`, fuera del repositorio.

## Flujo de trabajo en GitHub

1. Issue antes de empezar cada tarea.
2. Rama desde `dev` con el nombre `feature/<tarea>`.
3. Commits con `feat:`, `fix:`, `docs:`, `refactor:`, `test:` o `chore:`.
4. Pull Request hacia `dev` con `Closes #N`.
5. `main` recibe la versión estable desde `dev` al cierre de cada hito.

## Avance por hitos

| Hito | Fecha | Alcance | Estado |
|---|---|---|---|
| 1 | 01 oct. | Extract, lista y arquitectura | Completado |
| 2 | 16 oct. | Cola, Transform y pila de errores | Completado |
| 3 | 30 oct. | Load, búsqueda y ordenamiento | Completado |
| 4A | 13 nov. | Árbol BST y recorridos | Completado |
| 4B | 25 nov. | Grafo, BFS, DFS, rutas y ciclos | Completado |
| 5 | 30 nov. | IA y flujogramas automáticos | Completado |
| Final | 04 dic. | Integración, interfaz y defensa | En revisión |

## Uso de Inteligencia Artificial

La capa de IA del programa (`GeneradorPrompt`, `GeneradorFlujograma` y `AnalizadorIA`) genera los flujogramas, las explicaciones del árbol y del grafo y el análisis de errores, a partir de los datos reales de cada ejecución. Las evidencias de prompts y respuestas están en `docs/evidencias_ia/`.

Durante el desarrollo usamos un asistente de IA como apoyo: para revisar código y encontrar errores, proponer casos de prueba, y como ayuda en partes como la interfaz web y el reporte PDF. El diseño del sistema, la elección de las estructuras, la división del trabajo y la integración fueron decisiones del grupo. Todo lo propuesto por la IA lo revisamos, lo probamos con `PruebasTodas` y lo ajustamos antes de integrarlo. Cada integrante puede explicar las estructuras y algoritmos del proyecto (Lista, Pila, Cola, BST, Grafo, BFS, DFS, búsquedas y ordenamientos).
