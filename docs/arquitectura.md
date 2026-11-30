# Arquitectura del sistema SmartETL-DS + IA

> Autor: Sebastián · Hito 1, actualizado para la entrega final
>
> Las secciones 1 a 6 se escribieron en el Hito 1 y describen esa versión. La sección 7 describe cómo quedó el sistema completo.

## 1. Descripción general

SmartETL-DS es un sistema en Java que procesa los datos de un caso académico: estudiantes, asignaturas, matrículas y prerrequisitos que llegan en archivos CSV. Mediante un proceso ETL (Extract, Transform, Load) el sistema lee los archivos, valida cada registro y separa los datos correctos de los que tienen errores. Para ello usa estructuras de datos implementadas por el equipo (cola, pila y listas). En los hitos siguientes se agregaron el árbol BST que indexa los datos limpios, el grafo de prerrequisitos y la capa de IA que genera flujogramas y explicaciones (ver sección 7).

## 2. Arquitectura completa del proyecto

Los datos recorren el sistema de arriba hacia abajo. Primero, **Extract** lee los cuatro archivos CSV y guarda cada fila en una **cola**. Después, **Transform** saca las filas de la cola una por una y las valida: los registros correctos se guardan en **listas enlazadas** y los incorrectos se guardan en una **pila de errores** junto con el motivo. Luego, **Load** escribe los datos limpios y el reporte de errores en la carpeta `output/`. A partir de las listas de registros válidos se construyen las partes de los siguientes hitos: búsqueda y ordenamiento, un árbol BST indexado por ID y un grafo de prerrequisitos recorrido con BFS (usando la cola) y DFS (usando la pila). Por último, la capa de IA usa esos resultados para generar flujogramas y explicaciones.

```mermaid
flowchart TD
    A[CSV: estudiantes, asignaturas, matriculas, prerrequisitos] --> B[EXTRACT]
    B --> C[Cola de registros]
    C --> D[TRANSFORM]
    D -->|valido| E[Listas enlazadas]
    D -->|invalido| F[Pila de errores]
    E --> G[LOAD]
    F --> G
    G --> H[Archivos limpios en output/]
    E --> I[Busqueda y ordenamiento]
    E --> J[Arbol BST por ID]
    E --> K[Grafo de prerrequisitos]
    K --> L[BFS con Cola / DFS con Pila]
    J --> M[Capa de IA]
    L --> M
    M --> N[Flujogramas y explicaciones]
```

## 3. Paquetes del proyecto

| Paquete | Responsabilidad | Hito |
|---|---|---|
| `model` | Clases que representan los datos del dominio: `Estudiante`, `Asignatura`, `Matricula`, `Prerequisito` y `ErrorETL`, que guarda el archivo, el identificador, el motivo y el detalle de cada error. | 1 |
| `estructuras` | Estructuras de datos propias: `Nodo`, `ListaEnlazada`, `ListaSecuencial`, `Cola` y `Pila`. No se usan `Stack`, `Queue` ni `LinkedList` de Java. | 1 |
| `etl` | Las tres fases del proceso: `Extract` lee los CSV, `Transform` valida y clasifica los registros y `Load` exporta los resultados a `output/`. | 1 |
| `algoritmos` | Búsqueda, ordenamiento, BFS y DFS | 3 y 4 |
| `ia` | Generación de prompts, flujogramas y explicaciones | 5 |

## 4. Diagrama de clases (Hito 1)

El diagrama muestra cómo se relacionan las clases. Las flechas con rombo (`o--`) indican que `ListaEnlazada`, `Cola` y `Pila` están formadas por objetos `Nodo`, donde cada nodo guarda un dato y una referencia al siguiente. Las flechas simples (`-->`) indican que una clase usa a otra:

- `Main` coordina el programa y llama a `Extract` y a `Transform`.
- `Extract` lee el archivo y devuelve una `Cola` con los registros.
- `Transform` desencola esos registros, crea los objetos del modelo (`Estudiante`, `Asignatura`, etc.), guarda los válidos en una `ListaEnlazada` por cada tipo de dato y apila un `ErrorETL` en la `Pila` cuando un registro no pasa la validación.
- `Load` toma las listas y la pila que quedaron en `Transform` para generar los archivos de salida.

```mermaid
classDiagram
    direction LR

    class Nodo~T~ {
        +T dato
        +Nodo~T~ siguiente
    }
    class ListaEnlazada~T~ {
        -Nodo~T~ cabeza
        -Nodo~T~ ultimo
        -int tamanio
        +insertarInicio(T dato)
        +insertarFinal(T dato)
        +eliminarInicio() T
        +obtener(int posicion) T
        +contiene(T dato) boolean
        +tamanio() int
        +estaVacia() boolean
        +mostrar()
    }
    class ListaSecuencial~T~ {
        -Object[] elementos
        -int tamanio
        +insertar(T dato)
        +obtener(int posicion) T
        +tamanio() int
        +estaVacia() boolean
    }
    class Cola~T~ {
        -Nodo~T~ frente
        -Nodo~T~ fin
        -int tamanio
        +encolar(T dato)
        +desencolar() T
        +frente() T
        +tamanio() int
        +estaVacia() boolean
        +mostrar()
    }
    class Pila~T~ {
        -Nodo~T~ cima
        -int cantidad
        +apilar(T dato)
        +desapilar() T
        +cima() T
        +tamanio() int
        +estaVacia() boolean
        +mostrar()
    }
    class Extract {
        +leerCSV(String ruta) Cola
    }
    class Transform {
        +ListaEnlazada estudiantes
        +ListaEnlazada asignaturas
        +ListaEnlazada matriculas
        +ListaEnlazada prerequisitos
        +Pila errores
        +estudiantes(Cola registros)
        +asignaturas(Cola registros)
        +matriculas(Cola registros)
        +prerequisitos(Cola registros)
    }
    class Load
    class Main
    class Estudiante
    class Asignatura
    class Matricula
    class Prerequisito
    class ErrorETL

    ListaEnlazada o-- Nodo
    Cola o-- Nodo
    Pila o-- Nodo
    Main --> Extract
    Main --> Transform
    Extract --> Cola
    Transform --> Cola
    Transform --> ListaEnlazada
    Transform --> Pila
    Transform --> Estudiante
    Transform --> Asignatura
    Transform --> Matricula
    Transform --> Prerequisito
    Transform --> ErrorETL
    Load --> Transform
```

## 5. ¿Por qué cada estructura?

| Estructura | Uso en el proyecto | Justificación |
|---|---|---|
| Cola | Registros extraídos de los CSV | Es FIFO: el primer registro que se lee es el primero que se valida, así se respeta el orden de las filas del archivo. Encolar y desencolar cuestan O(1) porque la cola guarda referencias al frente y al fin. |
| Lista enlazada | Registros válidos | No sabemos de antemano cuántos registros serán válidos. La lista enlazada crece de forma dinámica, nodo por nodo, sin reservar espacio fijo, y además permite recorrer los datos para mostrarlos, buscarlos y exportarlos. |
| Pila | Errores de validación | Es LIFO: el último error detectado queda en la cima y es el primero que se revisa. Así se puede inspeccionar lo más reciente sin recorrer todo. Load los vacía en una pila temporal para escribirlos y luego los restaura, sin perder ninguno. |
| Lista secuencial | Búsqueda binaria y ordenamiento (Hito 3) | Está basada en un arreglo, así que permite acceso directo por índice en O(1). Eso la hace adecuada para algoritmos de ordenamiento y para búsqueda binaria, que necesitan saltar a cualquier posición; en una lista enlazada, llegar a la posición *i* cuesta O(n). |

## 6. Flujo del Hito 1

Esta sección describe el menú de cinco opciones que se presentó en el Hito 1. El menú actual tiene las opciones 0 a 35 de la guía (sección 7).

Cuando el usuario elegía la opción **1. Ejecutar ETL** del menú, `Main` crea un nuevo objeto `Transform` y procesa los cuatro archivos en este orden:

1. **Extract** abre cada CSV en UTF-8, omite la línea de encabezados y las líneas vacías, divide cada fila por comas y la **encola**. Más adelante se cambió para respetar los campos entre comillas, como `"Vera, Soto"`.
2. **Transform** **desencola** cada registro y lo valida. En estudiantes revisa que el ID tenga 10 dígitos y no esté repetido, que la edad esté entre 16 y 80, el semestre entre 1 y 12 y el promedio entre 0 y 10, y que no haya campos vacíos. En asignaturas detecta códigos duplicados. En matrículas y prerrequisitos comprueba que el estudiante y las asignaturas referenciadas existan. Por eso se procesan primero estudiantes y asignaturas.
3. Si el registro es correcto, se inserta al final de su **lista enlazada**. Si no, se **apila** un `ErrorETL` con el motivo (por ejemplo `DUPLICADO` o `REFERENCIA_INCONSISTENTE`) y se suma uno al contador de ese motivo.
4. Al terminar, el menú muestra el **resumen**: cuántos registros válidos hay de cada tipo, el total de errores y la cantidad por cada motivo.

Después, el usuario podía ver la lista de estudiantes válidos (opción 2), la pila de errores desde la cima (opción 3), buscar un estudiante por ID con búsqueda secuencial en la lista (opción 4) o volver a ver el resumen (opción 5).

## 7. Estado final del proyecto

Después del Hito 1 se agregaron los paquetes que estaban planificados. Así quedó el proyecto completo:

| Paquete | Clases |
|---|---|
| `model` | `Estudiante`, `Asignatura`, `Matricula`, `Prerequisito`, `ErrorETL`, `ConteoError`, `Csv` |
| `estructuras` | `Nodo`, `ListaEnlazada` (ahora con puntero al último nodo), `ListaSecuencial`, `Cola`, `Pila`, `NodoArbol`, `ArbolBST`, `Vertice`, `Grafo` |
| `etl` | `Extract`, `Transform` (usa árboles BST como índices), `Load` |
| `algoritmos` | `Busqueda`, `ResultadoBusqueda`, `Ordenamiento` (Bubble, Insertion, Selection y Merge Sort), `CriteriosOrden`, `BFS`, `DFS`, `ResultadoRecorrido`, `ConstructorEstructuras`, `ComparacionAlgoritmos` |
| `ia` | `GeneradorFlujograma`, `Diagrama`, `Mermaid`, `GeneradorPrompt`, `AnalizadorIA`, `Json`, `GeneradorDocumentacion`, `VisorDiagramas` |
| `app` | `SistemaSmartETL`, que reúne todas las operaciones, y `ReporteTecnico` |
| `gui` | `VentanaPrincipal`, `PanelArbol`, `PanelGrafo`, `Tema` |
| `herramientas` | `GeneradorDataset` (dataset masivo ficticio) |

El menú de consola (`Main`) y la interfaz gráfica (`VentanaPrincipal`) usan la misma instancia de `SistemaSmartETL`; ninguna de las dos llama directamente a `Extract` o `Transform`.

```mermaid
classDiagram
    direction LR
    class ArbolBST~K,V~ {
        -NodoArbol raiz
        +insertar(K clave, V valor) boolean
        +buscar(K clave) V
        +eliminar(K clave) boolean
        +inOrden() ListaEnlazada
        +preOrden() ListaEnlazada
        +postOrden() ListaEnlazada
        +altura() int
        +contarNodos() int
    }
    class Grafo~T~ {
        -ListaEnlazada vertices
        +agregarArista(T origen, T destino) boolean
        +predecesores(T dato) ListaEnlazada
        +sucesores(T dato) ListaEnlazada
    }
    class Vertice~T~ {
        -T dato
        -ListaEnlazada adyacentes
        visitado
        padre
        estado
    }
    class BFS {
        +recorrer(Grafo g, T origen) ResultadoRecorrido
        +ruta(Grafo g, T origen, T destino) ListaEnlazada
    }
    class DFS {
        +recorrer(Grafo g, T origen) ResultadoRecorrido
        +detectarCiclo(Grafo g) ListaEnlazada
    }
    class SistemaSmartETL
    class Main
    class VentanaPrincipal
    class AnalizadorIA
    class GeneradorFlujograma

    ArbolBST o-- NodoArbol
    Grafo o-- Vertice
    Vertice --> ListaEnlazada
    BFS --> Cola
    DFS --> Pila
    BFS --> Grafo
    DFS --> Grafo
    SistemaSmartETL --> Transform
    SistemaSmartETL --> ArbolBST
    SistemaSmartETL --> Grafo
    Main --> SistemaSmartETL
    VentanaPrincipal --> SistemaSmartETL
    GeneradorFlujograma --> ResultadoRecorrido
    AnalizadorIA --> GeneradorPrompt
```
