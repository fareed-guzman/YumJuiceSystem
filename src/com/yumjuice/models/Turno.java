package com.yumjuice.models;

import com.yumjuice.exceptions.ReglaNegocioException;

import java.time.LocalDate;

/** Necesidad de personal en una fecha y rango horario. */
public record Turno(int id, LocalDate fecha, RangoHorario rango, int requeridos) {

    /** Cobertura calculada (no se guarda): se deduce de las asignaciones activas. */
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
