# Datos de prueba

Los archivos CSV de esta carpeta contienen datos ficticios. Los nombres `Alumno01` y los identificadores `0000000001` en adelante son marcadores de prueba; no representan estudiantes reales.

`estudiantes.csv` incluye cinco registros válidos y cinco casos rechazados: ID duplicado, edad fuera de rango, promedio fuera de rango, ID mal formado y nombre vacío. `matriculas.csv` incluye tres casos rechazados: estudiante inexistente, asignatura inexistente y estado inválido. Con el código base del ETL, el resultado esperado es **5 estudiantes válidos y 8 errores**.

`asignaturas.csv` tiene 8 asignaturas y `prerrequisitos.csv` 8 relaciones válidas. Con ellas se arma el grafo de prerrequisitos (8 vértices y 8 aristas, sin ciclos), donde Estructuras de Datos tiene dos prerrequisitos (Programación II y Matemática Discreta) e Ingeniería de Software depende de dos asignaturas a la vez.

`pruebas/prerrequisitos_con_ciclo.csv` agrega a propósito la dependencia circular IS102 → ED201 → AL301 → IS102 para demostrar la detección de ciclos (opción 23 del menú y `GrafoTest`).

Los archivos conservan encabezados y columnas compatibles con `Extract`, `Transform` y `Load`. Los resultados generados se escriben en `output/`.
