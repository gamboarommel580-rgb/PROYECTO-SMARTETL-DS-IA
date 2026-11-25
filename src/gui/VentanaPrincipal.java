package gui;

import algoritmos.DFS;
import algoritmos.ResultadoRecorrido;
import app.ReporteTecnico;
import app.SistemaSmartETL;
import estructuras.ArbolBST;
import estructuras.Cola;
import estructuras.Grafo;
import estructuras.ListaEnlazada;
import estructuras.Nodo;
import estructuras.Pila;
import estructuras.Vertice;
import etl.Transform;
import ia.AnalizadorIA;
import ia.Diagrama;
import ia.GeneradorDocumentacion;
import ia.GeneradorFlujograma;
import ia.VisorDiagramas;
import model.ErrorETL;
import model.Estudiante;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Interfaz grafica de SmartETL-DS + IA.
 *
 * Usa la misma fachada (SistemaSmartETL) que el menu de consola, asi que solo se
 * encarga de mostrar: tablas para el ETL, el BST y el grafo dibujados, la animacion
 * de BFS/DFS paso a paso y los resultados de la capa de IA.
 */
@SuppressWarnings({"serial", "this-escape"})
public class VentanaPrincipal extends JFrame {

    private final SistemaSmartETL sistema;

    // Pestana ETL
    /** Controles que se bloquean mientras corre el ETL, para no lanzarlo dos veces ni cambiar el dataset. */
    private JButton btnEjecutarEtl;
    private JButton btnVerCola;
    private JComboBox<String> cmbDatasetEtl;
    private boolean etlEnCurso;

    private final JLabel lblProcesados = new JLabel("-");
    private final JLabel lblValidos = new JLabel("-");
    private final JLabel lblErrores = new JLabel("-");
    private final DefaultTableModel modeloEstudiantes = modelo("ID", "Nombres", "Apellidos", "Edad", "Semestre", "Promedio");
    private final DefaultTableModel modeloErrores = modelo("Cima", "Motivo", "Archivo", "Registro", "Detalle");
    private final JTextArea txtResumen = Tema.areaTexto();

    // Pestana busqueda y ordenamiento
    private final JTextArea txtAlgoritmos = Tema.areaTexto();

    // Pestana arbol
    private final PanelArbol panelArbol = new PanelArbol();
    private final JTextArea txtArbol = Tema.areaTexto();

    // Pestana grafo
    private final PanelGrafo panelGrafo = new PanelGrafo();
    private final JTextArea txtGrafo = Tema.areaTexto();
    private final JComboBox<String> cmbOrigen = new JComboBox<>();
    private final JComboBox<String> cmbDestino = new JComboBox<>();
    private Timer animacion;

    // Pestana IA
    private final JTextArea txtIA = Tema.areaTexto();

    /** Recibe el sistema para compartir los datos con el menu de consola. */
    public VentanaPrincipal(SistemaSmartETL sistema) {
        super("SmartETL-DS + IA  |  Estructuras de Datos - UTA");
        this.sistema = sistema;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1180, 760);
        setLocationRelativeTo(null);

        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setBackground(Tema.PRIMARIO);
        encabezado.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        JLabel titulo = new JLabel("SmartETL-DS + IA");
        titulo.setFont(Tema.TITULO);
        titulo.setForeground(java.awt.Color.WHITE);
        JLabel subtitulo = new JLabel("Sistema academico: ETL, listas, pila, cola, BST, grafos e IA   |   Modo IA: "
                + (AnalizadorIA.apiConfigurada()
                ? AnalizadorIA.nombreProveedor() + " (" + AnalizadorIA.modelo() + ")" : "local"));
        subtitulo.setForeground(new java.awt.Color(0xD6EAF8));
        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(subtitulo, BorderLayout.EAST);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.setFont(Tema.NEGRITA);
        pestanas.addTab("1. ETL", crearPestanaEtl());
        pestanas.addTab("2. Busqueda y ordenamiento", crearPestanaAlgoritmos());
        pestanas.addTab("3. Arbol BST", crearPestanaArbol());
        pestanas.addTab("4. Grafo BFS / DFS", crearPestanaGrafo());
        pestanas.addTab("5. Inteligencia Artificial", crearPestanaIA());

        getContentPane().setBackground(Tema.FONDO);
        add(encabezado, BorderLayout.NORTH);
        add(pestanas, BorderLayout.CENTER);

        // Si el ETL ya se ejecuto desde la consola, se muestran esos mismos datos
        if (sistema.etlListo()) {
            txtResumen.setText(sistema.getTransformacion().resumen());
            refrescarVistas();
        }
    }

    // ------------------------------------------------------------------
    // 1. ETL
    // ------------------------------------------------------------------

    private JPanel crearPestanaEtl() {
        JButton btnEjecutar = Tema.boton("Ejecutar ETL completo");
        JButton btnCola = Tema.boton("Ver cola de extraccion");
        JComboBox<String> cmbDataset = new JComboBox<>(new String[]{
                "Dataset base (17 estudiantes)", "Dataset masivo (80 000 estudiantes ficticios)"});
        cmbDataset.addActionListener(e -> {
            if (etlEnCurso) {
                return;   // no se cambia de dataset mientras se procesan los datos
            }
            txtResumen.setText(cmbDataset.getSelectedIndex() == 1
                    ? "Preparando el dataset masivo (la primera vez tarda unos segundos)...\n" : "");
            txtResumen.append(sistema.usarDataset(cmbDataset.getSelectedIndex() == 1, 80000));
        });
        btnEjecutar.addActionListener(e -> ejecutarEtl());
        btnCola.addActionListener(e -> txtResumen.setText(sistema.vistaPreviaCola()
                + "\nPresione 'Ejecutar ETL completo' para desencolar y transformar."));
        btnEjecutarEtl = btnEjecutar;
        btnVerCola = btnCola;
        cmbDatasetEtl = cmbDataset;

        JPanel tarjetas = new JPanel(new GridLayout(1, 3, 12, 0));
        tarjetas.setOpaque(false);
        tarjetas.add(Tema.tarjeta(lblProcesados, "Registros procesados", Tema.ACENTO));
        tarjetas.add(Tema.tarjeta(lblValidos, "Registros validos (listas)", Tema.VISITADO));
        tarjetas.add(Tema.tarjeta(lblErrores, "Errores (pila)", Tema.ERROR));

        JPanel arriba = new JPanel(new BorderLayout(0, 10));
        arriba.setOpaque(false);
        arriba.add(fila(cmbDataset, btnEjecutar, btnCola), BorderLayout.NORTH);
        arriba.add(tarjetas, BorderLayout.CENTER);

        JSplitPane tablas = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                conTitulo("Estudiantes validos (lista enlazada)", new JScrollPane(tabla(modeloEstudiantes))),
                conTitulo("Pila de errores (cima primero)", new JScrollPane(tabla(modeloErrores))));
        tablas.setResizeWeight(0.55);

        JSplitPane centro = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tablas,
                conTitulo("Resumen", new JScrollPane(txtResumen)));
        centro.setResizeWeight(0.68);

        return pestana(arriba, centro);
    }

    /**
     * Ejecuta el ETL en un hilo aparte (SwingWorker) para que la ventana no se congele
     * cuando el dataset tiene decenas de miles de registros.
     */
    private void ejecutarEtl() {
        if (etlEnCurso) {
            return;
        }
        etlEnCurso = true;
        btnEjecutarEtl.setEnabled(false);
        btnVerCola.setEnabled(false);
        cmbDatasetEtl.setEnabled(false);
        txtResumen.setText("Procesando " + sistema.getCarpetaDatos() + "/ ...");
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR));
        long inicio = System.nanoTime();
        new javax.swing.SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return sistema.ejecutarEtlCompleto();
            }

            @Override
            protected void done() {
                setCursor(java.awt.Cursor.getDefaultCursor());
                etlEnCurso = false;
                btnEjecutarEtl.setEnabled(true);
                btnVerCola.setEnabled(true);
                cmbDatasetEtl.setEnabled(true);
                try {
                    txtResumen.setText(get() + String.format("%nTiempo: %.2f s", (System.nanoTime() - inicio) / 1e9));
                    refrescarVistas();
                } catch (Exception ex) {
                    txtResumen.setText("Error al ejecutar el ETL: " + ex.getMessage());
                }
            }
        }.execute();
    }

    /** Actualiza solo los contadores de la pestana ETL. */
    private void actualizarTarjetas() {
        Transform t = sistema.getTransformacion();
        lblProcesados.setText(String.valueOf(t.getProcesados()));
        lblValidos.setText(String.valueOf(t.getValidos()));
        lblErrores.setText(String.valueOf(t.getErrores().tamanio()));
    }

    /** Actualiza tarjetas, tablas, arbol y grafo con el estado actual del sistema. */
    private void refrescarVistas() {
        Transform t = sistema.getTransformacion();
        actualizarTarjetas();

        // Las filas se arman primero en un arreglo y se cargan de una sola vez:
        // agregar 80 000 filas una por una haria que la tabla se redibuje 80 000 veces
        Object[][] filasEstudiantes = new Object[t.getEstudiantes().tamanio()][];
        int i = 0;
        for (Nodo<Estudiante> n = t.getEstudiantes().getCabeza(); n != null; n = n.siguiente) {
            Estudiante e = n.dato;
            filasEstudiantes[i++] = new Object[]{e.getId(), e.getNombres(), e.getApellidos(),
                    e.getEdad(), e.getSemestre(), e.getPromedio()};
        }
        modeloEstudiantes.setDataVector(filasEstudiantes,
                new Object[]{"ID", "Nombres", "Apellidos", "Edad", "Semestre", "Promedio"});

        // Para listar la pila sin perderla: se pasa a una auxiliar y luego se restaura
        Object[][] filasErrores = new Object[t.getErrores().tamanio()][];
        Pila<ErrorETL> auxiliar = new Pila<>();
        int posicion = 0;
        while (!t.getErrores().estaVacia()) {
            ErrorETL error = t.getErrores().desapilar();
            filasErrores[posicion] = new Object[]{posicion + 1, error.getMotivo(), error.getFuente(),
                    error.getIdentificador(), error.getDetalle()};
            posicion++;
            auxiliar.apilar(error);
        }
        while (!auxiliar.estaVacia()) {
            t.getErrores().apilar(auxiliar.desapilar());
        }
        modeloErrores.setDataVector(filasErrores, new Object[]{"Cima", "Motivo", "Archivo", "Registro", "Detalle"});

        actualizarArbol(null);
        sistema.construirGrafo();
        cargarComboAsignaturas();
        panelGrafo.mostrar(sistema.getGrafo());
        txtGrafo.setText(sistema.conexiones(null));
    }

    // ------------------------------------------------------------------
    // 2. Busqueda y ordenamiento
    // ------------------------------------------------------------------

    private JPanel crearPestanaAlgoritmos() {
        JTextField txtId = new JTextField("0000000003", 12);
        JButton btnBuscar = Tema.boton("Comparar busquedas");
        btnBuscar.addActionListener(e -> {
            if (verificarEtl()) {
                txtAlgoritmos.setText(sistema.buscar(txtId.getText().trim()));
            }
        });

        JComboBox<String> cmbAlgoritmo = new JComboBox<>(new String[]{"Bubble Sort", "Insertion Sort", "Selection Sort", "Merge Sort"});
        JComboBox<String> cmbCriterio = new JComboBox<>(new String[]{"ID", "Apellido", "Promedio", "Codigo de asignatura"});
        JButton btnOrdenar = Tema.boton("Ordenar");
        btnOrdenar.addActionListener(e -> {
            if (verificarEtl()) {
                txtAlgoritmos.setText(sistema.ordenar(cmbAlgoritmo.getSelectedIndex() + 1,
                        cmbCriterio.getSelectedIndex() + 1));
            }
        });

        JButton btnComparar = Tema.boton("Comparar con 100 / 1000 / 5000 registros");
        btnComparar.addActionListener(e -> txtAlgoritmos.setText(sistema.compararAlgoritmos()));

        JPanel controles = new JPanel(new GridLayout(3, 1, 0, 6));
        controles.setOpaque(false);
        controles.add(fila(new JLabel("ID:"), txtId, btnBuscar));
        controles.add(fila(new JLabel("Algoritmo:"), cmbAlgoritmo, new JLabel("Criterio:"), cmbCriterio, btnOrdenar));
        controles.add(fila(btnComparar));

        txtAlgoritmos.setLineWrap(false);
        return pestana(controles, conTitulo("Resultado", new JScrollPane(txtAlgoritmos)));
    }

    // ------------------------------------------------------------------
    // 3. Arbol BST
    // ------------------------------------------------------------------

    private JPanel crearPestanaArbol() {
        JTextField txtId = new JTextField(12);
        JButton btnBuscar = Tema.boton("Buscar");
        JButton btnInsertar = Tema.boton("Insertar");
        JButton btnEliminar = Tema.boton("Eliminar");
        JComboBox<String> cmbRecorrido = new JComboBox<>(new String[]{"InOrden", "PreOrden", "PostOrden"});
        JButton btnRecorrer = Tema.boton("Recorrer");

        btnBuscar.addActionListener(e -> {
            if (verificarEtl()) {
                String id = txtId.getText().trim();
                if (id.isEmpty()) {
                    txtArbol.setText("Escriba un ID, por ejemplo 0000000003.");
                    return;
                }
                txtArbol.setText(sistema.buscarEnArbol(id));
                actualizarArbol(id);
            }
        });
        btnInsertar.addActionListener(e -> insertarEstudiante());
        btnEliminar.addActionListener(e -> {
            if (verificarEtl()) {
                String id = txtId.getText().trim();
                if (id.isEmpty()) {
                    txtArbol.setText("Escriba el ID que quiere eliminar.");
                    return;
                }
                String resultado = sistema.eliminarDelArbol(id);
                actualizarArbol(null);
                txtArbol.setText(resultado + "\n" + sistema.alturaYNodos());
                actualizarTarjetas();
            }
        });
        btnRecorrer.addActionListener(e -> {
            if (verificarEtl()) {
                txtArbol.setText(sistema.recorrido(cmbRecorrido.getSelectedIndex() + 1));
            }
        });

        JPanel controles = fila(new JLabel("ID:"), txtId, btnBuscar, btnInsertar, btnEliminar,
                new JLabel("   Recorrido:"), cmbRecorrido, btnRecorrer);

        JSplitPane centro = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                conTitulo("Arbol (se muestran los ultimos 4 digitos del ID)", panelArbol),
                conTitulo("Detalle", new JScrollPane(txtArbol)));
        centro.setResizeWeight(0.7);
        return pestana(controles, centro);
    }

    private void insertarEstudiante() {
        if (!verificarEtl()) {
            return;
        }
        String[] etiquetas = {"ID (10 digitos)", "Nombres", "Apellidos", "Edad", "Carrera", "Semestre", "Promedio"};
        JTextField[] campos = new JTextField[etiquetas.length];
        JPanel formulario = new JPanel(new GridLayout(etiquetas.length, 2, 6, 6));
        for (int i = 0; i < etiquetas.length; i++) {
            campos[i] = new JTextField(i == 4 ? "Ingenieria de Software" : "");
            formulario.add(new JLabel(etiquetas[i]));
            formulario.add(campos[i]);
        }
        int opcion = JOptionPane.showConfirmDialog(this, formulario, "Insertar estudiante",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) {
            return;
        }
        String[] valores = new String[campos.length];
        for (int i = 0; i < campos.length; i++) {
            valores[i] = campos[i].getText();
        }
        txtArbol.setText(sistema.insertarEstudiante(valores));
        actualizarArbol(valores[0].trim());
        actualizarTarjetas();
    }

    private void actualizarArbol(String idResaltado) {
        ArbolBST<String, Estudiante> arbol = sistema.getArbol();
        panelArbol.mostrar(arbol, idResaltado == null || arbol == null ? null : arbol.caminoDeBusqueda(idResaltado));
        if (idResaltado == null && arbol != null) {
            txtArbol.setText(sistema.alturaYNodos());
        }
    }

    // ------------------------------------------------------------------
    // 4. Grafo
    // ------------------------------------------------------------------

    private JPanel crearPestanaGrafo() {
        JButton btnBfs = Tema.boton("BFS (cola)");
        JButton btnDfs = Tema.boton("DFS (pila)");
        JButton btnRuta = Tema.boton("Buscar ruta");
        JButton btnCiclo = Tema.boton("Detectar ciclos");
        JButton btnPrueba = Tema.boton("Probar grafo con ciclo");

        btnBfs.addActionListener(e -> animar(true));
        btnDfs.addActionListener(e -> animar(false));
        btnRuta.addActionListener(e -> {
            if (verificarEtl()) {
                detenerAnimacion();
                String origen = (String) cmbOrigen.getSelectedItem();
                String destino = (String) cmbDestino.getSelectedItem();
                txtGrafo.setText(sistema.ruta(origen, destino) + "\n" + sistema.conexiones(destino));
                panelGrafo.limpiarMarcas();
                panelGrafo.resaltarCamino(algoritmos.BFS.ruta(sistema.getGrafo(), origen, destino), Tema.ACTUAL);
            }
        });
        btnCiclo.addActionListener(e -> {
            if (verificarEtl()) {
                detenerAnimacion();
                panelGrafo.mostrar(sistema.getGrafo());
                ListaEnlazada<String> ciclo = sistema.detectarCiclo();
                txtGrafo.setText(ciclo.estaVacia()
                        ? "No hay dependencias circulares: existe un orden valido para cursar la malla.\n"
                        + "Use 'Probar grafo con ciclo' para ver la deteccion con el archivo de prueba."
                        : "Ciclo: " + SistemaSmartETL.unir(ciclo, " -> "));
                panelGrafo.resaltarCamino(ciclo, Tema.ERROR);
            }
        });
        btnPrueba.addActionListener(e -> {
            detenerAnimacion();
            Grafo<String> prueba = sistema.grafoDePruebaConCiclo();
            ListaEnlazada<String> ciclo = DFS.detectarCiclo(prueba);
            panelGrafo.mostrar(prueba);
            panelGrafo.resaltarCamino(ciclo, Tema.ERROR);
            txtGrafo.setText("Grafo de prueba: " + SistemaSmartETL.RUTA_CICLO + "\n\n" + prueba.conexiones()
                    + "\nCiclo detectado con DFS (tres colores): " + SistemaSmartETL.unir(ciclo, " -> ")
                    + "\n\nPresione 'Detectar ciclos' para volver al grafo real.");
        });

        JPanel controles = new JPanel(new GridLayout(2, 1, 0, 6));
        controles.setOpaque(false);
        controles.add(fila(new JLabel("Origen:"), cmbOrigen, btnBfs, btnDfs,
                new JLabel("  Destino:"), cmbDestino, btnRuta));
        controles.add(fila(btnCiclo, btnPrueba,
                new JLabel("   Verde: visitado   Naranja: actual   Rojo: ciclo")));

        JSplitPane centro = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                conTitulo("Malla curricular (A -> B: A es prerrequisito de B)", panelGrafo),
                conTitulo("Traza paso a paso", new JScrollPane(txtGrafo)));
        centro.setResizeWeight(0.65);
        return pestana(controles, centro);
    }

    private void cargarComboAsignaturas() {
        cmbOrigen.removeAllItems();
        cmbDestino.removeAllItems();
        Grafo<String> grafo = sistema.getGrafo();
        for (Nodo<Vertice<String>> v = grafo.getVertices().getCabeza(); v != null; v = v.siguiente) {
            cmbOrigen.addItem(v.dato.getDato());
            cmbDestino.addItem(v.dato.getDato());
        }
        cmbDestino.setSelectedIndex(cmbDestino.getItemCount() - 1);
    }

    /** Reproduce la traza del recorrido: cada 0,8 s avanza un paso y colorea los vertices. */
    private void animar(boolean esBfs) {
        if (!verificarEtl()) {
            return;
        }
        detenerAnimacion();
        panelGrafo.mostrar(sistema.getGrafo());
        String origen = (String) cmbOrigen.getSelectedItem();
        ResultadoRecorrido<String> resultado = esBfs ? sistema.bfs(origen) : sistema.dfs(origen);

        ListaEnlazada<String> pasos = resultado.getTraza();
        ListaEnlazada<String> orden = resultado.getOrden();
        txtGrafo.setText(resultado.getAlgoritmo() + " desde " + origen + "\n\n");
        int[] paso = {0};
        int[] visitadosHastaAhora = {0};

        animacion = new Timer(800, e -> {
            if (paso[0] >= pasos.tamanio()) {
                detenerAnimacion();
                panelGrafo.marcarRecorrido(orden, null);
                txtGrafo.append("\nOrden de visita: " + resultado.ordenComoTexto());
                return;
            }
            String texto = pasos.obtener(paso[0]);
            if (texto.contains("visitar")) {
                visitadosHastaAhora[0]++;
            }
            ListaEnlazada<String> visitados = new ListaEnlazada<>();
            String actual = null;
            Nodo<String> n = orden.getCabeza();
            for (int i = 0; i < visitadosHastaAhora[0] && n != null; i++, n = n.siguiente) {
                if (i == visitadosHastaAhora[0] - 1) {
                    actual = n.dato;
                } else {
                    visitados.insertarFinal(n.dato);
                }
            }
            panelGrafo.marcarRecorrido(visitados, actual);
            txtGrafo.append((paso[0] + 1) + ". " + texto + "\n");
            paso[0]++;
        });
        animacion.start();
    }

    private void detenerAnimacion() {
        if (animacion != null) {
            animacion.stop();
        }
    }

    // ------------------------------------------------------------------
    // 5. Inteligencia Artificial
    // ------------------------------------------------------------------

    private JPanel crearPestanaIA() {
        JButton btnArbol = Tema.boton("Explicar arbol");
        JButton btnGrafo = Tema.boton("Explicar grafo");
        JButton btnErrores = Tema.boton("Analizar errores ETL");
        JButton btnFlujogramas = Tema.boton("Ver flujogramas en el navegador");
        JButton btnDocumentacion = Tema.boton("Generar documentacion y reporte");

        btnArbol.addActionListener(e -> {
            if (verificarEtl()) {
                mostrarRespuesta(AnalizadorIA.explicarArbol(sistema.getArbol()));
            }
        });
        btnGrafo.addActionListener(e -> {
            if (verificarEtl()) {
                mostrarRespuesta(AnalizadorIA.explicarGrafo(sistema.getGrafo(), sistema.detectarCiclo()));
            }
        });
        btnErrores.addActionListener(e -> {
            if (verificarEtl()) {
                mostrarRespuesta(AnalizadorIA.analizarErrores(sistema.getTransformacion()));
            }
        });
        btnFlujogramas.addActionListener(e -> abrirFlujogramas());
        btnDocumentacion.addActionListener(e -> {
            if (!verificarEtl()) {
                return;
            }
            try {
                Path doc = GeneradorDocumentacion.generar(sistema.getTransformacion(), sistema.getArbol(),
                        sistema.getGrafo(), "IS101");
                Path reporte = ReporteTecnico.generar(sistema);
                int evidencias = AnalizadorIA.copiarEvidencias(Path.of("docs", "evidencias_ia"));
                txtIA.setText("Generados:\n  " + doc.toAbsolutePath() + "\n  " + reporte.toAbsolutePath()
                        + "\n  output/diagramas/ (7 flujogramas + grafo)\n  output/ia/ (prompts y respuestas)"
                        + "\n  docs/evidencias_ia/ (" + evidencias + " evidencias, esta carpeta si se sube a GitHub)");
            } catch (IOException ex) {
                txtIA.setText("No se pudieron generar los archivos: " + ex.getMessage());
            }
        });

        JPanel controles = new JPanel(new GridLayout(2, 1, 0, 6));
        controles.setOpaque(false);
        controles.add(fila(btnArbol, btnGrafo, btnErrores));
        controles.add(fila(btnFlujogramas, btnDocumentacion));
        txtIA.setFont(Tema.NORMAL);
        txtIA.setText(AnalizadorIA.apiConfigurada()
                ? "IA conectada: " + AnalizadorIA.descripcion() + "."
                : AnalizadorIA.descripcion() + ": las explicaciones se calculan con la estructura real.\n"
                + "Para usar una API, copie .env.example como .env, ponga la clave (ANTHROPIC_API_KEY, o\n"
                + "IA_PROVEEDOR=openai con IA_URL, IA_MODELO e IA_CLAVE para Groq, OpenRouter o Mistral) y reinicie.");
        return pestana(controles, conTitulo("Respuesta", new JScrollPane(txtIA)));
    }

    private void mostrarRespuesta(AnalizadorIA.Respuesta respuesta) {
        txtIA.setText(respuesta.texto + "\n\n[" + respuesta.origen + "]\nEvidencia guardada en "
                + AnalizadorIA.CARPETA_EVIDENCIAS + "/");
    }

    private void abrirFlujogramas() {
        if (!verificarEtl()) {
            return;
        }
        try {
            ResultadoRecorrido<String> bfs = sistema.getUltimoBfs() != null ? sistema.getUltimoBfs() : sistema.bfs("IS101");
            ResultadoRecorrido<String> dfs = sistema.getUltimoDfs() != null ? sistema.getUltimoDfs() : sistema.dfs("IS101");
            Cola<String> cola = new Cola<>();
            cola.encolar("R01");
            cola.encolar("R02");
            cola.encolar("R03");
            Diagrama[] diagramas = {
                    GeneradorFlujograma.etl(sistema.getTransformacion()),
                    GeneradorFlujograma.cola(cola),
                    GeneradorFlujograma.pila(),
                    GeneradorFlujograma.lista(),
                    GeneradorFlujograma.bst(sistema.getArbol(), null),
                    GeneradorFlujograma.bfs(bfs),
                    GeneradorFlujograma.dfs(dfs),
                    GeneradorFlujograma.grafo(sistema.getGrafo(), sistema.detectarCiclo())
            };
            for (Diagrama d : diagramas) {
                d.guardar();
            }
            Path visor = VisorDiagramas.generar(diagramas);
            txtIA.setText("Flujogramas guardados en output/diagramas/ y en " + visor.toAbsolutePath());
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(visor.toAbsolutePath().toUri());
            }
        } catch (IOException | UnsupportedOperationException ex) {
            txtIA.setText("No se pudo abrir el navegador: " + ex.getMessage()
                    + "\nAbra manualmente output/diagramas/visor.html");
        }
    }

    // ------------------------------------------------------------------
    // Utilidades de construccion
    // ------------------------------------------------------------------

    private boolean verificarEtl() {
        if (etlEnCurso) {
            JOptionPane.showMessageDialog(this, "Espere a que termine el ETL.", "ETL en curso",
                    JOptionPane.INFORMATION_MESSAGE);
            return false;
        }
        if (!sistema.etlListo()) {
            JOptionPane.showMessageDialog(this, "Primero ejecute el ETL en la pestana 1.",
                    "Faltan datos", JOptionPane.INFORMATION_MESSAGE);
            return false;
        }
        return true;
    }

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    private static JTable tabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setFont(Tema.NORMAL);
        tabla.setRowHeight(24);
        tabla.getTableHeader().setFont(Tema.NEGRITA);
        tabla.setAutoCreateRowSorter(false);
        return tabla;
    }

    private static JPanel fila(java.awt.Component... componentes) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        panel.setOpaque(false);
        for (java.awt.Component c : componentes) {
            panel.add(c);
        }
        return panel;
    }

    private static JPanel conTitulo(String titulo, java.awt.Component contenido) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Tema.PANEL);
        panel.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        JLabel etiqueta = new JLabel(titulo);
        etiqueta.setFont(Tema.NEGRITA);
        etiqueta.setForeground(Tema.PRIMARIO);
        etiqueta.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        panel.add(etiqueta, BorderLayout.NORTH);
        panel.add(contenido, BorderLayout.CENTER);
        panel.setMinimumSize(new Dimension(200, 120));
        return panel;
    }

    private static JPanel pestana(java.awt.Component arriba, java.awt.Component centro) {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(Tema.FONDO);
        panel.setBorder(Tema.margen());
        panel.add(arriba, BorderLayout.NORTH);
        panel.add(centro, BorderLayout.CENTER);
        return panel;
    }

    /** Abre la ventana con un sistema nuevo. */
    public static void abrir() {
        abrir(new SistemaSmartETL());
    }

    /**
     * Abre la ventana compartiendo el sistema indicado.
     *
     * @return false si el equipo no tiene pantalla (por ejemplo, un servidor sin entorno grafico)
     */
    public static boolean abrir(SistemaSmartETL sistema) {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            System.out.println("Este equipo no tiene entorno grafico; use el menu de consola.");
            return false;
        }
        SwingUtilities.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());
                    }
                }
            } catch (Exception ignorada) {
                // Si Nimbus no esta disponible se usa el aspecto por defecto
            }
            new VentanaPrincipal(sistema).setVisible(true);
        });
        return true;
    }

    public static void main(String[] args) {
        abrir();
    }
}
