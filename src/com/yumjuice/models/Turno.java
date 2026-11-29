package com.yumjuice.models;

import com.yumjuice.exceptions.DatoInvalidoException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class Turno {

    private final int idTurno;
    private final LocalDate fecha;
    private final LocalTime horaInicio;
    private final LocalTime horaFin;
    private final int personalRequerido;

    public Turno(int idTurno, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, int personalRequerido)
            throws DatoInvalidoException {

        if (fecha == null || horaInicio == null || horaFin == null) {
            throw new DatoInvalidoException("La fecha, la hora de inicio y la hora de fin son obligatorias.");
        }

        if (!horaFin.isAfter(horaInicio)) {
            throw new DatoInvalidoException("La hora de fin debe ser posterior a la hora de inicio.");
        }

        if (personalRequerido < 1) {
            throw new DatoInvalidoException("El personal requerido debe ser al menos 1.");
        }

        this.idTurno = idTurno;
        this.fecha = fecha;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.personalRequerido = personalRequerido;
    }

    public LocalDateTime inicio() {
        return LocalDateTime.of(fecha, horaInicio);
    }

    public LocalDateTime fin() {

        return LocalDateTime.of(fecha, horaFin);
    }

    public double duracionHoras() {

        int inicio = horaInicio.getHour() * 60 + horaInicio.getMinute();
        int fin = horaFin.getHour() * 60 + horaFin.getMinute();
        return (fin - inicio) / 60.0;
    }

    public boolean seSuperpone(Turno otro) {

        if (!fecha.equals(otro.fecha)) {
            return false;
        }

        int inicio1 = horaInicio.getHour() * 60 + horaInicio.getMinute();

        int fin1 = horaFin.getHour() * 60 + horaFin.getMinute();

        int inicio2 = otro.horaInicio.getHour() * 60 + otro.horaInicio.getMinute();

        int fin2 = otro.horaFin.getHour() * 60 + otro.horaFin.getMinute();

        if (inicio1 < fin2 && inicio2 < fin1) {
            return true;
        } else {
            return false;
        }
    }

    public int getIdTurno() {

        return idTurno;
    }

    public LocalDate getFecha() {

        return fecha;
    }

    public LocalTime getHoraInicio() {

        return horaInicio;
    }

    public LocalTime getHoraFin() {

        return horaFin;
    }

    public int getPersonalRequerido() {

        return personalRequerido;
    }

    @Override
    public String toString() {
        return "T" + idTurno + " " + fecha + " " + horaInicio + "-" + horaFin + " (requiere " + personalRequerido + ")";
    }
}

