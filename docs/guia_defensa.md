# Guía para la defensa

Esta guía es para practicar. En la defensa el docente puede escoger cualquier estructura y pedir que la expliquemos, que hagamos una traza a mano o que cambiemos algo pequeño en el código.

## Demostración (5 minutos)

1. `java -cp bin Main --gui`.
2. Pestaña ETL: Ejecutar ETL completo. Mostrar las tarjetas (43 procesados, 35 válidos, 8 errores) y la pila de errores, donde el último error detectado aparece primero.
3. Pestaña Búsqueda: buscar `0000000003`. Secuencial 5 comparaciones, binaria 2, BST 4. Luego Comparar con 100/1000/5000.
4. Pestaña Árbol: buscar `0000000013` y mostrar el camino resaltado. Insertar un estudiante nuevo y eliminar uno con dos hijos (por ejemplo `0000000012`).
5. Pestaña Grafo: BFS desde IS101 y mirar cómo cambia la cola en la traza. Luego DFS. Luego "Probar grafo con ciclo".
6. Pestaña IA: Explicar árbol y Ver flujogramas en el navegador.
7. En la consola: `java -cp bin PruebasTodas`.

## Preguntas probables

**¿Por qué Extract usa una cola?** Porque los registros deben procesarse en el mismo orden en que vienen en el archivo. La cola es FIFO y encolar/desencolar son O(1) porque guarda `frente` y `fin`.

**¿Qué pasa con `fin` al desencolar el último?** Se pone en `null`. Si no, el siguiente `encolar` enlazaría el nodo nuevo a uno que ya salió de la cola.

**¿Por qué los errores van en una pila?** El último error detectado queda arriba para revisarlo primero. Para escribirlos sin perderlos, `Load` los pasa a una pila auxiliar y después los regresa.

**¿Cómo se elimina un nodo con dos hijos en el BST?** Se busca el sucesor inorden (bajar una vez a la derecha y luego todo a la izquierda), se copia su clave y su valor en el nodo, y se elimina el sucesor, que tiene como máximo un hijo.

**Traza a mano: insertar 50, 30, 70, 20, 40, 60, 80.** La raíz es 50; 30 y 70 son sus hijos; 20 y 40 cuelgan de 30; 60 y 80 de 70. InOrden: 20 30 40 50 60 70 80 (siempre sale ordenado).

**¿Qué pasa si los IDs llegan ordenados?** El árbol degenera en una lista: altura igual al número de nodos y la búsqueda vuelve a ser O(n). Lo medimos en la comparación (altura 5 000 con 5 000 registros).

**Lista de adyacencia de ED201.** `ED201 -> [BD201, AL301, SO301]`. Sus prerrequisitos directos son IS102 y MD101 (los vértices que apuntan a él).

**BFS desde IS101, paso a paso.** Cola [IS101] → visita IS101, encola IS102 → visita IS102, encola ED201 → visita ED201, encola BD201, AL301, SO301 → visita BD201, encola IS401 → visita AL301 → visita SO301 → visita IS401 → cola vacía.

**DFS desde IS101, paso a paso.** Pila [IS101] → visita IS101, apila IS102 → visita IS102, apila ED201 → visita ED201, apila SO301, AL301, BD201 (BD201 queda arriba) → visita BD201, apila IS401 → visita IS401 → visita AL301 → visita SO301.

**¿Cómo se detecta un ciclo?** DFS con tres colores. Gris significa que el vértice está en el camino actual. Si llegamos a un vértice gris, encontramos una arista hacia atrás: hay un ciclo.

**¿Por qué el BST usa el ID como texto y no como número?** Una cédula de 10 dígitos puede pasar el máximo de un `int` (2 147 483 647). Como todos los IDs tienen 10 dígitos, comparar los textos da el mismo orden.

**¿Qué hizo la IA y qué hicimos nosotros?** Las estructuras, los algoritmos y las validaciones están implementados por el equipo y probados. La capa de IA del programa genera los flujogramas a partir de la traza real y redacta explicaciones. Además usamos un asistente de IA para revisar código y documentar; está declarado en el README.

**Encontrar un error en un flujograma.** En el flujograma de la cola, si alguien quitara el paso "fin = null", el diagrama ya no mostraría qué pasa cuando la cola queda vacía. Hay que revisar que cada rama del rombo tenga su salida.

**¿Por qué no usaron datos reales?** Serían datos personales de gente que no dio permiso, y la guía pide evitarlos. Para probar con volumen generamos 80 000 estudiantes ficticios con cédulas de formato válido (opción 35).

**¿Qué cambió al probar con 80 000?** La detección de duplicados con una lista era O(n²) y tardaba demasiado; pasamos a un BST como índice. Y Bubble Sort ya no sirve: usamos Merge Sort, O(n log n).

**¿Por qué el BST con 80 000 IDs tiene altura 40 si la mínima es 17?** Porque el BST no se rebalancea; la forma depende del orden en que llegan las claves. Con IDs al azar queda razonable, con IDs ordenados degeneraría a 77 548 niveles, uno por estudiante.

## Cambios pequeños que pueden pedir

- Agregar un criterio de ordenamiento por edad: un nuevo `Comparator` en `CriteriosOrden` y una opción más en `segunOpcion`.
- Contar las hojas o los nodos internos del BST: ver `contarHojas` en `ArbolBST`.
- Cambiar la edad mínima permitida: la validación está en `Transform.estudiantes`.
- Mostrar los vecinos de un vértice: recorrer `getAdyacentes()` del `Vertice`.
