package com.yumjuice.models;

import com.yumjuice.exceptions.DatoInvalidoException;
import java.time.Duration;
import java.time.LocalTime;

public class RangoHorario {
    private final LocalTime horaInicio;
    private final LocalTime horaFin;

    public RangoHorario(LocalTime horaInicio, LocalTime horaFin) throws DatoInvalidoException {
        if (horaInicio == null || horaFin == null) {
            throw new DatoInvalidoException("La hora de inicio y la hora de fin son obligatorias.");
        }
        if (!horaFin.isAfter(horaInicio)) {
            throw new DatoInvalidoException("La hora de fin debe ser posterior a la hora de inicio.");
        }
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
    }

    public LocalTime getHoraInicio() { return horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public double duracion() {
        return Duration.between(horaInicio, horaFin).toMinutes() / 60.0;
    }
    public boolean contiene(LocalTime inicio, LocalTime fin) {
        return !inicio.isBefore(horaInicio) && !fin.isAfter(horaFin);
    }

    @Override
    public String toString() {
        return horaInicio + "-" + horaFin;
    }
}
