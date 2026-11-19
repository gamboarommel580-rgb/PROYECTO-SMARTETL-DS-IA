package etl;

import estructuras.Cola;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.Pila;
import model.Asignatura;
import model.ConteoError;
import model.ErrorETL;
import model.Estudiante;
import model.Matricula;
import model.Prerequisito;

/**
 * Fase TRANSFORM del ETL.
 *
 * Desencola cada registro extraído, lo valida y normaliza. Los registros válidos
 * se insertan en listas enlazadas y los inválidos se apilan en la pila de
 * errores con su motivo. Todas las estructuras usadas son propias del proyecto.
 */
public class Transform {

    private static final String ARCHIVO_ESTUDIANTES = "estudiantes.csv";
    private static final String ARCHIVO_ASIGNATURAS = "asignaturas.csv";
    private static final String ARCHIVO_MATRICULAS = "matriculas.csv";
    private static final String ARCHIVO_PRERREQUISITOS = "prerrequisitos.csv";

    /** Registros válidos de cada archivo. */
    public ListaEnlazada<Estudiante> estudiantes = new ListaEnlazada<>();
    public ListaEnlazada<Asignatura> asignaturas = new ListaEnlazada<>();
    public ListaEnlazada<Matricula> matriculas = new ListaEnlazada<>();
    public ListaEnlazada<Prerequisito> prerequisitos = new ListaEnlazada<>();

    /** Pila de errores: el último error detectado queda en la cima. */
    public Pila<ErrorETL> errores = new Pila<>();

    /** Cantidad de errores por motivo (ej. DUPLICADO: 1). */
    public ListaEnlazada<ConteoError> stats = new ListaEnlazada<>();

    /** Total de registros desencolados, válidos o no. */
    private int procesados;

    /** IDs de estudiantes y códigos de asignaturas aceptados, para detectar duplicados. */
    private final ListaEnlazada<String> idsRegistrados = new ListaEnlazada<>();
    private final ListaEnlazada<String> codigosRegistrados = new ListaEnlazada<>();

    /** Claves "estudiante|asignatura|periodo" y "origen|dependiente" ya aceptadas. */
    private final ListaEnlazada<String> matriculasRegistradas = new ListaEnlazada<>();
    private final ListaEnlazada<String> relacionesRegistradas = new ListaEnlazada<>();

    // ------------------------------------------------------------------
    // Métodos auxiliares
    // ------------------------------------------------------------------

    /** Apila un error y suma uno al contador de su motivo. */
    private void registrarError(String archivo, String identificador, String motivo, String detalle) {
        errores.apilar(new ErrorETL(archivo, identificador, motivo, detalle));
        buscarOCrearConteo(motivo).incrementar();
    }

    /** Busca el contador del motivo en la lista; si no existe lo agrega al final. */
    private ConteoError buscarOCrearConteo(String motivo) {
        for (Nodo<ConteoError> actual = stats.getCabeza(); actual != null; actual = actual.siguiente) {
            if (actual.dato.getMotivo().equals(motivo)) {
                return actual.dato;
            }
        }
        ConteoError nuevo = new ConteoError(motivo);
        stats.insertarFinal(nuevo);
        return nuevo;
    }

    /** Quita espacios a los lados y reduce espacios repetidos a uno solo. */
    private String normalizar(String texto) {
        return texto == null ? "" : texto.trim().replaceAll("\\s+", " ");
    }

    /** Normaliza y pone en mayúscula la primera letra de cada palabra: "ana  vera" -> "Ana Vera". */
    private String normalizarNombre(String texto) {
        String limpio = normalizar(texto).toLowerCase();
        StringBuilder resultado = new StringBuilder();
        boolean inicioDePalabra = true;
        for (char caracter : limpio.toCharArray()) {
            resultado.append(inicioDePalabra ? Character.toUpperCase(caracter) : caracter);
            inicioDePalabra = caracter == ' ';
        }
        return resultado.toString();
    }

    /** Busca secuencialmente un estudiante válido por ID. */
    private boolean existeEstudiante(String id) {
        return idsRegistrados.contiene(id);
    }

    /** Busca secuencialmente una asignatura válida por código. */
    private boolean existeAsignatura(String codigo) {
        return codigosRegistrados.contiene(codigo);
    }

    // ------------------------------------------------------------------
    // Transformación por archivo
    // ------------------------------------------------------------------

    /**
     * Valida estudiantes. Formato: id, nombres, apellidos, edad, carrera, semestre, promedio.
     * El ID se registra solo cuando el registro pasó todas las validaciones; así una
     * primera aparición inválida no bloquea una segunda aparición correcta.
     */
    public void estudiantes(Cola<String[]> colaRegistros) {
        while (!colaRegistros.estaVacia()) {
            String[] campos = colaRegistros.desencolar();
            procesados++;

            if (campos.length < 7) {
                registrarError(ARCHIVO_ESTUDIANTES, "?", "DATOS_INCOMPLETOS", "Se requieren 7 campos");
                continue;
            }

            String id = normalizar(campos[0]);
            if (!id.matches("\\d{10}")) {
                registrarError(ARCHIVO_ESTUDIANTES, id, "IDENTIFICADOR_INCORRECTO", "Se requieren 10 digitos");
                continue;
            }

            String nombres = normalizarNombre(campos[1]);
            String apellidos = normalizarNombre(campos[2]);
            String carrera = normalizar(campos[4]);
            if (nombres.isEmpty() || apellidos.isEmpty() || carrera.isEmpty()) {
                registrarError(ARCHIVO_ESTUDIANTES, id, "CAMPO_OBLIGATORIO", "Campo vacio");
                continue;
            }

            int edad;
            int semestre;
            double promedio;
            try {
                edad = Integer.parseInt(campos[3].trim());
                semestre = Integer.parseInt(campos[5].trim());
                promedio = Double.parseDouble(campos[6].trim());
            } catch (NumberFormatException e) {
                registrarError(ARCHIVO_ESTUDIANTES, id, "FORMATO_NUMERICO", "Dato numerico invalido");
                continue;
            }

            if (edad < 16 || edad > 80) {
                registrarError(ARCHIVO_ESTUDIANTES, id, "RANGO_EDAD", "Edad permitida: 16..80");
                continue;
            }
            if (semestre < 1 || semestre > 12) {
                registrarError(ARCHIVO_ESTUDIANTES, id, "RANGO_SEMESTRE", "Semestre permitido: 1..12");
                continue;
            }
            if (promedio < 0 || promedio > 10) {
                registrarError(ARCHIVO_ESTUDIANTES, id, "RANGO_PROMEDIO", "Promedio permitido: 0..10");
                continue;
            }
            if (existeEstudiante(id)) {
                registrarError(ARCHIVO_ESTUDIANTES, id, "DUPLICADO", "ID repetido");
                continue;
            }

            idsRegistrados.insertarFinal(id);
            estudiantes.insertarFinal(
                    new Estudiante(id, nombres, apellidos, edad, carrera, semestre, promedio));
        }
    }

    /** Valida asignaturas. Formato: codigo, nombre, nivel, creditos. */
    public void asignaturas(Cola<String[]> colaRegistros) {
        while (!colaRegistros.estaVacia()) {
            String[] campos = colaRegistros.desencolar();
            procesados++;

            if (campos.length < 4) {
                registrarError(ARCHIVO_ASIGNATURAS, "?", "DATOS_INCOMPLETOS", "Se requieren 4 campos");
                continue;
            }

            String codigo = normalizar(campos[0]).toUpperCase();
            String nombre = normalizar(campos[1]);
            if (codigo.isEmpty() || nombre.isEmpty()) {
                registrarError(ARCHIVO_ASIGNATURAS, codigo, "CAMPO_OBLIGATORIO", "Campo vacio");
                continue;
            }

            int nivel;
            int creditos;
            try {
                nivel = Integer.parseInt(campos[2].trim());
                creditos = Integer.parseInt(campos[3].trim());
            } catch (NumberFormatException e) {
                registrarError(ARCHIVO_ASIGNATURAS, codigo, "FORMATO_NUMERICO", "Dato numerico invalido");
                continue;
            }

            if (nivel < 1 || nivel > 10 || creditos < 1) {
                registrarError(ARCHIVO_ASIGNATURAS, codigo, "RANGO_INVALIDO", "Nivel 1..10 y creditos > 0");
                continue;
            }
            if (existeAsignatura(codigo)) {
                registrarError(ARCHIVO_ASIGNATURAS, codigo, "DUPLICADO", "Codigo repetido");
                continue;
            }

            codigosRegistrados.insertarFinal(codigo);
            asignaturas.insertarFinal(new Asignatura(codigo, nombre, nivel, creditos));
        }
    }

    /**
     * Valida matrículas. Formato: estudiante, asignatura, periodo, estado.
     * Requiere que estudiantes y asignaturas ya estén transformados.
     */
    public void matriculas(Cola<String[]> colaRegistros) {
        while (!colaRegistros.estaVacia()) {
            String[] campos = colaRegistros.desencolar();
            procesados++;

            if (campos.length < 4) {
                registrarError(ARCHIVO_MATRICULAS, "?", "DATOS_INCOMPLETOS", "Se requieren 4 campos");
                continue;
            }

            String idEstudiante = normalizar(campos[0]);
            String codigoAsignatura = normalizar(campos[1]).toUpperCase();
            String periodo = normalizar(campos[2]).toUpperCase();
            String estado = normalizar(campos[3]).toUpperCase();

            if (!existeEstudiante(idEstudiante) || !existeAsignatura(codigoAsignatura)) {
                registrarError(ARCHIVO_MATRICULAS, idEstudiante, "REFERENCIA_INCONSISTENTE",
                        "Estudiante o asignatura inexistente");
                continue;
            }
            if (!periodo.matches("\\d{4}[AB]")) {
                registrarError(ARCHIVO_MATRICULAS, idEstudiante, "PERIODO_INVALIDO", "Formato esperado: 2026A");
                continue;
            }
            if (!estado.equals("ACTIVA") && !estado.equals("RETIRADA")) {
                registrarError(ARCHIVO_MATRICULAS, idEstudiante, "ESTADO_INVALIDO", "Estado no reconocido");
                continue;
            }

            String clave = idEstudiante + "|" + codigoAsignatura + "|" + periodo;
            if (matriculasRegistradas.contiene(clave)) {
                registrarError(ARCHIVO_MATRICULAS, idEstudiante, "DUPLICADO", "Matricula repetida");
                continue;
            }

            matriculasRegistradas.insertarFinal(clave);
            matriculas.insertarFinal(new Matricula(idEstudiante, codigoAsignatura, periodo, estado));
        }
    }

    /**
     * Valida prerrequisitos. Formato: asignatura_origen, asignatura_dependiente.
     * Cada relación válida será luego una arista del grafo.
     */
    public void prerequisitos(Cola<String[]> colaRegistros) {
        while (!colaRegistros.estaVacia()) {
            String[] campos = colaRegistros.desencolar();
            procesados++;

            if (campos.length < 2) {
                registrarError(ARCHIVO_PRERREQUISITOS, "?", "DATOS_INCOMPLETOS", "Se requieren 2 campos");
                continue;
            }

            String origen = normalizar(campos[0]).toUpperCase();
            String dependiente = normalizar(campos[1]).toUpperCase();

            if (!existeAsignatura(origen) || !existeAsignatura(dependiente)) {
                registrarError(ARCHIVO_PRERREQUISITOS, origen, "REFERENCIA_INCONSISTENTE",
                        "Asignatura inexistente");
                continue;
            }
            if (origen.equals(dependiente)) {
                registrarError(ARCHIVO_PRERREQUISITOS, origen, "AUTORREFERENCIA",
                        "Una asignatura no puede ser su propio prerrequisito");
                continue;
            }

            String clave = origen + "|" + dependiente;
            if (relacionesRegistradas.contiene(clave)) {
                registrarError(ARCHIVO_PRERREQUISITOS, origen, "DUPLICADO", "Relacion repetida");
                continue;
            }

            relacionesRegistradas.insertarFinal(clave);
            prerequisitos.insertarFinal(new Prerequisito(origen, dependiente));
        }
    }

    // ------------------------------------------------------------------
    // Estadísticas
    // ------------------------------------------------------------------

    /** Total de registros desencolados (válidos + inválidos). */
    public int getProcesados() {
        return procesados;
    }

    /** Total de registros válidos en las cuatro listas. */
    public int getValidos() {
        return estudiantes.tamanio() + asignaturas.tamanio()
                + matriculas.tamanio() + prerequisitos.tamanio();
    }

    /** Resumen legible del proceso, usado por el menú y por el reporte. */
    public String resumen() {
        StringBuilder texto = new StringBuilder();
        texto.append("Registros procesados: ").append(procesados).append('\n');
        texto.append("Registros validos:    ").append(getValidos()).append('\n');
        texto.append("  Estudiantes:    ").append(estudiantes.tamanio()).append('\n');
        texto.append("  Asignaturas:    ").append(asignaturas.tamanio()).append('\n');
        texto.append("  Matriculas:     ").append(matriculas.tamanio()).append('\n');
        texto.append("  Prerrequisitos: ").append(prerequisitos.tamanio()).append('\n');
        texto.append("Errores detectados:   ").append(errores.tamanio()).append('\n');
        for (Nodo<ConteoError> actual = stats.getCabeza(); actual != null; actual = actual.siguiente) {
            texto.append("  - ").append(actual.dato).append('\n');
        }
        return texto.toString();
    }
}
