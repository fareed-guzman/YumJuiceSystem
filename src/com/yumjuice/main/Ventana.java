package com.yumjuice.main;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.yumjuice.controllers.Datos;
import com.yumjuice.controllers.SistemaYumJuice;
import com.yumjuice.exceptions.ReglaNegocioException;
import com.yumjuice.models.Asignacion;
import com.yumjuice.models.Ausencia;
import com.yumjuice.models.RangoHorario;
import com.yumjuice.models.SolicitudCobertura;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

public class Ventana {
    JPanel Ventana;
    private JTabbedPane tabbedPane1;
    private JTextField txtId;
    private JTextField txtNombre;
    private JTextField txtCargo;
    private JCheckBox chkEstado;
    private JButton btnRegistrarTrabajador;
    private JComboBox cmbTrabajador;
    private JComboBox cmbDia;
    private JTextField txtDesde;
    private JTextField txtHasta;
    private JButton btnagregarDisponibilidad;
    private JTextField txtFechaTurno;
    private JTextField txtInicio;
    private JTextField txtFin;
    private JTextField textField2;
    private JButton btnRegistrarTurno;
    private JTextField txtLunes;
    private JButton btnGenerar;
    private JButton btnConfirmar;
    private JButton btnLimpiar;
    private JTable tblPropuesta;
    private JTable tblTurnos;
    private JTextArea txtAvisos;
    private JLabel lblTurnosYEstado;
    private JTable tblTurno;
    private JPanel TRABAJADOR;
    private JLabel lblId;
    private JLabel lblNombre;
    private JLabel lblCargo;
    private JLabel lblEstado;
    private JPanel DISPONIBILIDAD;
    private JLabel lblTrabajador;
    private JLabel lblDia;
    private JLabel lblDesde;
    private JLabel lblHasta;
    private JPanel PROPUESTASEMANAL;
    private JLabel lblHorarios;
    private JLabel lblMensajes;
    private JPanel TURNO;
    private JLabel lblFecha;
    private JLabel lblInicio;
    private JLabel txtPersonal;
    private JPanel TURNOSYESTADO;
    private JTextField txtTrabajador;
    private JTextField txtFechaInicio;
    private JTextField txtFechaFin;
    private JComboBox cmbMotivo;
    private JComboBox cmbEstado;
    private JButton btnRegistrarAusencia;
    private JTable tblSolicitudesCobertura;
    private JScrollPane spSolicitudesCobertura;
    private JButton btnBuscarCandidatos;
    private JButton btnGenerarCobertura;
    private JLabel lblEstadoTexto;
    private JLabel lblEstadoCobertura;
    private JTable tblTurnosAfectados;
    private JScrollPane spTurnos;
    private JScrollPane spCandidatos;
    private JTable tblCandidatos;
    private JScrollPane spMensajes;
    private JTextArea txtAreaMensajes;
    private JTextArea txtAviso;

    private static final String[] Dias =
            {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};

    // STRICT: rechaza fechas que no existen (31/02) en vez de ajustarlas
    private static final DateTimeFormatter[] formatoFecha = {
            DateTimeFormatter.ofPattern("uuuu/M/d").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ofPattern("uuuu-M-d").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT)
    };

    private static final DateTimeFormatter FormatoHora = DateTimeFormatter.ofPattern("H:mm");

    // Integración: UNA sola instancia que reparte los mismos datos al Módulo 1 y al Módulo 2.
    // La fecha "hoy" se puede fijar con -Dyumjuice.hoy=2026-12-01
    private final SistemaYumJuice sistema =
            new SistemaYumJuice(LocalDate.parse(System.getProperty("yumjuice.hoy", LocalDate.now().toString())));

    private final DefaultTableModel modeloPropuesta = crearModelo(new String[]{"Fecha", "Trabajador", "Desde", "Hasta"});
    private final DefaultTableModel modeloTurnos =
            crearModelo(new String[]{"Turno", "Fecha", "Trabajador", "Inicio", "Fin", "Estado", "Cobertura"});
    private final DefaultTableModel modeloSolicitudes =
            crearModelo(new String[]{"Prioridad", "Turno", "Fecha", "Hueco", "Faltan"});
    private final DefaultTableModel modeloAfectados =
            crearModelo(new String[]{"Turno", "Fecha", "Horario", "Requeridos", "Faltan", "Ausentes", "Cobertura"});
    private final DefaultTableModel modeloCandidatos =
            crearModelo(new String[]{"Pos.", "Trabajador", "Cargo", "Horas semana"});

    // Semana de la propuesta que se está revisando (null = no hay propuesta activa)
    private LocalDate semanaPropuesta;
    // Última semana planificada (valor sugerido al generar)
    private LocalDate ultimaSemana;
    // Solicitudes mostradas en la tabla, en el mismo orden que sus filas
    private List<SolicitudCobertura> solicitudesMostradas = new ArrayList<>();
    // Candidatos mostrados y la solicitud a la que pertenecen
    private List<Trabajador> candidatosMostrados = new ArrayList<>();
    private SolicitudCobertura solicitudDeCandidatos;

    public Ventana() {

        for (String d : Dias) {
            cmbDia.addItem(d);
        }
        chkEstado.setSelected(true);
        lblEstadoCobertura.setText("-");

        // El .form no tiene tabla para la propuesta: se coloca junto al área de mensajes
        if (tblPropuesta == null) {
            tblPropuesta = new JTable();
            JScrollPane contenedor = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, txtAvisos);
            if (contenedor != null) {
                JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                        new JScrollPane(tblPropuesta), new JScrollPane(txtAvisos));
                division.setResizeWeight(0.6);
                contenedor.setViewportView(division);
            }
        }
        tblPropuesta.setModel(modeloPropuesta);
        tblTurno.setModel(modeloTurnos);
        tblSolicitudesCobertura.setModel(modeloSolicitudes);
        tblTurnosAfectados.setModel(modeloAfectados);
        tblCandidatos.setModel(modeloCandidatos);

        tblSolicitudesCobertura.getSelectionModel().addListSelectionListener(e -> {
            int fila = tblSolicitudesCobertura.getSelectedRow();
            if (!e.getValueIsAdjusting() && fila >= 0 && fila < solicitudesMostradas.size()) {
                lblEstadoCobertura.setText(sistema.datos().cobertura(solicitudesMostradas.get(fila).turno()).toString());
            }
        });

        // ===================== MÓDULO 1 =====================

        btnRegistrarTrabajador.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    Integer id = leerEntero(txtId.getText(), "Id");
                    if (id == null) return;

                    Trabajador t = sistema.planificador().registrarTrabajador(id, txtNombre.getText(), txtCargo.getText());
                    t.setActivo(chkEstado.isSelected());
                    cmbTrabajador.addItem(t);

                    txtId.setText("");
                    txtNombre.setText("");
                    txtCargo.setText("");
                    chkEstado.setSelected(true);

                    mensaje("Trabajador registrado: " + t.getNombre() + " (total: " + sistema.datos().trabajadores.size() + ")");
                } catch (ReglaNegocioException ex) {
                    mensaje("[" + ex.getCodigo() + "] " + ex.getMessage());
                }
            }
        });

        btnagregarDisponibilidad.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    int posDia = cmbDia.getSelectedIndex();
                    Trabajador t = (Trabajador) cmbTrabajador.getSelectedItem();

                    if (t == null) {
                        mensaje("Primero registra un trabajador y selecciónalo.");
                        return;
                    }
                    if (posDia == -1) {
                        mensaje("Selecciona un día.");
                        return;
                    }

                    LocalTime desde = leerHora(txtDesde.getText(), "Desde");
                    if (desde == null) return;
                    LocalTime hasta = leerHora(txtHasta.getText(), "Hasta");
                    if (hasta == null) return;

                    // Las reglas (horario del local, máximo 8 h, un rango por día) las valida el Módulo 1
                    RangoHorario rango = new RangoHorario(desde, hasta);
                    sistema.planificador().registrarDisponibilidad(t.getId(), DayOfWeek.of(posDia + 1), rango);

                    txtDesde.setText("");
                    txtHasta.setText("");
                    mensaje("Disponibilidad agregada: " + t.getNombre() + " | " + Dias[posDia] + " | " + hora(desde) + " - " + hora(hasta));
                } catch (ReglaNegocioException ex) {
                    mensaje("[" + ex.getCodigo() + "] " + ex.getMessage());
                }
            }
        });

        btnRegistrarTurno.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    LocalDate fecha = leerFecha(txtFechaTurno.getText());
                    if (fecha == null) return;
                    LocalTime inicio = leerHora(txtInicio.getText(), "Inicio");
                    if (inicio == null) return;
                    LocalTime fin = leerHora(txtFin.getText(), "Fin");
                    if (fin == null) return;
                    Integer requeridos = leerEntero(textField2.getText(), "Personal");
                    if (requeridos == null) return;

                    Turno nuevo = sistema.planificador().registrarTurno(sistema.datos().siguienteIdTurno(),
                            fecha, new RangoHorario(inicio, fin), requeridos);

                    txtFechaTurno.setText("");
                    txtInicio.setText("");
                    txtFin.setText("");
                    textField2.setText("");
                    actualizarTablas();
                    mensaje("Turno registrado: " + nuevo + " (" + diaDeLaSemana(fecha) + ") | requiere " + requeridos);

                    // Caso especial: asignación manual (la gerente decide, queda confirmada)
                    String idTexto = pedir("Id del trabajador para asignarlo manualmente a " + nuevo
                            + "\n(deja vacío para no asignar todavía):", "");
                    if (idTexto != null && !idTexto.trim().isEmpty()) {
                        Integer idTrabajador = leerEntero(idTexto, "Id del trabajador");
                        if (idTrabajador == null) return;
                        Asignacion a = sistema.planificador().asignarManual(nuevo.id(), idTrabajador);
                        actualizarTablas();
                        mensaje("Asignación manual confirmada: " + a);
                    }
                } catch (ReglaNegocioException ex) {
                    mensaje("[" + ex.getCodigo() + "] " + ex.getMessage());
                }
            }
        });

        btnGenerar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    if (sistema.datos().trabajadores.values().stream().allMatch(t -> t.getDisponibilidad().isEmpty())) {
                        mensaje("No hay disponibilidades registradas. Agrega al menos una.");
                        return;
                    }

                    LocalDate sugerida = (ultimaSemana != null) ? ultimaSemana : Datos.lunesDe(sistema.hoy());
                    String texto = pedir("Semana a planificar (cualquier fecha de esa semana, aaaa-mm-dd).\n"
                            + "Se toma el lunes correspondiente:", sugerida.toString());
                    if (texto == null) return;
                    LocalDate fecha = leerFecha(texto);
                    if (fecha == null) return;
                    LocalDate semana = Datos.lunesDe(fecha);

                    if (sistema.turnosDeSemana(semana).isEmpty()) {
                        if (!preguntar("No hay turnos en la semana del " + semana
                                + ".\n¿Crear un turno de apertura a cierre para cada día?")) return;
                        String req = pedir("Personal requerido por turno:", "1");
                        if (req == null) return;
                        Integer requeridos = leerEntero(req, "Personal requerido");
                        if (requeridos == null) return;
                        sistema.planificador().crearTurnosBase(semana, requeridos);
                    }

                    int nuevas = sistema.planificador().generarPropuesta(semana).size();
                    ultimaSemana = semana;
                    semanaPropuesta = semana;
                    actualizarTablas();

                    String resultado = "Propuesta de la semana del " + semana + ": " + nuevas + " asignación(es).";
                    List<String> alertas = sistema.alertas(semana);
                    if (!alertas.isEmpty()) {
                        resultado += "\nAvisos:";
                        for (String a : alertas) resultado += "\n - " + a;
                    }
                    resultado += "\nSi está bien, pulsa Confirmar.";
                    mensaje(resultado);
                } catch (ReglaNegocioException ex) {
                    mensaje("[" + ex.getCodigo() + "] " + ex.getMessage());
                }
            }
        });

        btnConfirmar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    int agregados = sistema.planificador().confirmarPropuesta();
                    LocalDate semana = semanaPropuesta;
                    semanaPropuesta = null;
                    actualizarTablas();

                    String texto = agregados + " asignación(es) confirmadas. Míralas en Turnos y Estado.";
                    if (semana != null) {
                        for (String a : sistema.alertas(semana)) texto += "\nAviso: " + a;
                    }
                    mensaje(texto);
                } catch (ReglaNegocioException ex) {
                    mensaje("[" + ex.getCodigo() + "] " + ex.getMessage());
                }
            }
        });

        btnLimpiar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sistema.planificador().descartarPropuesta();
                semanaPropuesta = null;
                actualizarTablas();
                if (txtAvisos != null) txtAvisos.setText("");
                System.out.println("Propuesta limpiada.");
            }
        });

        // ===================== MÓDULO 2 =====================

        btnRegistrarAusencia.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    Integer id = leerEntero(txtTrabajador.getText(), "ID Trabajador");
                    if (id == null) return;
                    LocalDate desde = leerFecha(txtFechaInicio.getText());
                    if (desde == null) return;
                    LocalDate hasta = leerFecha(txtFechaFin.getText());
                    if (hasta == null) return;
                    Ausencia.Motivo motivo = Ausencia.Motivo.valueOf((String) cmbMotivo.getSelectedItem());
                    Ausencia.Justificacion justificacion = Ausencia.Justificacion.valueOf((String) cmbEstado.getSelectedItem());

                    List<SolicitudCobertura> afectadas = sistema.cobertura()
                            .registrarAusencia(id, desde, hasta, null, motivo, justificacion, null);

                    txtTrabajador.setText("");
                    txtFechaInicio.setText("");
                    txtFechaFin.setText("");
                    actualizarTablas();

                    String nombre = sistema.datos().trabajador(id).getNombre();
                    String texto = "Ausencia registrada para " + nombre + " (" + desde + " a " + hasta + ").";
                    if (afectadas.isEmpty()) {
                        texto += "\nNo afecta turnos futuros: no se generan solicitudes de cobertura.";
                    } else {
                        texto += "\nSolicitudes de cobertura generadas o actualizadas: " + afectadas.size()
                                + ".\nAtiende primero: " + sistema.cobertura().siguiente();
                    }
                    for (String a : sistema.alertas(desde)) {
                        if (a.contains("faltas injustificadas")) texto += "\nAviso: " + a;
                    }
                    mensajeCobertura(texto);
                } catch (ReglaNegocioException ex) {
                    mensajeCobertura("[" + ex.getCodigo() + "] " + ex.getMessage());
                }
            }
        });

        btnBuscarCandidatos.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    SolicitudCobertura s = solicitudElegida();
                    List<Trabajador> candidatos = sistema.cobertura().candidatos(s);
                    solicitudDeCandidatos = s;
                    candidatosMostrados = candidatos;

                    modeloCandidatos.setRowCount(0);
                    int pos = 1;
                    for (Trabajador t : candidatos) {
                        modeloCandidatos.addRow(new Object[]{pos++, t.getNombre(), t.getCargo(),
                                horasTexto(sistema.datos().horasSemana(t, s.turno().fecha()))});
                    }
                    lblEstadoCobertura.setText(sistema.datos().cobertura(s.turno()).toString());

                    String texto = "Solicitud " + s + ": "
                            + (candidatos.isEmpty() ? "ningún candidato cumple las reglas." : candidatos.size() + " candidato(s) válido(s).");
                    for (Map.Entry<Trabajador, String> d : sistema.cobertura().descartados(s).entrySet()) {
                        texto += "\n - Descartado " + d.getKey().getNombre() + ": " + d.getValue();
                    }
                    if (candidatos.isEmpty()) {
                        texto += "\nALERTA: el turno queda " + sistema.datos().cobertura(s.turno()) + ".";
                    }
                    mensajeCobertura(texto);
                } catch (ReglaNegocioException ex) {
                    mensajeCobertura("[" + ex.getCodigo() + "] " + ex.getMessage());
                }
            }
        });

        btnGenerarCobertura.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    SolicitudCobertura s = solicitudElegida();
                    List<Trabajador> candidatos = sistema.cobertura().candidatos(s);

                    if (candidatos.isEmpty()) {
                        lblEstadoCobertura.setText(sistema.datos().cobertura(s.turno()).toString());
                        mensajeCobertura("ALERTA: no hay candidatos válidos para " + s + ".\nEl turno queda "
                                + sistema.datos().cobertura(s.turno()) + " y la solicitud sigue pendiente.");
                        return;
                    }

                    // Propuesta: el candidato elegido en la tabla (si es de esta solicitud) o el de menor carga
                    Trabajador propuesto = candidatos.get(0);
                    int fila = tblCandidatos.getSelectedRow();
                    if (solicitudDeCandidatos == s && fila >= 0 && fila < candidatosMostrados.size()
                            && candidatos.contains(candidatosMostrados.get(fila))) {
                        propuesto = candidatosMostrados.get(fila);
                    }

                    double horas = sistema.datos().horasSemana(propuesto, s.turno().fecha());
                    if (!preguntar("Propuesta de reemplazo para " + s + ":\n" + propuesto.getNombre()
                            + " (" + horasTexto(horas) + " h acumuladas esa semana).\n¿Confirmar el reemplazo?")) {
                        mensajeCobertura("La gerente rechazó la propuesta de " + propuesto.getNombre()
                                + ". La solicitud " + s + " sigue pendiente.");
                        return;
                    }

                    Asignacion a = sistema.cobertura().confirmarReemplazo(s, propuesto);
                    solicitudDeCandidatos = null;
                    candidatosMostrados = new ArrayList<>();
                    modeloCandidatos.setRowCount(0);
                    actualizarTablas();
                    mensajeCobertura("Reemplazo confirmado: " + a + ".\nEstado del turno: "
                            + sistema.datos().cobertura(s.turno()) + ".");
                } catch (ReglaNegocioException ex) {
                    mensajeCobertura("[" + ex.getCodigo() + "] " + ex.getMessage());
                }
            }
        });

        actualizarTablas();
    }

    // Solicitud seleccionada en la tabla o, si no hay selección, la más urgente de la cola
    private SolicitudCobertura solicitudElegida() {
        int fila = tblSolicitudesCobertura.getSelectedRow();
        if (fila >= 0 && fila < solicitudesMostradas.size()) return solicitudesMostradas.get(fila);
        SolicitudCobertura s = sistema.cobertura().siguiente();
        if (s == null) {
            throw new ReglaNegocioException("SIN-SOLICITUDES", "No hay solicitudes de cobertura pendientes.");
        }
        return s;
    }

    private static boolean seCruzan(LocalTime ini1, LocalTime fin1, LocalTime ini2, LocalTime fin2) {
        return ini1.isBefore(fin2) && ini2.isBefore(fin1);
    }

    private LocalDate leerFecha(String texto) {
        texto = texto.trim();
        for (DateTimeFormatter f : formatoFecha) {
            try {
                return LocalDate.parse(texto, f);
            } catch (DateTimeParseException ignored) {
            }
        }
        mensaje("Fecha no válida: \"" + texto + "\". Usa el formato aaaa-mm-dd (o dd/mm/aaaa).");
        return null;
    }

    private LocalTime leerHora(String texto, String campo) {
        texto = texto.trim();
        try {
            return LocalTime.parse(texto, FormatoHora);
        } catch (DateTimeParseException ex) {
            mensaje("Hora no válida en " + campo + ": \"" + texto + "\". Usa el formato h:mm o hh:mm");
            return null;
        }
    }

    private Integer leerEntero(String texto, String campo) {
        texto = texto.trim();
        if (texto.isEmpty()) {
            mensaje("Completa el campo " + campo + ".");
            return null;
        }
        try {
            return Integer.parseInt(texto);
        } catch (NumberFormatException ex) {
            mensaje("El campo " + campo + " debe ser un número entero.");
            return null;
        }
    }

    private static String hora(LocalTime h) {
        return h.format(FormatoHora);
    }

    private static String diaDeLaSemana(LocalDate fecha) {
        return Dias[fecha.getDayOfWeek().getValue() - 1];
    }

    private static String horasTexto(double horas) {
        return horas == Math.floor(horas) ? String.valueOf((int) horas) : String.format("%.1f", horas);
    }

    // ===================== Actualización de tablas =====================

    private void actualizarTablas() {
        actualizarTablaPropuesta();
        actualizarTablaTurnos();
        actualizarTablaSolicitudes();
        actualizarTablaAfectados();
    }

    private void actualizarTablaPropuesta() {
        modeloPropuesta.setRowCount(0);
        txtLunes.setText("");
        if (semanaPropuesta == null) return;

        StringBuilder resumen = new StringBuilder();
        List<Asignacion> propuesta = new ArrayList<>(sistema.planificador().propuesta());
        propuesta.sort(Comparator.comparing(Asignacion::inicio));
        for (Asignacion a : propuesta) {
            modeloPropuesta.addRow(new Object[]{a.fecha() + " (" + diaDeLaSemana(a.fecha()) + ")",
                    a.trabajador().getNombre(), hora(a.rango().inicio()), hora(a.rango().fin())});
            if (resumen.length() > 0) resumen.append(" | ");
            resumen.append(diaDeLaSemana(a.fecha())).append(": ").append(a.trabajador().getNombre())
                    .append(" ").append(hora(a.rango().inicio())).append("-").append(hora(a.rango().fin()));
        }
        // Turnos que la propuesta no logró cubrir del todo
        for (Turno t : sistema.turnosDeSemana(semanaPropuesta)) {
            int faltan = sistema.datos().faltantes(t);
            if (faltan == 0) continue;
            String texto = (sistema.datos().cobertura(t) == Turno.Cobertura.DESCUBIERTO)
                    ? "(sin personal)" : "(faltan " + faltan + ")";
            modeloPropuesta.addRow(new Object[]{t.fecha() + " (" + diaDeLaSemana(t.fecha()) + ")", texto,
                    hora(t.rango().inicio()), hora(t.rango().fin())});
        }
        txtLunes.setText(resumen.toString());
    }

    // Turnos y Estado: asignaciones confirmadas (y canceladas, como historial) de cada turno
    private void actualizarTablaTurnos() {
        modeloTurnos.setRowCount(0);
        for (Turno t : sistema.todosLosTurnos()) {
            String cobertura = sistema.datos().cobertura(t).toString();
            String fecha = t.fecha() + " (" + diaDeLaSemana(t.fecha()) + ")";
            boolean hayFilas = false;
            for (Asignacion a : sistema.datos().asignacionesDe(t)) {
                if (a.estado() == Asignacion.Estado.PROPUESTA) continue;
                modeloTurnos.addRow(new Object[]{"T" + t.id(), fecha, a.trabajador().getNombre(),
                        hora(a.rango().inicio()), hora(a.rango().fin()), a.estado(), cobertura});
                hayFilas = true;
            }
            if (!hayFilas) {
                modeloTurnos.addRow(new Object[]{"T" + t.id(), fecha, "(sin asignar)",
                        hora(t.rango().inicio()), hora(t.rango().fin()), "-", cobertura});
            }
        }
    }

    private void actualizarTablaSolicitudes() {
        modeloSolicitudes.setRowCount(0);
        solicitudesMostradas = sistema.cobertura().solicitudes();
        int prioridad = 1;
        for (SolicitudCobertura s : solicitudesMostradas) {
            modeloSolicitudes.addRow(new Object[]{prioridad++, "T" + s.turno().id(), s.turno().fecha(),
                    s.hueco(), s.faltantes()});
        }
        lblEstadoCobertura.setText("-");
    }

    private void actualizarTablaAfectados() {
        modeloAfectados.setRowCount(0);
        for (SolicitudCobertura s : solicitudesMostradas) {
            Turno t = s.turno();
            Set<String> ausentes = new LinkedHashSet<>();
            for (Asignacion a : sistema.datos().asignacionesDe(t)) {
                if (a.estado() == Asignacion.Estado.CANCELADA) ausentes.add(a.trabajador().getNombre());
            }
            modeloAfectados.addRow(new Object[]{"T" + t.id(), t.fecha(), t.rango(), t.requeridos(),
                    sistema.datos().faltantes(t), String.join(", ", ausentes), sistema.datos().cobertura(t)});
        }
    }

    private static DefaultTableModel crearModelo(String[] columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // ===================== Mensajes y diálogos =====================

    // Pestaña 1: consola, área de avisos y cuadro de diálogo
    private void mensaje(String texto) {
        System.out.println(texto);
        if (txtAvisos != null) {
            txtAvisos.append(texto + "\n");
        }
        avisar(texto);
    }

    // Pestaña 2: consola, área de mensajes y cuadro de diálogo
    private void mensajeCobertura(String texto) {
        System.out.println(texto);
        if (txtAreaMensajes != null) {
            txtAreaMensajes.append(texto + "\n");
        }
        avisar(texto);
    }

    protected void avisar(String texto) {
        JOptionPane.showMessageDialog(Ventana, texto);
    }

    protected boolean preguntar(String texto) {
        return JOptionPane.showConfirmDialog(Ventana, texto, "Yum Juice", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    protected String pedir(String texto, String porDefecto) {
        return (String) JOptionPane.showInputDialog(Ventana, texto, "Yum Juice",
                JOptionPane.QUESTION_MESSAGE, null, null, porDefecto);
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Ventana");
        frame.setContentPane(new Ventana().Ventana);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.pack();
        frame.setVisible(true);
    }
}