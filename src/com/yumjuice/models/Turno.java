package com.yumjuice.models;

import com.yumjuice.exceptions.ReglaNegocioException;

import java.time.LocalDate;

public record Turno(int id, LocalDate fecha, RangoHorario rango, int requeridos) {

    public enum Cobertura { CUBIERTO, PARCIAL, DESCUBIERTO }

    public Turno {
        if (fecha == null || rango == null)
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "El turno necesita fecha y horario.");
        if (requeridos < 1)
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "El personal requerido debe ser al menos 1.");
    }

    @Override
    public String toString() {
        return "T" + id + " " + fecha + " " + rango;
    }
}
