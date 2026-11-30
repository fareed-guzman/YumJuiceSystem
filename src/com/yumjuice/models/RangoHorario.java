package com.yumjuice.models;

import com.yumjuice.exceptions.ReglaNegocioException;

import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

public record RangoHorario(LocalTime inicio, LocalTime fin) {

    public RangoHorario {
        if (inicio == null || fin == null)
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "Debe indicar la hora de inicio y la de fin.");
        if (!fin.isAfter(inicio))
            throw new ReglaNegocioException("HORARIO", "La hora de fin debe ser posterior a la de inicio.");
    }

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

    public boolean contiene(RangoHorario o) {
        return !o.inicio.isBefore(inicio) && !o.fin.isAfter(fin);
    }

    public boolean cruza(RangoHorario o) {
        return inicio.isBefore(o.fin) && o.inicio.isBefore(fin);
    }

    public RangoHorario interseccion(RangoHorario o) {
        if (!cruza(o)) return null;
        return new RangoHorario(maximo(inicio, o.inicio), minimo(fin, o.fin));
    }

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
