package etl;

import estructuras.ArbolBST;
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
 * Desencola cada registro extraido, lo valida y normaliza. Los registros validos
 * se insertan en listas enlazadas y los invalidos se apilan en la pila de
 * errores con su motivo. Todas las estructuras usadas son propias del proyecto.
 */
public class Transform {

    private static final String ARCHIVO_ESTUDIANTES = "estudiantes.csv";
    private static final String ARCHIVO_ASIGNATURAS = "asignaturas.csv";
    private static final String ARCHIVO_MATRICULAS = "matriculas.csv";
    private static final String ARCHIVO_PRERREQUISITOS = "prerrequisitos.csv";

    /** Numero decimal simple (8, 8.5, -1.25). Rechaza 8.5f, 1e0, 0x1p3 o NaN, que Java si acepta. */
    private static final String NUMERO_DECIMAL = "-?\\d+(\\.\\d+)?";

    /** Registros validos de cada archivo. */
    private final ListaEnlazada<Estudiante> estudiantes = new ListaEnlazada<>();
    private final ListaEnlazada<Asignatura> asignaturas = new ListaEnlazada<>();
    private final ListaEnlazada<Matricula> matriculas = new ListaEnlazada<>();
    private final ListaEnlazada<Prerequisito> prerequisitos = new ListaEnlazada<>();

    /** Pila de errores: el ultimo error detectado queda en la cima. */
    private final Pila<ErrorETL> errores = new Pila<>();

    /** Cantidad de errores por motivo (ej. DUPLICADO: 1). */
    private final ListaEnlazada<ConteoError> stats = new ListaEnlazada<>();

    /** Total de registros desencolados, validos o no. */
    private int procesados;

    /** Estudiantes que el usuario agrego o elimino despues del ETL (no pasaron por la cola). */
    private int insertados;
    private int eliminados;

    /*
     * Indices para detectar duplicados y validar referencias. Son arboles BST propios:
     * buscar en una lista costaria O(n) por registro (O(n^2) en total, unos 45 s con
     * 80 000 estudiantes); en el BST cuesta O(log n) si los IDs llegan desordenados.
     */
    private final ArbolBST<String, Boolean> idsRegistrados = new ArbolBST<>();
    private final ArbolBST<String, Boolean> codigosRegistrados = new ArbolBST<>();

    /** Claves "estudiante|asignatura|periodo" y "origen|dependiente" ya aceptadas. */
    private final ArbolBST<String, Boolean> matriculasRegistradas = new ArbolBST<>();
    private final ArbolBST<String, Boolean> relacionesRegistradas = new ArbolBST<>();

    // ------------------------------------------------------------------
    // Metodos auxiliares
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

    /** Normaliza y pone en mayuscula la primera letra de cada palabra: "ana  vera" -> "Ana Vera". */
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

    /**
     * Revisa que la fila tenga exactamente las columnas esperadas. Si sobran (por ejemplo,
     * un nombre con coma y sin comillas corre las columnas) o faltan, apila el error con el
     * primer campo de la fila para poder ubicarla.
     */
    private boolean columnasCorrectas(String archivo, String[] campos, int esperadas) {
        if (campos.length == esperadas) {
            return true;
        }
        String identificador = normalizar(campos[0]).isEmpty() ? "?" : normalizar(campos[0]);
        if (campos.length < esperadas) {
            registrarError(archivo, identificador, "DATOS_INCOMPLETOS", "Se requieren " + esperadas + " campos");
        } else {
            registrarError(archivo, identificador, "COLUMNAS_DE_MAS",
                    "Se esperaban " + esperadas + " campos y llegaron " + campos.length);
        }
        return false;
    }

    /** Busca un estudiante valido por ID en el indice BST. */
    private boolean existeEstudiante(String id) {
        return idsRegistrados.contiene(id);
    }

    /** Busca una asignatura valida por codigo en el indice BST. */
    private boolean existeAsignatura(String codigo) {
        return codigosRegistrados.contiene(codigo);
    }

    // ------------------------------------------------------------------
    // Transformacion por archivo
    // ------------------------------------------------------------------

    /**
     * Valida estudiantes. Formato: id, nombres, apellidos, edad, carrera, semestre, promedio.
     * El ID se registra solo cuando el registro paso todas las validaciones; asi una
     * primera aparicion invalida no bloquea una segunda aparicion correcta.
     */
    public void estudiantes(Cola<String[]> colaRegistros) {
        while (!colaRegistros.estaVacia()) {
            String[] campos = colaRegistros.desencolar();
            procesados++;

            if (!columnasCorrectas(ARCHIVO_ESTUDIANTES, campos, 7)) {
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

            if (!campos[6].trim().matches(NUMERO_DECIMAL)) {
                registrarError(ARCHIVO_ESTUDIANTES, id, "FORMATO_NUMERICO", "Promedio con formato invalido (ej. 8.50)");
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

            idsRegistrados.insertar(id, true);
            estudiantes.insertarFinal(
                    new Estudiante(id, nombres, apellidos, edad, carrera, semestre, promedio));
        }
    }

    /** Valida asignaturas. Formato: codigo, nombre, nivel, creditos. */
    public void asignaturas(Cola<String[]> colaRegistros) {
        while (!colaRegistros.estaVacia()) {
            String[] campos = colaRegistros.desencolar();
            procesados++;

            if (!columnasCorrectas(ARCHIVO_ASIGNATURAS, campos, 4)) {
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

            codigosRegistrados.insertar(codigo, true);
            asignaturas.insertarFinal(new Asignatura(codigo, nombre, nivel, creditos));
        }
    }

    /**
     * Valida matriculas. Formato: estudiante, asignatura, periodo, estado.
     * Requiere que estudiantes y asignaturas ya esten transformados.
     */
    public void matriculas(Cola<String[]> colaRegistros) {
        while (!colaRegistros.estaVacia()) {
            String[] campos = colaRegistros.desencolar();
            procesados++;

            if (!columnasCorrectas(ARCHIVO_MATRICULAS, campos, 4)) {
                continue;
            }

            String idEstudiante = normalizar(campos[0]);
            String codigoAsignatura = normalizar(campos[1]).toUpperCase();
            String periodo = normalizar(campos[2]).toUpperCase();
            String estado = normalizar(campos[3]).toUpperCase();

            if (idEstudiante.isEmpty() || codigoAsignatura.isEmpty() || periodo.isEmpty() || estado.isEmpty()) {
                registrarError(ARCHIVO_MATRICULAS, idEstudiante.isEmpty() ? "?" : idEstudiante,
                        "CAMPO_OBLIGATORIO", "Campo vacio");
                continue;
            }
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

            matriculasRegistradas.insertar(clave, true);
            matriculas.insertarFinal(new Matricula(idEstudiante, codigoAsignatura, periodo, estado));
        }
    }

    /**
     * Valida prerrequisitos. Formato: asignatura_origen, asignatura_dependiente.
     * Cada relacion valida sera luego una arista del grafo.
     */
    public void prerequisitos(Cola<String[]> colaRegistros) {
        while (!colaRegistros.estaVacia()) {
            String[] campos = colaRegistros.desencolar();
            procesados++;

            if (!columnasCorrectas(ARCHIVO_PRERREQUISITOS, campos, 2)) {
                continue;
            }

            String origen = normalizar(campos[0]).toUpperCase();
            String dependiente = normalizar(campos[1]).toUpperCase();

            if (origen.isEmpty() || dependiente.isEmpty()) {
                registrarError(ARCHIVO_PRERREQUISITOS, origen.isEmpty() ? "?" : origen, "CAMPO_OBLIGATORIO", "Campo vacio");
                continue;
            }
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

            relacionesRegistradas.insertar(clave, true);
            prerequisitos.insertarFinal(new Prerequisito(origen, dependiente));
        }
    }

    // ------------------------------------------------------------------
    // Estadisticas
    // ------------------------------------------------------------------

    /** Agrega a la lista un estudiante validado fuera del ETL (insercion manual). No cuenta como procesado por la cola. */
    public void agregarEstudianteValidado(Estudiante estudiante) {
        insertados++;
        idsRegistrados.insertar(estudiante.getId(), true);
        estudiantes.insertarFinal(estudiante);
    }

    /**
     * Quita un estudiante de la lista de validos (se usa al eliminarlo del BST) junto con
     * sus matriculas, para que Load no exporte matriculas de un estudiante que ya no existe.
     *
     * @return cantidad de matriculas eliminadas, o -1 si el estudiante no estaba
     */
    public int quitarEstudiante(Estudiante estudiante) {
        if (!estudiantes.eliminar(estudiante)) {
            return -1;
        }
        idsRegistrados.eliminar(estudiante.getId());
        eliminados++;

        int quitadas = 0;
        Nodo<Matricula> actual = matriculas.getCabeza();
        while (actual != null) {
            Matricula matricula = actual.dato;
            actual = actual.siguiente;
            if (matricula.getEstudiante().equals(estudiante.getId())) {
                matriculas.eliminar(matricula);
                matriculasRegistradas.eliminar(matricula.getEstudiante() + "|" + matricula.getAsignatura()
                        + "|" + matricula.getPeriodo());
                quitadas++;
            }
        }
        return quitadas;
    }

    public ListaEnlazada<Estudiante> getEstudiantes() {
        return estudiantes;
    }

    public ListaEnlazada<Asignatura> getAsignaturas() {
        return asignaturas;
    }

    public ListaEnlazada<Matricula> getMatriculas() {
        return matriculas;
    }

    public ListaEnlazada<Prerequisito> getPrerequisitos() {
        return prerequisitos;
    }

    public Pila<ErrorETL> getErrores() {
        return errores;
    }

    public ListaEnlazada<ConteoError> getEstadisticas() {
        return stats;
    }
    
    /** Cuantos errores hay de un motivo concreto (0 si no hay ninguno). */
    public int getCantidadErrores(String motivo) {
    for (Nodo<ConteoError> actual = stats.getCabeza(); actual != null; actual = actual.siguiente) {
        if (actual.dato.getMotivo().equals(motivo)) {
            return actual.dato.getCantidad();
        }
    }
    return 0;
}

    /** Total de registros desencolados (validos + invalidos). */
    public int getProcesados() {
        return procesados;
    }

    /** Total de registros validos en las cuatro listas. */
    public int getValidos() {
        return estudiantes.tamanio() + asignaturas.tamanio()
                + matriculas.tamanio() + prerequisitos.tamanio();
    }

    /** Resumen legible del proceso, usado por el menu y por el reporte. */
    public String resumen() {
        StringBuilder texto = new StringBuilder();
        texto.append("Registros procesados: ").append(procesados).append('\n');
        texto.append("Registros validos:    ").append(getValidos()).append('\n');
        texto.append("  Estudiantes:    ").append(estudiantes.tamanio()).append('\n');
        texto.append("  Asignaturas:    ").append(asignaturas.tamanio()).append('\n');
        texto.append("  Matriculas:     ").append(matriculas.tamanio()).append('\n');
        texto.append("  Prerrequisitos: ").append(prerequisitos.tamanio()).append('\n');
        if (insertados > 0) {
            texto.append("Insertados por el usuario:  ").append(insertados).append('\n');
        }
        if (eliminados > 0) {
            texto.append("Eliminados por el usuario:  ").append(eliminados).append('\n');
        }
        texto.append("Errores detectados:   ").append(errores.tamanio()).append('\n');
        for (Nodo<ConteoError> actual = stats.getCabeza(); actual != null; actual = actual.siguiente) {
            texto.append("  - ").append(actual.dato).append('\n');
        }
        return texto.toString();
    }
}

// Revision de reglas de transformacion y control de errores ETL.
