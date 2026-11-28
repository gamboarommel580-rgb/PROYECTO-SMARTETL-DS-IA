package ia;

/** Utilidades minimas de JSON para hablar con la API sin librerias externas. */
public class Json {

    /** Escapa un texto para ponerlo entre comillas dentro de un JSON. */
    public static String escapar(String texto) {
        StringBuilder resultado = new StringBuilder();
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> resultado.append("\\\"");
                case '\\' -> resultado.append("\\\\");
                case '\n' -> resultado.append("\\n");
                case '\r' -> resultado.append("\\r");
                case '\t' -> resultado.append("\\t");
                default -> {
                    if (c < 0x20) {
                        resultado.append(String.format("\\u%04x", (int) c));
                    } else {
                        resultado.append(c);
                    }
                }
            }
        }
        return resultado.toString();
    }

    /**
     * Extrae y une los valores de todos los campos "text" de la respuesta,
     * que es donde la API devuelve el contenido generado.
     */
    public static String extraerTextos(String json) {
        StringBuilder resultado = new StringBuilder();
        String marca = "\"text\":";
        int posicion = json.indexOf(marca);
        while (posicion >= 0) {
            int inicio = json.indexOf('"', posicion + marca.length());
            if (inicio < 0) {
                break;
            }
            int[] fin = new int[1];
            resultado.append(leerCadena(json, inicio + 1, fin));
            posicion = json.indexOf(marca, fin[0]);
        }
        return resultado.toString();
    }

    /**
     * Respuesta del formato chat/completions de OpenAI (Groq, OpenRouter, Mistral):
     * {"choices":[{"message":{"role":"assistant","content":"..."}}]}. Une los "content"
     * de texto que hay dentro de "choices"; si alguno viene como lista de partes
     * ([{"type":"text","text":"..."}]) toma sus "text".
     */
    public static String extraerContenidoChat(String json) {
        int choices = json.indexOf("\"choices\"");
        if (choices < 0) {
            return "";
        }
        StringBuilder resultado = new StringBuilder();
        String marca = "\"content\":";
        int posicion = json.indexOf(marca, choices);
        while (posicion >= 0) {
            int i = posicion + marca.length();
            while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
                i++;
            }
            if (i < json.length() && json.charAt(i) == '"') {
                int[] fin = new int[1];
                resultado.append(leerCadena(json, i + 1, fin));
                i = fin[0];
            } else if (i < json.length() && json.charAt(i) == '[') {
                // lista de partes: no se corta en el primer ] porque el texto puede tenerlo (A[Inicio])
                resultado.append(extraerTextos(json.substring(i)));
                break;
            }
            posicion = json.indexOf(marca, i);
        }
        return resultado.toString();
    }

    /** Lee una cadena JSON desde la posicion indicada hasta la comilla de cierre. */
    private static String leerCadena(String json, int desde, int[] fin) {
        StringBuilder texto = new StringBuilder();
        int i = desde;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '"') {
                break;
            }
            if (c == '\\' && i + 1 < json.length()) {
                char siguiente = json.charAt(++i);
                switch (siguiente) {
                    case 'n' -> texto.append('\n');
                    case 't' -> texto.append('\t');
                    case 'r' -> texto.append('\r');
                    case 'u' -> {
                        texto.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                        i += 4;
                    }
                    default -> texto.append(siguiente);
                }
            } else {
                texto.append(c);
            }
            i++;
        }
        fin[0] = i + 1;
        return texto.toString();
    }
}
