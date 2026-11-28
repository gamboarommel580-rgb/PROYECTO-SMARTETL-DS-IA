# Evidencia de IA: explicacion_grafo

- Fecha: 2026-11-19 08:02
- Origen: Modo local (sin clave de API configurada)

## Prompt enviado

```text
Eres un docente de Estructuras de Datos. Responde en espanol, en un maximo de 12 lineas, refiriendote a los datos concretos que te doy y no a definiciones genericas.

Explica este grafo dirigido de prerrequisitos de una malla curricular. La arista A -> B significa que A es prerrequisito de B.
Vertices: 8 | aristas: 8
Lista de adyacencia:
IS101 -> [IS102]
IS102 -> [ED201]
ED201 -> [BD201, AL301, SO301]
BD201 -> [IS401]
AL301 -> [IS401]
MD101 -> [ED201]
SO301 -> []
IS401 -> []
Ciclo detectado: ninguno

Senala que asignaturas no tienen prerrequisitos, cuales son las mas criticas (de las que dependen mas materias) y que significaria un ciclo para un estudiante.
```

## Respuesta

El grafo tiene 8 asignaturas y 8 relaciones de prerrequisito, guardadas en listas de adyacencia.
Se pueden tomar sin requisitos: IS101, MD101.
La asignatura mas critica es IS101: si se reprueba, se bloquean 6 asignaturas que dependen de ella directa o indirectamente.
ED201 es la que tiene mas prerrequisitos directos (2).
No hay dependencias circulares, asi que existe un orden valido para cursar toda la malla.
