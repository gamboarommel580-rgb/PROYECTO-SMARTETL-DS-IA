# Informe técnico: SmartETL-DS + IA

Estructuras de Datos, Ingeniería de Software, tercer semestre. Universidad Técnica de Ambato, FISEI. 2026.

Integrantes: Kerly, Esteban, Gabriel, Sebastián y Rommel.

## 1. Problema

Una institución recibe los datos de estudiantes, asignaturas, matrículas y prerrequisitos en cuatro archivos CSV. Esos archivos llegan con problemas: registros duplicados, IDs mal escritos, edades o promedios imposibles, campos vacíos y matrículas que apuntan a estudiantes o materias que no existen.

El objetivo fue construir en Java un sistema que limpie esos datos con un proceso ETL y que luego permita consultarlos: buscar estudiantes rápido, ordenarlos, y responder preguntas sobre la malla curricular, como qué se necesita antes de una materia o qué materias se traban si se reprueba otra.

## 2. Arquitectura

```mermaid
flowchart TD
    A[CSV de entrada] --> B[EXTRACT]
    B --> C[Cola de registros]
    C --> D[TRANSFORM]
    D -->|valido| E[Listas enlazadas]
    D -->|invalido| F[Pila de errores]
    E --> G[LOAD: CSV limpios y reportes]
    F --> G
    E --> H[Busqueda y ordenamiento]
    E --> I[Arbol BST por ID]
    E --> J[Grafo de prerrequisitos]
    J --> K[BFS con la cola / DFS con la pila]
    I --> L[Capa de IA]
    K --> L
    L --> M[Flujogramas y explicaciones]
```

El código está separado por paquetes: `model` (datos del dominio), `estructuras` (nuestras estructuras), `etl`, `algoritmos`, `ia`, `app` y `gui`. La clase `SistemaSmartETL` del paquete `app` concentra todas las operaciones; el menú de consola y la interfaz gráfica solo leen datos y muestran resultados. Así la lógica está en un solo lugar y las dos interfaces se comportan igual.

## 3. Decisiones de diseño

**Cola en Extract.** Los registros se procesan en el orden en que aparecen en el archivo (FIFO). La cola guarda referencias al `frente` y al `fin`, así que encolar y desencolar son O(1). Al desencolar el último elemento también se pone `fin` en `null`; si no, quedaría apuntando a un nodo que ya salió.

**Lista enlazada para los válidos.** No se sabe de antemano cuántos registros serán válidos, y la lista crece nodo por nodo. Primero insertar al final recorría toda la lista (O(n)), lo que volvía la carga O(n²). Agregamos un puntero al último nodo y ahora es O(1). La lista también se reutiliza como lista de adyacencia del grafo.

**Pila para los errores.** El último error detectado queda en la cima. Como una pila solo da acceso a la cima, `Load` desapila cada error a una pila auxiliar mientras lo escribe y al final los regresa, para no perder ninguno.

**Lista secuencial para ordenar.** Los ordenamientos acceden por índice todo el tiempo. En la lista enlazada `obtener(i)` es O(n), así que Bubble Sort pasaba de O(n²) a O(n³): con 2 000 registros tardaba unos 46 segundos. Pasando los datos a la lista secuencial (un arreglo), Bubble Sort ordena 5 000 registros en unos 260 ms.

**Sin colecciones de Java en el núcleo.** La primera versión usaba `HashSet` para los duplicados y para los visitados de BFS/DFS, y `HashMap` para las estadísticas. Los reemplazamos: los duplicados se buscan en una lista propia, cada `Vertice` guarda su marca de visitado y las estadísticas son una lista de `ConteoError`.

**Árboles BST como índices dentro de Transform.** Para detectar duplicados y validar que una matrícula apunte a un estudiante existente, primero buscábamos en una lista. Funcionaba con el dataset base, pero cuando probamos con 20 000 estudiantes Transform tardaba casi 3 segundos, y como cada registro recorría la lista, el tiempo crecía al cuadrado (con 80 000 serían unos 45 segundos). Lo cambiamos por nuestro propio `ArbolBST`: buscar pasa de O(n) a O(log n) mientras los IDs lleguen desordenados, y la validación de los 80 000 estudiantes baja a menos de un segundo. El ETL completo, que además valida unas 160 000 matrículas y escribe los archivos, tarda unos 2,5 segundos.

**Merge Sort para muchos datos.** Bubble, Insertion y Selection Sort son O(n²). Con 80 000 registros harían miles de millones de comparaciones, así que agregamos Merge Sort, que es O(n log n): ordena los 80 000 en unos 150 ms. El menú no deja usar los tres primeros con más de 20 000 registros y sugiere Merge Sort.

**Clave del BST como texto.** En la primera versión la clave era `Integer.parseInt(id)`. Una cédula de 10 dígitos que empieza con 22, 23 o 24 no cabe en un `int` y el programa fallaba. Ahora la clave es el ID como `String`. Como todos los IDs tienen 10 dígitos, comparar los textos da el mismo orden que comparar los números.

**Bug de duplicados.** Antes el ID se registraba al inicio de la validación. Si la primera aparición de un ID era inválida (por ejemplo, edad 15), la segunda aparición correcta se rechazaba como duplicada. Ahora el ID se registra solo cuando el registro pasó todas las validaciones. Hay una prueba para ese caso en `ETLCasosBordeTest`.

## 4. Árbol BST

Cada estudiante válido se inserta con su ID como clave. Insertar, buscar y eliminar son iterativos. Eliminar lleva el nodo y su padre, y contempla los tres casos:

1. El nodo es hoja: se quita.
2. Tiene un solo hijo: el hijo ocupa su lugar.
3. Tiene dos hijos: se copia el sucesor inorden (el menor del subárbol derecho) y luego se elimina ese sucesor.

Los tres recorridos usan nuestra pila. InOrden apila mientras baja a la izquierda; PreOrden apila primero el hijo derecho para que salga después del izquierdo; PostOrden usa dos pilas, una que arma el orden raíz-derecho-izquierdo y otra que lo invierte. La altura (en niveles: un árbol con solo la raíz tiene altura 1) y las hojas se calculan por niveles con nuestra cola.

Al principio pre y postorden eran recursivos. Funcionaban con el dataset, pero con un árbol degenerado de 50 000 nodos Java lanzaba `StackOverflowError`, porque cada llamada pendiente ocupa espacio en la pila de llamadas. Al hacerlos iterativos con nuestra pila el problema desapareció; hay una prueba para eso en `ArbolBSTTest`.

Con el dataset, el árbol tiene 12 nodos y altura 4, que es la mínima posible para 12 nodos. Los estudiantes llegan con los IDs mezclados a propósito. Si llegaran ordenados, cada nodo tendría un solo hijo y el árbol se volvería una lista.

## 5. Grafo, BFS y DFS

Cada asignatura es un vértice y cada prerrequisito una arista dirigida: `A -> B` significa que A es prerrequisito de B. El grafo guarda una lista de vértices y cada vértice su lista de adyacencia, las dos con nuestra `ListaEnlazada`.

**BFS** usa nuestra cola. Marca cada vértice al encolarlo, para no encolarlo dos veces, y guarda quién lo descubrió (`padre`). Con eso se reconstruye la ruta más corta entre dos asignaturas: se sigue la cadena de padres desde el destino y se apila para invertirla.

**DFS** usa nuestra pila. Marca el vértice al desapilarlo y descarta los que ya estaban visitados. Los vecinos pasan por una pila auxiliar para quedar en orden inverso, así el primero de la lista de adyacencia es el primero en visitarse.

**Ciclos.** Se detectan con DFS de tres colores: blanco (sin visitar), gris (en el camino actual) y negro (terminado). Si desde un vértice gris se llega a otro gris, hay una arista hacia atrás y por lo tanto un ciclo. La primera versión era recursiva y una revisión mostró que con una cadena de 20 000 vértices desbordaba la pila de llamadas; ahora es iterativa con nuestra pila, donde cada elemento guarda el vértice y el próximo vecino por revisar.

Construir el grafo cuesta O(A · V), porque cada arista busca sus dos vértices en la lista. Para una malla de decenas de asignaturas no importa; con miles de vértices convendría un índice. El grafo real no tiene ciclos; `data/pruebas/prerrequisitos_con_ciclo.csv` agrega IS102 → ED201 → AL301 → IS102 para demostrarlo.

Desde IS101, BFS visita IS101, IS102, ED201, BD201, AL301, SO301, IS401 (por niveles) y DFS visita IS101, IS102, ED201, BD201, IS401, AL301, SO301 (baja por BD201 hasta IS401 antes de volver).

## 6. Búsqueda y ordenamiento

Se implementaron cuatro ordenamientos sobre la lista secuencial (Bubble Sort con corte temprano, Insertion Sort, Selection Sort y Merge Sort), con cuatro criterios: ID, apellido y promedio para los estudiantes, y código para las asignaturas. Bubble, Insertion y Merge Sort son estables (dos estudiantes con el mismo valor conservan su orden); Selection Sort no lo es. Para la búsqueda: secuencial en la lista enlazada, binaria en la lista ordenada y por clave en el BST.

Resultados con datos aleatorios (semilla 42). Los tiempos son de nuestra máquina y pueden variar; las comparaciones no cambian.

| n | Bubble Sort | Insertion Sort | Selection Sort |
|---|---|---|---|
| 100 | 4 895 comparaciones, 3,9 ms | 2 702 comparaciones, 0,5 ms | 4 950 comparaciones, 0,5 ms |
| 1 000 | 498 597 comparaciones, 25 ms | 242 376 comparaciones, 11 ms | 499 500 comparaciones, 12 ms |
| 5 000 | 12 492 940 comparaciones, 266 ms | 6 270 464 comparaciones, 50 ms | 12 497 500 comparaciones, 85 ms |

Con más datos solo medimos Merge Sort: unos 20 000 registros se ordenan en decenas de milisegundos y 80 000 en unos 150 ms, con alrededor de 1,2 millones de comparaciones (n·log₂n ≈ 1,3 millones).

Insertion Sort hace la mitad de comparaciones que los otros dos con datos aleatorios. Selection Sort hace casi las mismas comparaciones que Bubble Sort, pero muy pocos intercambios (4 992 frente a más de 6 millones con 5 000 registros), por eso es más rápido.

Promedio de comparaciones para encontrar un ID:

| n | Secuencial | Binaria | BST (orden de llegada) | BST degenerado |
|---|---|---|---|---|
| 100 | 50,5 | 5,8 | 6,5 (altura 11) | 50,5 (altura 100) |
| 1 000 | 500,5 | 9,0 | 10,9 (altura 24) | 500,5 (altura 1 000) |
| 5 000 | 2 500,5 | 11,4 | 14,2 (altura 28) | 2 500,5 (altura 5 000) |

El BST con los datos en el orden en que llegan se acerca a la búsqueda binaria. Cuando los IDs se insertan ya ordenados, el árbol degenera y cuesta lo mismo que la búsqueda secuencial. Un árbol AVL evitaría eso rebalanceando, pero no era parte del alcance.

## 7. Capa de IA

La IA va después de los algoritmos y no los reemplaza. El programa registra lo que pasa (la traza de BFS y DFS con el contenido de la cola o la pila en cada paso, los nodos reales del árbol, los conteos del ETL) y a partir de eso:

- `GeneradorFlujograma` arma los 7 flujogramas mínimos en Mermaid más el dibujo del grafo. Los de ETL, BST, BFS, DFS y el grafo son dinámicos: cambian con los datos de cada ejecución.
- `GeneradorPrompt` arma los prompts con el estado real de cada estructura. En el árbol, los IDs se reemplazan por alias (E01, E02...) que respetan su orden, así la IA ve la forma del árbol sin recibir ningún identificador. Del grafo se envían códigos de asignatura y de los errores solo los conteos.
- `AnalizadorIA` envía el prompt a la API de Anthropic si hay una clave en `.env`, o a una API compatible con `chat/completions` de OpenAI (Groq, OpenRouter, Mistral) si se configura `IA_PROVEEDOR=openai` con `IA_URL`, `IA_MODELO` e `IA_CLAVE`. Si no hay clave o no hay internet, genera la explicación en modo local con los mismos datos. Cada consulta se guarda en `output/ia/` como evidencia.

Los diagramas se validaron con el parser de Mermaid y se pueden ver en GitHub, en VS Code (Ctrl+Shift+V) o en el navegador desde la interfaz.

## 8. Prueba con datos masivos

Para ver el sistema con un volumen parecido al de una universidad, `GeneradorDataset` crea 80 000 estudiantes ficticios con cédulas de formato válido y cerca de un 3 % de errores. Resultados de una ejecución:

| Medida | Valor |
|---|---|
| Registros procesados | 240 190 |
| Válidos | 233 462 (77 548 estudiantes y 155 898 matrículas) |
| Errores | 6 728 (4 060 de referencias a estudiantes rechazados) |
| Tiempo del ETL completo | unos 2,5 s |
| Altura del BST | 40 niveles (la mínima posible sería 17) |
| Búsqueda de un ID | secuencial 77 548 comparaciones, binaria 16, BST como máximo 40 |

El BST con 80 000 IDs al azar queda con altura 40, más del doble de la mínima. No está degenerado (eso daría 77 548), pero muestra que un árbol sin rebalanceo pierde algo de eficiencia; un AVL la mantendría cerca de 17.

No usamos datos de personas reales. Serían datos personales sin consentimiento y la guía pide evitarlos; para medir el rendimiento basta con la cantidad.

## 9. Pruebas

Las pruebas están en `tests/` y no usan librerías externas. `PruebasTodas` las ejecuta juntas y GitHub Actions las corre en cada push y Pull Request.

| Prueba | Qué comprueba |
|---|---|
| ETLIntegrationTest | 12 estudiantes válidos, 8 errores, Load conserva la pila y genera los archivos |
| ETLCasosBordeTest | CSV con comas entre comillas al leer y al escribir, el bug de duplicados, columnas de más o de menos, promedios con formato raro (8.5f, 1e0, NaN), campos vacíos en matrículas y prerrequisitos, normalización de nombres y eliminación en la lista |
| ArbolBSTTest | Recorridos, los tres casos de eliminación, camino de búsqueda y árboles degenerados de 3 000 y 50 000 nodos |
| OrdenamientoBusquedaTest | Los cuatro ordenamientos con los cuatro criterios (incluido el código de asignatura), mejor caso de Bubble Sort, Merge Sort con 50 000 elementos y búsqueda binaria |
| GrafoTest | Prerrequisitos directos, orden de BFS y DFS, ruta, sin ruta en sentido contrario, ciclo, una cadena de 3 000 vértices, origen o destino inexistentes, grafo vacío y vértice aislado |
| IATest | Que los 8 diagramas existan y usen datos reales, que cada prompt tenga rol, contexto, datos, tarea, restricciones, formato y ejemplo, que no lleve IDs, nombres ni promedios y que use la estructura concreta, y la lectura del JSON de la API |
| DatosMasivosTest | Dígito verificador de la cédula y un ETL de 50 000 estudiantes ficticios en menos de 15 segundos |
| WebPdfTest | Dibujo de flujogramas, el PDF único en output/ y una prueba rápida del servidor web |
| WebApiTest | 168 casos contra el servidor web real: cada endpoint, parámetros vacíos o inválidos, IDs inexistentes, inserción y eliminación, modo masivo, POST sin la cabecera X-SmartETL, rutas fuera de web/, HEAD, peticiones simultáneas y el PDF |

## 10. Conclusiones

- Con pocos datos casi cualquier estructura funciona; los problemas aparecieron recién con decenas de miles de registros, y se resolvieron cambiando la estructura (lista por BST) y el algoritmo (Merge Sort), no el hardware.
- Elegir bien la estructura cambia el rendimiento más que optimizar el código: el mismo Bubble Sort pasó de 46 segundos a menos de un segundo solo por cambiar la lista enlazada por la secuencial.
- El BST solo es rápido si está balanceado. Con datos ordenados se comporta como una lista, y lo pudimos medir.
- Reutilizar la cola y la pila en BFS, DFS, la altura del árbol y el InOrden mostró que las estructuras del inicio del curso sirven para todo lo demás.
- La IA ayudó a documentar y explicar, pero los flujogramas útiles salieron de registrar la traza real; sin esa traza, la IA solo puede dar explicaciones genéricas.
