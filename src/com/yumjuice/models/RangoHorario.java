package com.yumjuice.models;

import com.yumjuice.exceptions.ReglaNegocioException;

import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/** Intervalo de horas dentro de un mismo día. Siempre cumple inicio < fin. */
public record RangoHorario(LocalTime inicio, LocalTime fin) {

    public RangoHorario {
        if (inicio == null || fin == null)
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "Debe indicar la hora de inicio y la de fin.");
        if (!fin.isAfter(inicio))
            throw new ReglaNegocioException("HORARIO", "La hora de fin debe ser posterior a la de inicio.");
    }

    /** Crea un rango desde texto "hh:mm" (útil para los campos de la interfaz). */
    public static RangoHorario de(String inicio, String fin) {
        try {
            return new RangoHorario(LocalTime.parse(inicio.trim()), LocalTime.parse(fin.trim()));
        } catch (DateTimeParseException | NullPointerException e) {
            throw new ReglaNegocioException("FORMATO", "Hora inválida: use el formato hh:mm (por ejemplo 08:00).");
        }
    }

    public double horas() {
        return Duration.between(inicio, fin).toMinutes() / 60.0;
    }

    /** true si el otro rango queda completamente dentro de este. */
    public boolean contiene(RangoHorario o) {
        return !o.inicio.isBefore(inicio) && !o.fin.isAfter(fin);
    }

    /** true si comparten algún tramo (tocarse en un extremo no cuenta). */
    public boolean cruza(RangoHorario o) {
        return inicio.isBefore(o.fin) && o.inicio.isBefore(fin);
    }

    /** Tramo común con otro rango, o null si no se cruzan. */
    public RangoHorario interseccion(RangoHorario o) {
        if (!cruza(o)) return null;
        return new RangoHorario(maximo(inicio, o.inicio), minimo(fin, o.fin));
    }

    /** Menor rango que contiene a ambos. */
    public RangoHorario abarca(RangoHorario o) {
        return new RangoHorario(minimo(inicio, o.inicio), maximo(fin, o.fin));
    }

    private static LocalTime maximo(LocalTime a, LocalTime b) { return a.isAfter(b) ? a : b; }
    private static LocalTime minimo(LocalTime a, LocalTime b) { return a.isBefore(b) ? a : b; }

    @Override
    public String toString() {
        return inicio + "-" + fin;
    }
}
