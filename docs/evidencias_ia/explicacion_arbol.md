# Evidencia de IA: explicacion_arbol

- Fecha: 2026-11-19 08:02
- Origen: Modo local (sin clave de API configurada)

## Prompt enviado

```text
Eres un docente de Estructuras de Datos. Responde en espanol, en un maximo de 12 lineas, refiriendote a los datos concretos que te doy y no a definiciones genericas.

Explica este arbol binario de busqueda que indexa estudiantes por ID. Los IDs se anonimizaron como E01, E02, ... respetando su orden.
Nodos: 12 | altura: 4 | altura minima posible: 4 | hojas: 6
Raiz: E06
Estructura por niveles (nodo -> izquierdo, derecho):
- E06 -> E04, E09
- E04 -> E02, E05
- E09 -> E07, E11
- E02 -> E01, E03
- E05 -> null, null
- E07 -> null, E08
- E11 -> E10, E12
- E01 -> null, null
- E03 -> null, null
- E08 -> null, null
- E10 -> null, null
- E12 -> null, null

Indica si esta balanceado o degenerado comparando la altura real con la minima, cuantas comparaciones costaria en el peor caso buscar un ID y que pasaria si los IDs se insertaran ya ordenados.
```

## Respuesta

El BST tiene 12 estudiantes indexados por ID y su raiz es 0000000008.
Los IDs menores que la raiz quedaron en el subarbol izquierdo y los mayores en el derecho.
Tiene 6 hojas y una altura de 4 niveles, por lo que el arbol esta balanceado: su altura (4) es la minima posible para 12 nodos.
En el peor caso, buscar un ID cuesta 4 comparaciones, frente a 12 de la busqueda secuencial en la lista.
El recorrido InOrden devuelve los IDs ordenados, desde 0000000001 hasta 0000000015.
Si los IDs se insertaran ya ordenados, el arbol tendria altura 12 y perderia su ventaja; un AVL lo evitaria rebalanceando.
