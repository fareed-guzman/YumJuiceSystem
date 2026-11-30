package com.yumjuice.models;

import java.time.LocalDate;
import java.time.LocalDateTime;


public class Asignacion {

    public enum Estado { PROPUESTA, CONFIRMADA, CANCELADA }

    private final Trabajador trabajador;
    private final Turno turno;
    private final RangoHorario rango;
    private Estado estado;

    public Asignacion(Trabajador trabajador, Turno turno, RangoHorario rango, Estado estado) {
        this.trabajador = trabajador;
        this.turno = turno;
        this.rango = rango;
        this.estado = estado;
    }

    public Trabajador trabajador() { return trabajador; }
    public Turno turno() { return turno; }
    public RangoHorario rango() { return rango; }
    public Estado estado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }

    public LocalDate fecha() { return turno.fecha(); }
    public LocalDateTime inicio() { return fecha().atTime(rango.inicio()); }
    public LocalDateTime fin() { return fecha().atTime(rango.fin()); }

    public boolean activa() { return estado != Estado.CANCELADA; }
    public boolean cruza(LocalDate dia, RangoHorario otro) {
        return activa() && fecha().equals(dia) && rango.cruza(otro);
    }

    @Override
    public String toString() {
        return trabajador + " | " + turno.fecha() + " " + rango + " | " + estado;
    }
}
