# Evidencias de uso de IA

La guía pide conservar los prompts, las respuestas y los ajustes que hicimos. Cada vez que el programa consulta a la IA guarda un archivo en `output/ia/` con la fecha, el origen (API o modo local), el prompt completo y la respuesta. La opción 33 del menú (o "Generar documentación y reporte" en la interfaz) copia esos archivos a esta carpeta para que se puedan revisar en GitHub.

## Cómo generar la evidencia con la API

1. Copiar `.env.example` como `.env` y poner la clave en `ANTHROPIC_API_KEY=`, o configurar un proveedor compatible con OpenAI (`IA_PROVEEDOR=openai`, `IA_URL`, `IA_MODELO` e `IA_CLAVE`).
2. Ejecutar el programa, correr el ETL y usar las opciones 26, 27, 28, 29 y 30.
3. Ejecutar la opción 33 para copiar las evidencias aquí y hacer commit.

En cada archivo, la línea `Origen` dice si la respuesta vino de la API (y de qué modelo) o del modo local. Los archivos que dicen "Modo local" no son respuestas de un modelo: son explicaciones calculadas por el programa con la estructura real, que se usan cuando no hay clave o no hay internet.

## Si no tenemos clave de API

También vale como evidencia copiar el prompt de un archivo de `output/ia/` en un asistente de IA, guardar aquí la respuesta y anotar qué corregimos. Lo importante es que quede claro qué se le pidió a la IA, qué respondió y qué ajustamos nosotros.

## Qué se envía a la IA

Solo códigos de asignatura, conteos de errores y la forma del árbol con los IDs reemplazados por alias (E01, E02...). Nunca se envían IDs, nombres, edades ni promedios.

## Ajustes que hicimos

- El primer prompt del árbol enviaba los IDs reales. Lo cambiamos para enviar alias, porque un ID es la cédula del estudiante.
- La IA podía devolver un flujograma con sintaxis inválida. Por eso el programa siempre guarda también el flujograma que arma él mismo a partir de la traza, y usa el de la IA solo si viene en un bloque Mermaid.
