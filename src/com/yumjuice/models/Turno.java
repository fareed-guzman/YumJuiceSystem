
package com.yumjuice.models;

import com.yumjuice.exceptions.DatoInvalidoException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class Turno {

    private final int idTurno;
    private final LocalDate fecha;
    private final LocalTime horaInicio;
    private final LocalTime horaFin;
    private final int personalRequerido;

    private static final double DURACION_MAXIMA_HORAS = 8.0;

    public Turno(int idTurno, LocalDate fecha,
                 LocalTime horaInicio, LocalTime horaFin,
                 int personalRequerido) throws DatoInvalidoException {

        if (idTurno <= 0) {
            throw new DatoInvalidoException("El ID del turno debe ser positivo.");
        }

        if (fecha == null || horaInicio == null || horaFin == null) {
            throw new DatoInvalidoException(
                    "La fecha y las horas del turno son obligatorias."
            );
        }

        if (!horaFin.isAfter(horaInicio)) {
            throw new DatoInvalidoException(
                    "La hora de fin debe ser posterior a la hora de inicio."
            );
        }

        double duracion = Duration.between(
                horaInicio, horaFin
        ).toMinutes() / 60.0;

        if (duracion > DURACION_MAXIMA_HORAS) {
            throw new DatoInvalidoException(
                    "El turno no puede superar las 8 horas."
            );
        }

        if (personalRequerido < 1) {
            throw new DatoInvalidoException(
                    "Debe requerirse al menos un trabajador."
            );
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
        return Duration.between(inicio(), fin()).toMinutes() / 60.0;
    }

    public boolean seSuperpone(Turno otro) {
        if (otro == null) {
            return false;
        }

        return inicio().isBefore(otro.fin())
                && otro.inicio().isBefore(fin());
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
        return "Turno " + idTurno
                + " | Fecha: " + fecha
                + " | Horario: " + horaInicio + " - " + horaFin
                + " | Personal requerido: " + personalRequerido;
    }
}
