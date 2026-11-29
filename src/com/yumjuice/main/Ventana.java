package com.yumjuice.main;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Ventana {
    private JPanel TRABAJADOR;
    private JPanel DISPONIBILIDAD;
    private JPanel PROPUESTASEMANAL;
    JPanel Ventana;
    private JTextField txtId;
    private JTextField txtNombre;
    private JTextField txtCargo;
    private JLabel lblId;
    private JLabel lblNombre;
    private JLabel lblCargo;
    private JCheckBox chkEstado;
    private JLabel lblEstado;
    private JButton btnRegistrarTrabajador;
    private JComboBox cmbTrabajador;
    private JLabel lblTrabajador;
    private JLabel lblDia;
    private JComboBox cmbDia;
    private JLabel lblDesde;
    private JTextField txtDesde;
    private JLabel lblHasta;
    private JTextField txtHasta;
    private JButton btnagregarDisponibilidad;
    private JLabel lblFecha;
    private JTextField txtFechaTurno;
    private JLabel lblInicio;
    private JTextField txtInicio;
    private JTextField txtFin;
    private JLabel txtPersonal;
    private JTextField textField2;
    private JPanel TURNO;
    private JButton btnRegistrarTurno;
    private JLabel lblHorarios;
    private JTextField txtLunes;
    private JButton btnGenerar;
    private JButton btnConfirmar;
    private JButton btnLimpiar;
    private JTable tblPropuesta;
    private JTable tblTurnos;
    private JTextArea txtAvisos;
    private JLabel lblMensajes;
    private JPanel TURNOSYESTADO;
    private JLabel lblTurnosYEstado;
    private JTable tblTurno;
    private JTextArea txtAviso;

    private static final String[] Dias =
            {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"};

    private static final DateTimeFormatter[] formatoFecha = {
            DateTimeFormatter.ofPattern("yyyy/M/d"),
            DateTimeFormatter.ofPattern("yyyy-M-d"),
            DateTimeFormatter.ofPattern("d/M/yyyy")
    };

    private static final DateTimeFormatter FormatoHora = DateTimeFormatter.ofPattern("H:mm");
    private static final int horasMax = 8;
    private final List<Trabajador> trabajadores = new ArrayList<>();
    private final List<Disponibilidad> disponibilidades = new ArrayList<>();
    private final List<Turno> propuesta = new ArrayList<>();
    private final List<Turno> turnos = new ArrayList<>();
    private final List<TurnoRequerido> turnosRequeridos = new ArrayList<>();
    private final DefaultTableModel modeloPropuesta = crearModelo(new String[]{"Día", "Trabajador", "Desde", "Hasta"});
    private final DefaultTableModel modeloTurnos = crearModelo(new String[]{"Fecha / Día", "Inicio", "Fin", "Personas requeridas", "Asignados", "Estado"});

    public Ventana() {

        for (String d : Dias) {
            cmbDia.addItem(d);
        }
        chkEstado.setSelected(true);

        if (tblPropuesta != null) {
            tblPropuesta.setModel(modeloPropuesta);
        }
        JTable tablaTurnos = (tblTurno != null) ? tblTurno : tblTurnos;
        if (tablaTurnos != null) {
            tablaTurnos.setModel(modeloTurnos);
        }

        btnRegistrarTrabajador.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

                String id = txtId.getText().trim();
                String nombre = txtNombre.getText().trim();
                String cargo = txtCargo.getText().trim();
                boolean estado = chkEstado.isSelected();

                if (id.isEmpty() || nombre.isEmpty() || cargo.isEmpty()) {
                    mensaje("Completa Id, Nombre y Cargo.");
                    return;
                }
                if (buscarTrabajador(id) != null) {
                    mensaje("Ya existe un trabajador con el Id " + id);
                    return;
                }

                Trabajador t = new Trabajador(id, nombre, cargo, estado);
                trabajadores.add(t);
                cmbTrabajador.addItem(t);

                txtId.setText("");
                txtNombre.setText("");
                txtCargo.setText("");
                chkEstado.setSelected(true);

                mensaje("Trabajador registrado: " + nombre + " (total: " + trabajadores.size() + ")");
            }
        });

        btnagregarDisponibilidad.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

                int posTrabajador = cmbTrabajador.getSelectedIndex();
                int posDia = cmbDia.getSelectedIndex();

                if (posTrabajador == -1) {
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
                if (!desde.isBefore(hasta)) {
                    mensaje("La hora Desde debe ser menor que Hasta.");
                    return;
                }
                if (!cumpleMaximo(desde, hasta)) {
                    mensaje("La disponibilidad puede ser de máximo " + horasMax + " horas.\n" + "Ingresaste " + duracionTexto(desde, hasta) + ". Ejemplo válido: 9:00 a 17:00");
                    return;
                }

                Trabajador t = trabajadores.get(posTrabajador);
                String dia = Dias[posDia];

                for (Disponibilidad d : disponibilidades) {
                    if (d.trabajador == t && d.dia.equals(dia) && seCruzan(desde, hasta, d.desde, d.hasta)) {
                        mensaje("Se cruza con otra disponibilidad de " + t.nombre + ": " + dia + " " + hora(d.desde) + " - " + hora(d.hasta));
                        return;
                    }
                }

                for (Turno tu : turnos) {
                    if (tu.trabajador == t && tu.dia.equals(dia) && seCruzan(desde, hasta, tu.inicio, tu.fin)) {
                        mensaje("Se cruza con un turno de " + t.nombre + ": " + tu.fechaTexto + " " + hora(tu.inicio) + " - " + hora(tu.fin));
                        return;
                    }
                }
                disponibilidades.add(new Disponibilidad(t, dia, desde, hasta));
                mensaje("Disponibilidad agregada: " + t.nombre + " | " + dia + " | " + hora(desde) + " - " + hora(hasta));
            }
        });

        btnRegistrarTurno.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

                String textoPersonal = textField2.getText().trim();
                if (txtFechaTurno.getText().trim().isEmpty() || txtInicio.getText().trim().isEmpty()
                        || txtFin.getText().trim().isEmpty() || textoPersonal.isEmpty()) {
                    mensaje("Completa Fecha, Inicio, Fin y Personal (cantidad de personas requeridas).");
                    return;
                }

                int requeridos;
                try {
                    requeridos = Integer.parseInt(textoPersonal);
                } catch (NumberFormatException ex) {
                    mensaje("Personal debe ser un número entero (cuántas personas necesita el turno).");
                    return;
                }
                if (requeridos < 1) {
                    mensaje("El personal requerido debe ser al menos 1.");
                    return;
                }

                LocalDate fecha = leerFecha(txtFechaTurno.getText());
                if (fecha == null) return;
                LocalTime inicio = leerHora(txtInicio.getText(), "Inicio");
                if (inicio == null) return;
                LocalTime fin = leerHora(txtFin.getText(), "Fin");
                if (fin == null) return;
                if (!inicio.isBefore(fin)) {
                    mensaje("La hora de Inicio debe ser menor que la de Fin.");
                    return;
                }
                if (!cumpleMaximo(inicio, fin)) {
                    mensaje("El turno puede ser de máximo " + horasMax + " horas.\n"
                            + "Ingresaste " + duracionTexto(inicio, fin) + ". Ejemplo válido: 9:00 a 17:00");
                    return;
                }

                TurnoRequerido nuevo = new TurnoRequerido(fecha, inicio, fin, requeridos);
                turnosRequeridos.add(nuevo);
                actualizarTablaTurnos();

                txtFechaTurno.setText("");
                txtInicio.setText("");
                txtFin.setText("");
                textField2.setText("");

                mensaje("Turno registrado: " + nuevo.fechaTexto + " (" + nuevo.dia + ") | "
                        + hora(inicio) + " - " + hora(fin) + " | requiere " + requeridos + " persona(s).\n"
                        + "Pulsa Generar para cubrirlo con las disponibilidades.");
            }
        });

        btnGenerar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

                if (turnosRequeridos.isEmpty()) {
                    mensaje("No hay turnos registrados. Registra al menos uno en Turno.");
                    return;
                }
                if (disponibilidades.isEmpty()) {
                    mensaje("No hay disponibilidades registradas. Agrega al menos una.");
                    return;
                }

                propuesta.clear();
                modeloPropuesta.setRowCount(0);
                StringBuilder sinCubrir = new StringBuilder();
                StringBuilder resumen = new StringBuilder();

                List<TurnoRequerido> ordenados = new ArrayList<>(turnosRequeridos);
                ordenados.sort(Comparator.comparing((TurnoRequerido r) -> r.fecha).thenComparing(r -> r.inicio));

                for (TurnoRequerido req : ordenados) {
                    int faltan = req.requeridos - contarConfirmados(req);
                    if (faltan <= 0) continue;

                    List<Trabajador> candidatos = new ArrayList<>();
                    for (Trabajador t : trabajadores) {
                        if (puedeCubrir(t, req)) candidatos.add(t);
                    }
                    candidatos.sort(Comparator.comparingDouble((Trabajador t) -> horasAsignadas(t)).thenComparing(t -> t.id));

                    for (Trabajador elegido : candidatos) {
                        if (faltan <= 0) break;

                        propuesta.add(new Turno(req, elegido, "Propuesto"));
                        modeloPropuesta.addRow(new Object[]{req.fechaTexto + " (" + req.dia + ")", elegido.nombre, hora(req.inicio), hora(req.fin)});
                        if (resumen.length() > 0) resumen.append(" | ");
                        resumen.append(req.dia).append(": ").append(elegido.nombre).append(" ").append(hora(req.inicio)).append("-").append(hora(req.fin));
                        faltan--;
                    }

                    if (faltan > 0) {
                        modeloPropuesta.addRow(new Object[]{req.fechaTexto + " (" + req.dia + ")", "(sin cubrir: faltan " + faltan + ")", hora(req.inicio), hora(req.fin)});
                        sinCubrir.append("\n- ").append(req.fechaTexto).append(" ").append(hora(req.inicio)).append("-").append(hora(req.fin))
                                .append(": faltan ").append(faltan).append(" persona(s)");
                    }
                }

                txtLunes.setText(resumen.toString());
                actualizarTablaTurnos();

                String texto = "Propuesta generada con " + propuesta.size() + " asignación(es).";
                if (sinCubrir.length() > 0) {
                    texto += "\nTurnos sin cubrir del todo (nadie disponible o con cruce):" + sinCubrir;
                }
                texto += "\nSi está bien, pulsa Confirmar.";
                mensaje(texto);
            }
        });

        btnConfirmar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

                if (propuesta.isEmpty()) {
                    mensaje("Primero pulsa Generar para crear una propuesta.");
                    return;
                }

                int agregados = 0;
                StringBuilder omitidos = new StringBuilder();

                for (Turno t : propuesta) {
                    Turno choque = buscarChoqueTurno(t);
                    if (choque != null) {
                        omitidos.append("\n- ").append(t.trabajador.nombre).append(" ").append(t.dia)
                                .append(" ").append(hora(t.inicio)).append("-").append(hora(t.fin))
                                .append(" (choca con ").append(choque.fechaTexto).append(")");
                        continue;
                    }
                    t.estado = "Confirmado";
                    turnos.add(t);
                    agregados++;
                }
                propuesta.clear();
                actualizarTablaTurnos();

                String texto = agregados + " turno(s) confirmados. Míralos en Turnos y Estado.";
                if (omitidos.length() > 0) {
                    texto += "\nNo se agregaron por cruzarse con otro turno:" + omitidos;
                }
                mensaje(texto);
            }
        });

        btnLimpiar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                propuesta.clear();
                modeloPropuesta.setRowCount(0);
                txtLunes.setText("");
                actualizarTablaTurnos();
                if (txtAvisos != null) txtAvisos.setText("");
                System.out.println("Propuesta limpiada.");
            }
        });
    }

    private Trabajador buscarTrabajador(String id) {
        for (Trabajador t : trabajadores) {
            if (t.id.equals(id)) return t;
        }
        return null;
    }

    private static boolean seCruzan(LocalTime ini1, LocalTime fin1, LocalTime ini2, LocalTime fin2) {
        return ini1.isBefore(fin2) && ini2.isBefore(fin1);
    }

    private Turno buscarChoqueTurno(Turno nuevo) {
        for (Turno t : turnos) {
            if (t.trabajador != nuevo.trabajador) continue;

            boolean mismoDia;
            if (t.fechaReal != null && nuevo.fechaReal != null) {
                mismoDia = t.fechaReal.equals(nuevo.fechaReal);
            } else {
                mismoDia = t.dia.equals(nuevo.dia);
            }

            if (mismoDia && seCruzan(nuevo.inicio, nuevo.fin, t.inicio, t.fin)) {
                return t;
            }
        }
        return null;
    }

    private LocalDate leerFecha(String texto) {
        texto = texto.trim();
        for (DateTimeFormatter f : formatoFecha) {
            try {
                return LocalDate.parse(texto, f);
            } catch (DateTimeParseException ignored) {
            }
        }
        mensaje("Fecha no válida: \"" + texto + "\". Usa el formato aaaa/mm/dd");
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
    private static int aMinutos(LocalTime h) {
        return h.getHour() * 60 + h.getMinute();
    }

    private static boolean cumpleMaximo(LocalTime inicio, LocalTime fin) {
        int minutos = aMinutos(fin) - aMinutos(inicio);
        return minutos <= horasMax * 60;
    }

    private static String duracionTexto(LocalTime inicio, LocalTime fin) {
        int minutos = aMinutos(fin) - aMinutos(inicio);
        int h = minutos / 60;
        int m = minutos % 60;
        if (m == 0) {
            return h + " h";
        } else {
            return h + " h " + m + " min";
        }
    }

    private static String hora(LocalTime h) {
        return h.format(FormatoHora);
    }

    private static String diaDeLaSemana(LocalDate fecha) {
        return Dias[fecha.getDayOfWeek().getValue() - 1];
    }

    private void actualizarTablaTurnos() {
        modeloTurnos.setRowCount(0);
        for (TurnoRequerido r : turnosRequeridos) {
            int confirmados = 0;
            int propuestos = 0;
            StringBuilder nombres = new StringBuilder();
            for (Turno t : turnos) {
                if (t.origen == r) {
                    if (nombres.length() > 0) nombres.append(", ");
                    nombres.append(t.trabajador.nombre);
                    confirmados++;
                }
            }
            for (Turno t : propuesta) {
                if (t.origen == r) {
                    if (nombres.length() > 0) nombres.append(", ");
                    nombres.append(t.trabajador.nombre).append(" (propuesto)");
                    propuestos++;
                }
            }

            String estado;
            if (confirmados >= r.requeridos) {
                estado = "Cubierto";
            } else if (confirmados + propuestos >= r.requeridos) {
                estado = "Propuesto";
            } else if (confirmados + propuestos == 0) {
                estado = "Vacío";
            } else {
                estado = "Parcial";
            }

            modeloTurnos.addRow(new Object[]{
                    r.fechaTexto + " (" + r.dia + ")", hora(r.inicio), hora(r.fin), r.requeridos,
                    nombres.length() == 0 ? "-" : nombres.toString(), estado});
        }
    }

    private int contarConfirmados(TurnoRequerido req) {
        int n = 0;
        for (Turno t : turnos) {
            if (t.origen == req) n++;
        }
        return n;
    }

    private double horasAsignadas(Trabajador t) {
        double horas = 0;
        for (Turno tu : turnos) {
            if (tu.trabajador == t) horas += (aMinutos(tu.fin) - aMinutos(tu.inicio)) / 60.0;
        }
        for (Turno tu : propuesta) {
            if (tu.trabajador == t) horas += (aMinutos(tu.fin) - aMinutos(tu.inicio)) / 60.0;
        }
        return horas;
    }

    private boolean puedeCubrir(Trabajador t, TurnoRequerido req) {
        if (!t.activo) return false;

        boolean disponible = false;
        for (Disponibilidad d : disponibilidades) {
            if (d.trabajador == t && d.dia.equals(req.dia)
                    && !d.desde.isAfter(req.inicio) && !d.hasta.isBefore(req.fin)) {
                disponible = true;
                break;
            }
        }
        if (!disponible) return false;

        for (Turno tu : turnos) {
            if (tu.trabajador == t && tu.fechaReal.equals(req.fecha) && seCruzan(req.inicio, req.fin, tu.inicio, tu.fin)) return false;
        }
        for (Turno tu : propuesta) {
            if (tu.trabajador == t && tu.fechaReal.equals(req.fecha) && seCruzan(req.inicio, req.fin, tu.inicio, tu.fin)) return false;
        }
        return true;
    }

    private static DefaultTableModel crearModelo(String[] columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void mensaje(String texto) {
        System.out.println(texto);
        if (txtAvisos != null) {
            txtAvisos.append(texto + "\n");
        }
        JOptionPane.showMessageDialog(Ventana, texto);
    }

    static class Trabajador {
        String id;
        String nombre;
        String cargo;
        boolean activo;

        Trabajador(String id, String nombre, String cargo, boolean activo) {
            this.id = id;
            this.nombre = nombre;
            this.cargo = cargo;
            this.activo = activo;
        }

        @Override
        public String toString() {
            return id + " - " + nombre;
        }
    }

    static class Disponibilidad {
        Trabajador trabajador;
        String dia;
        LocalTime desde;
        LocalTime hasta;

        Disponibilidad(Trabajador trabajador, String dia, LocalTime desde, LocalTime hasta) {
            this.trabajador = trabajador;
            this.dia = dia;
            this.desde = desde;
            this.hasta = hasta;
        }
    }

    static class TurnoRequerido {
        LocalDate fecha;
        String fechaTexto;
        String dia;
        LocalTime inicio;
        LocalTime fin;
        int requeridos;

        TurnoRequerido(LocalDate fecha, LocalTime inicio, LocalTime fin, int requeridos) {
            this.fecha = fecha;
            this.fechaTexto = fecha.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            this.dia = diaDeLaSemana(fecha);
            this.inicio = inicio;
            this.fin = fin;
            this.requeridos = requeridos;
        }
    }

    static class Turno {
        TurnoRequerido origen;
        LocalDate fechaReal;
        String fechaTexto;
        String dia;
        Trabajador trabajador;
        LocalTime inicio;
        LocalTime fin;
        String estado;

        Turno(LocalDate fecha, Trabajador trabajador, LocalTime inicio, LocalTime fin, String estado) {
            this.fechaReal = fecha;
            this.fechaTexto = fecha.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            this.dia = diaDeLaSemana(fecha);
            this.trabajador = trabajador;
            this.inicio = inicio;
            this.fin = fin;
            this.estado = estado;
        }

        Turno(TurnoRequerido req, Trabajador trabajador, String estado) {
            this(req.fecha, trabajador, req.inicio, req.fin, estado);
            this.origen = req;
        }

        Turno(String dia, Trabajador trabajador, LocalTime inicio, LocalTime fin, String estado) {
            this.fechaReal = null;
            this.fechaTexto = dia;
            this.dia = dia;
            this.trabajador = trabajador;
            this.inicio = inicio;
            this.fin = fin;
            this.estado = estado;
        }
    }
}
