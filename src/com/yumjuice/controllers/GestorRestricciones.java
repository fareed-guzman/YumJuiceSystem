package com.yumjuice.controllers;

import com.yumjuice.exceptions.AsignacionNoPermitidaException;
import com.yumjuice.models.Asignacion;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;
import java.util.List;

public class GestorRestricciones {
    private final int descansoMinimoHoras;
    public GestorRestricciones(int descansoMinimoHoras) {

        this.descansoMinimoHoras = descansoMinimoHoras;
    }
    public GestorRestricciones() {

        this(12);
    }
    public int getDescansoMinimoHoras() {

        return descansoMinimoHoras;
    }

    public boolean validarDisponibilidad(Trabajador t, Turno turno) {

        return t.isActivo() && t.estaDisponible(turno);
    }

    public Turno validarSuperposicion(Turno turno, List<Asignacion> delTrabajador) {

        for (Asignacion a : delTrabajador) {

            if (a.getTurno().getIdTurno() != turno.getIdTurno() && turno.seSuperpone(a.getTurno())) {

                return a.getTurno();
            }
        }

        return null;
    }

    public Turno validarDescanso(Turno turno, List<Asignacion> delTrabajador) {

        int minimoMin = descansoMinimoHoras * 60;

        for (Asignacion a : delTrabajador) {

            Turno otro = a.getTurno();

            if (otro.getIdTurno() == turno.getIdTurno() || turno.seSuperpone(otro)) {
                continue;
            }

            int finOtro = otro.getHoraFin().getHour() * 60 + otro.getHoraFin().getMinute();

            int inicioOtro = otro.getHoraInicio().getHour() * 60 + otro.getHoraInicio().getMinute();

            int finTurno = turno.getHoraFin().getHour() * 60 + turno.getHoraFin().getMinute();

            int inicioTurno = turno.getHoraInicio().getHour() * 60 + turno.getHoraInicio().getMinute();

            int descanso;

            if (otro.getFecha().isBefore(turno.getFecha())) {

                descanso = inicioTurno - finOtro;

            } else if (otro.getFecha().isAfter(turno.getFecha())) {

                descanso = inicioOtro - finTurno;

            } else {

                if (finOtro <= inicioTurno) {
                    descanso = inicioTurno - finOtro;
                } else {
                    descanso = inicioOtro - finTurno;
                }
            }

            if (descanso < minimoMin) {
                return otro;
            }
        }

        return null;
    }

    public String motivoConflicto(Trabajador t, Turno turno, List<Asignacion> delTrabajador) {

        Turno cruce = validarSuperposicion(turno, delTrabajador);

        if (cruce != null) {
            return t.getNombre() + " se rechaza para T" + turno.getIdTurno() + ": su horario se superpone con T" + cruce.getIdTurno() + ".";
        }

        Turno corto = validarDescanso(turno, delTrabajador);

        if (corto != null) {
            return t.getNombre() + " se rechaza para T" + turno.getIdTurno() + ": no tiene el descanso mínimo de " + descansoMinimoHoras + " horas respecto a T" + corto.getIdTurno() + ".";
        }

        return null;
    }

    public void validar(Trabajador t, Turno turno, List<Asignacion> delTrabajador)
            throws AsignacionNoPermitidaException {

        if (!t.isActivo()) {
            throw new AsignacionNoPermitidaException(t.getNombre() + " está inactivo.");
        }

        if (!t.estaDisponible(turno)) {
            throw new AsignacionNoPermitidaException(t.getNombre() + " no está disponible en el horario de T" + turno.getIdTurno() + ".");
        }
        String motivo = motivoConflicto(t, turno, delTrabajador);

        if (motivo != null) {
            throw new AsignacionNoPermitidaException(motivo);
        }
    }
}
