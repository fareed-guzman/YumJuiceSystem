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
import java.util.List;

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
    private final DefaultTableModel modeloPropuesta = crearModelo(new String[]{"Día", "Trabajador", "Desde", "Hasta"});
    private final DefaultTableModel modeloTurnos = crearModelo(new String[]{"Fecha / Día", "Trabajador", "Inicio", "Fin", "Estado"});

    public Ventana() {

        for (String d : Dias) {
            cmbDia.addItem(d);
        }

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

                String idPersonal = textField2.getText().trim();
                if (txtFechaTurno.getText().trim().isEmpty() || idPersonal.isEmpty()) {
                    mensaje("Completa Fecha, Inicio, Fin y Personal (Id del trabajador).");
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

                Trabajador t = buscarTrabajador(idPersonal);
                if (t == null) {
                    mensaje("No existe un trabajador con el Id " + idPersonal);
                    return;
                }

                Turno nuevo = new Turno(fecha, t, inicio, fin, "Pendiente");
                Turno choque = buscarChoqueTurno(nuevo);
                if (choque != null) {
                    mensaje("Se cruza con otro turno de " + t.nombre + ": "
                            + choque.fechaTexto + " " + hora(choque.inicio) + " - " + hora(choque.fin));
                    return;
                }
                for (Disponibilidad d : disponibilidades) {
                    if (d.trabajador == t && d.dia.equals(nuevo.dia) && seCruzan(inicio, fin, d.desde, d.hasta)) {
                        mensaje("El " + nuevo.fechaTexto + " es " + nuevo.dia + " y se cruza con la disponibilidad de " + t.nombre + ": " + d.dia + " " + hora(d.desde) + " - " + hora(d.hasta));
                        return;
                    }
                }

                turnos.add(nuevo);
                actualizarTablaTurnos();

                txtFechaTurno.setText("");
                txtInicio.setText("");
                txtFin.setText("");
                textField2.setText("");

                mensaje("Turno registrado: " + nuevo.fechaTexto + " (" + nuevo.dia + ") | "
                        + hora(inicio) + " - " + hora(fin) + " | " + t.nombre);
            }
        });

        btnGenerar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

                if (disponibilidades.isEmpty()) {
                    mensaje("No hay disponibilidades registradas. Agrega al menos una.");
                    return;
                }

                propuesta.clear();
                modeloPropuesta.setRowCount(0);
                StringBuilder diasVacios = new StringBuilder();
                StringBuilder resumen = new StringBuilder();

                for (String dia : Dias) {
                    boolean hayAlguien = false;

                    for (Disponibilidad d : disponibilidades) {
                        if (d.dia.equals(dia) && d.trabajador.activo) {
                            propuesta.add(new Turno(dia, d.trabajador, d.desde, d.hasta, "Propuesto"));
                            modeloPropuesta.addRow(new Object[]{dia, d.trabajador.nombre, hora(d.desde), hora(d.hasta)});
                            hayAlguien = true;

                            if (resumen.length() > 0) resumen.append(" | ");
                            resumen.append(dia).append(": ").append(d.trabajador.nombre).append(" ").append(hora(d.desde)).append("-").append(hora(d.hasta));
                        }
                    }

                    if (!hayAlguien) {
                        modeloPropuesta.addRow(new Object[]{dia, "(sin personal)", "", ""});
                        if (diasVacios.length() > 0) diasVacios.append(", ");
                        diasVacios.append(dia);
                    }
                }

                txtLunes.setText(resumen.toString());

                String texto = "Propuesta generada con " + propuesta.size() + " turno(s).";
                if (diasVacios.length() > 0) {
                    texto += "\nDías sin personal: " + diasVacios;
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
                if (txtAvisos != null) txtAvisos.setText("");
                System.out.println("Propuesta limpiada.");
            }
        });
        btnRegistrarAusencia.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

            }
        });
        btnGenerarCobertura.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

            }
        });
        btnBuscarCandidatos.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {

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
        for (Turno t : turnos) {
            String fecha = (t.fechaReal != null) ? t.fechaTexto + " (" + t.dia + ")" : t.dia;
            modeloTurnos.addRow(new Object[]{fecha, t.trabajador.nombre, hora(t.inicio), hora(t.fin), t.estado});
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

    static class Turno {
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

    public static void main(String[] args) {
        JFrame frame = new JFrame("Ventana");
        frame.setContentPane(new Ventana().Ventana);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.pack();
        frame.setVisible(true);
    }
}