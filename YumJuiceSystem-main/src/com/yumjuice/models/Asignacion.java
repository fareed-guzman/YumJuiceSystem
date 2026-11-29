package com.yumjuice.models;

public class Asignacion {
    private final int idAsignacion;
    private final Trabajador trabajador;
    private final Turno turno;
    private EstadoAsignacion estado;

    public Asignacion(int idAsignacion, Trabajador trabajador, Turno turno, EstadoAsignacion estado) {
        this.idAsignacion = idAsignacion;
        this.trabajador = trabajador;
        this.turno = turno;
        this.estado = estado;
    }

    public double totalHoras() { return turno.duracionHoras(); }
    public void confirmar() { this.estado = EstadoAsignacion.Confirmada; }

    public int getIdAsignacion() { return idAsignacion; }
    public Trabajador getTrabajador() { return trabajador; }
    public Turno getTurno() { return turno; }
    public EstadoAsignacion getEstado() { return estado; }


    public boolean esVigente() {
        return estado == EstadoAsignacion.Propuesta || estado == EstadoAsignacion.Confirmada;
    }
    public void marcarAfectada() { this.estado = EstadoAsignacion.Afectada; }
    public void marcarReemplazada() { this.estado = EstadoAsignacion.Reemplazada; }


    @Override
    public String toString() {
        return trabajador.getNombre() + " -> T" + turno.getIdTurno() + " [" + estado + "]";
    }
}
