package com.yumjuice.controllers;

import com.yumjuice.exceptions.AsignacionNoPermitidaException;
import com.yumjuice.models.Asignacion;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;
import com.yumjuice.models.EstadoAsignacion;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

public class GestorRestricciones {
    private final int descansoMinimoHoras;

    public GestorRestricciones(int descansoMinimoHoras) {
        if (descansoMinimoHoras < 0)
            throw new IllegalArgumentException("El descanso mínimo no puede ser negativo.");
        this.descansoMinimoHoras = descansoMinimoHoras;
    }

    public GestorRestricciones() {
        this(12);
    }

    public int getDescansoMinimoHoras() {
        return descansoMinimoHoras;
    }

    public boolean validarDisponibilidad(Trabajador t, Turno turno) {
        return t != null && turno != null && t.isActivo() && t.estaDisponible(turno);
    }

    public Turno validarSuperposicion(Turno turno, List<Asignacion> asignaciones) {
        if (turno == null || asignaciones == null) return null;
        for (Asignacion a : asignaciones) {
            if (esVigente(a) && a.getTurno().getIdTurno() != turno.getIdTurno()
                    && turno.seSuperpone(a.getTurno())) {
                return a.getTurno();
            }
        }
        return null;
    }

    public Turno validarDescanso(Turno turno, List<Asignacion> asignaciones) {
        if (turno == null || asignaciones == null) return null;
        long minimoMinutos = descansoMinimoHoras * 60L;
        LocalDateTime inicioNuevo = turno.inicio();
        LocalDateTime finNuevo = turno.fin();

        for (Asignacion a : asignaciones) {
            if (!esVigente(a)) continue;
            Turno otro = a.getTurno();
            if (otro.getIdTurno() == turno.getIdTurno()) continue;

            LocalDateTime inicioOtro = otro.inicio();
            LocalDateTime finOtro = otro.fin();
            long descanso;

            if (!finOtro.isAfter(inicioNuevo)) {
                descanso = Duration.between(finOtro, inicioNuevo).toMinutes();
            } else if (!finNuevo.isAfter(inicioOtro)) {
                descanso = Duration.between(finNuevo, inicioOtro).toMinutes();
            } else {
                // Si se superponen, la validación de superposición informa el conflicto.
                continue;
            }

            if (descanso < minimoMinutos) return otro;
        }
        return null;
    }

    public String motivoConflicto(Trabajador t, Turno turno, List<Asignacion> asignaciones) {
        if (t == null || turno == null) return "Trabajador o turno no válido.";

        Turno cruce = validarSuperposicion(turno, asignaciones);
        if (cruce != null) {
            return t.getNombre() + " se rechaza para T" + turno.getIdTurno()
                    + ": su horario se superpone con T" + cruce.getIdTurno() + ".";
        }

        Turno corto = validarDescanso(turno, asignaciones);
        if (corto != null) {
            return t.getNombre() + " se rechaza para T" + turno.getIdTurno()
                    + ": no tiene el descanso mínimo de " + descansoMinimoHoras
                    + " horas respecto a T" + corto.getIdTurno() + ".";
        }
        return null;
    }

    public boolean esAsignable(Trabajador t, Turno turno, List<Asignacion> asignaciones) {
        return t != null && turno != null && t.isActivo()
                && t.estaDisponible(turno)
                && motivoConflicto(t, turno, asignaciones) == null;
    }

    public void validar(Trabajador t, Turno turno, List<Asignacion> asignaciones)
            throws AsignacionNoPermitidaException {
        if (t == null) throw new AsignacionNoPermitidaException("Debe seleccionar un trabajador.");
        if (turno == null) throw new AsignacionNoPermitidaException("Debe seleccionar un turno.");
        if (!t.isActivo())
            throw new AsignacionNoPermitidaException(t.getNombre() + " está inactivo.");
        if (!t.estaDisponible(turno))
            throw new AsignacionNoPermitidaException(t.getNombre()
                    + " no está disponible en el horario de T" + turno.getIdTurno() + ".");

        String motivo = motivoConflicto(t, turno, asignaciones);
        if (motivo != null) throw new AsignacionNoPermitidaException(motivo);
    }

    private boolean esVigente(Asignacion a) {
        return a != null && (a.getEstado() == EstadoAsignacion.Confirmada
                || a.getEstado() == EstadoAsignacion.Propuesta);
    }
}
