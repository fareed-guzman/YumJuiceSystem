package com.yumjuice.controllers;

import com.yumjuice.exceptions.AsignacionNoPermitidaException;
import com.yumjuice.exceptions.DatoInvalidoException;
import com.yumjuice.models.Asignacion;
import com.yumjuice.models.EstadoAsignacion;
import com.yumjuice.models.EstadoTurno;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class GestorTurnos {
    private final GestorTrabajadores gestorTrabajadores;
    private final GestorRestricciones validador;
    private final List<Turno> turnos = new ArrayList<>();
    private final List<Asignacion> asignaciones = new ArrayList<>();
    private int siguienteIdTurno = 1;
    private int siguienteIdAsignacion = 1;

    public GestorTurnos(GestorTrabajadores gestorTrabajadores, GestorRestricciones validador) {
        this.gestorTrabajadores = gestorTrabajadores;
        this.validador = validador;
    }

    public Turno registrarTurno(LocalDate fecha, LocalTime inicio, LocalTime fin, int personalRequerido) throws DatoInvalidoException {

        Turno turno = new Turno(siguienteIdTurno, fecha, inicio, fin, personalRequerido);
        turnos.add(turno);
        siguienteIdTurno++;

        return turno;
    }

    public Asignacion asignarYConfirmar(Trabajador t, Turno turno) throws AsignacionNoPermitidaException {

        validador.validar(t, turno, asignacionesVigentesDe(t));
        Asignacion a = new Asignacion(siguienteIdAsignacion, t, turno, EstadoAsignacion.Confirmada);

        siguienteIdAsignacion++;
        asignaciones.add(a);
        return a;
    }

    public ResultadoPropuesta generarPropuestaSemanal(LocalDate lunes)
            throws DatoInvalidoException {

        if (lunes == null) {
            throw new DatoInvalidoException("Debe indicar la semana a planificar.");
        }

        if (lunes.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new DatoInvalidoException("La fecha debe ser un lunes.");
        }

        LocalDate domingo = lunes;
        for (int i = 0; i < 6; i++) {
            domingo = domingo.plusDays(1);
        }

        for (int i = asignaciones.size() - 1; i >= 0; i--) {
            Asignacion a = asignaciones.get(i);
            if (a.getEstado() == EstadoAsignacion.Propuesta && enSemana(a.getTurno(), lunes, domingo)) {
                asignaciones.remove(i);
            }
        }

        List<Turno> deLaSemana = new ArrayList<>();

        for (Turno t : turnos) {

            if (enSemana(t, lunes, domingo)) {
                deLaSemana.add(t);
            }
        }

        for (int i = 0; i < deLaSemana.size(); i++) {

            for (int j = i + 1; j < deLaSemana.size(); j++) {

                Turno t1 = deLaSemana.get(i);
                Turno t2 = deLaSemana.get(j);

                boolean cambiar = false;

                if (t1.getFecha().isAfter(t2.getFecha())) {
                    cambiar = true;
                } else if (t1.getFecha().equals(t2.getFecha())) {
                    int hora1 = t1.getHoraInicio().getHour() * 60 + t1.getHoraInicio().getMinute();
                    int hora2 = t2.getHoraInicio().getHour() * 60 + t2.getHoraInicio().getMinute();
                    if (hora1 > hora2) {
                        cambiar = true;
                    } else if (hora1 == hora2 && t1.getIdTurno() > t2.getIdTurno()) {
                        cambiar = true;
                    }
                }

                if (cambiar) {
                    deLaSemana.set(i, t2);
                    deLaSemana.set(j, t1);
                }
            }
        }

        ResultadoPropuesta resultado = new ResultadoPropuesta();

        for (Turno turno : deLaSemana) {

            int faltan = turno.getPersonalRequerido() - contarVigentes(turno);
            List<String> rechazos = new ArrayList<>();
            List<Trabajador> candidatos = new ArrayList<>();
            for (Trabajador t : gestorTrabajadores.listarActivos()) {

                if (yaAsignado(t, turno)) {
                    continue;
                }

                if (!validador.validarDisponibilidad(t, turno)) {
                    continue;
                }

                String motivo = validador.motivoConflicto(t, turno, asignacionesVigentesDe(t));

                if (motivo != null) {
                    rechazos.add(motivo);
                } else {
                    candidatos.add(t);
                }
            }

            for (int i = 0; i < candidatos.size(); i++) {

                for (int j = i + 1; j < candidatos.size(); j++) {

                    Trabajador t1 = candidatos.get(i);
                    Trabajador t2 = candidatos.get(j);
                    double horas1 = horasAcumuladas(t1, lunes);
                    double horas2 = horasAcumuladas(t2, lunes);
                    boolean cambiar = false;
                    if (horas1 > horas2) {
                        cambiar = true;
                    } else if (horas1 == horas2 && t1.getIdTrabajador() > t2.getIdTrabajador()) {
                        cambiar = true;
                    }

                    if (cambiar) {
                        candidatos.set(i, t2);
                        candidatos.set(j, t1);
                    }
                }
            }

            for (Trabajador elegido : candidatos) {

                if (faltan <= 0) {
                    break;
                }

                Asignacion a = new Asignacion(siguienteIdAsignacion, elegido, turno, EstadoAsignacion.Propuesta);
                siguienteIdAsignacion++;
                asignaciones.add(a);
                resultado.getAsignaciones().add(a);
                faltan--;
            }

            if (faltan > 0) {

                resultado.getAvisos().addAll(rechazos);
                resultado.getAvisos().add("T" + turno.getIdTurno() + " queda " + estadoDe(turno) + ": faltan " + faltan + " persona(s).");
            }
        }

        return resultado;
    }

    public int confirmarPropuesta() {
        int n = 0;
        for (Asignacion a : asignaciones) {
            if (a.getEstado() == EstadoAsignacion.Propuesta) {
                a.confirmar();
                n++;
            }
        }

        return n;
    }

    public EstadoTurno estadoDe(Turno turno) {
        int vigentes = contarVigentes(turno);
        if (vigentes == 0) {
            return EstadoTurno.Descubierto;
        } else if (vigentes < turno.getPersonalRequerido()) {
            return EstadoTurno.Parcial;
        } else {
            return EstadoTurno.Cubierto;
        }
    }

    public double horasAcumuladas(Trabajador t, LocalDate lunes) {
        LocalDate domingo = lunes;
        for (int i = 0; i < 6; i++) {
            domingo = domingo.plusDays(1);
        }

        double horas = 0;

        for (Asignacion a : asignaciones) {
            //cambio ver si esta bien

            if (a.getTrabajador() == t && a.esVigente() && enSemana(a.getTurno(), lunes, domingo)) {
                horas = horas + a.totalHoras();
            }
        }

        return horas;
    }

    public List<Asignacion> asignacionesVigentesDe(Trabajador t) {
        List<Asignacion> lista = new ArrayList<>();
        for (Asignacion a : asignaciones) {
            if (a.getTrabajador() == t && a.esVigente()) {
                lista.add(a);
            }
        }

        return lista;
    }

    public List<Turno> getTurnos() {
        return turnos;
    }
    public List<Asignacion> getAsignaciones() {
        return asignaciones;
    }
    public int contarVigentes(Turno turno) {

        int n = 0;

        for (Asignacion a : asignaciones) {
            if (a.getTurno() == turno && a.esVigente()) {
                n++;
            }
        }

        return n;
    }

    private boolean yaAsignado(Trabajador t, Turno turno) {

        for (Asignacion a : asignaciones) {
            if (a.getTrabajador() == t && a.getTurno() == turno) {
                return true;
            }
        }

        return false;
    }

    private boolean enSemana(Turno t, LocalDate lunes, LocalDate domingo) {

        LocalDate fecha = t.getFecha();

        if (fecha.compareTo(lunes) >= 0 && fecha.compareTo(domingo) <= 0) {
            return true;
        } else {
            return false;
        }
    }
}