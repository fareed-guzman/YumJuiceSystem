package com.yumjuice.models;

import com.yumjuice.exceptions.DatoInvalidoException;
import java.time.LocalDate;

public class Ausencia {
    private final int idAusencia;
    private final Trabajador trabajador;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;
    private final MotivoAusencia motivo;
    private EstadoJustificacion estadoJustificacion;
    private final String documentoRespaldo;

    public Ausencia(int idAusencia, Trabajador trabajador, LocalDate fechaInicio, LocalDate fechaFin,
                    MotivoAusencia motivo, EstadoJustificacion estadoJustificacion, String documentoRespaldo)
            throws DatoInvalidoException {

        if (trabajador == null) {
            throw new DatoInvalidoException("El trabajador de la ausencia es obligatorio.");
        }
        if (fechaInicio == null || fechaFin == null) {
            throw new DatoInvalidoException("La fecha de inicio y la fecha de fin son obligatorias.");
        }
        if (fechaFin.isBefore(fechaInicio)) {
            throw new DatoInvalidoException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        if (motivo == null) {
            throw new DatoInvalidoException("El motivo de la ausencia es obligatorio.");
        }
        if (estadoJustificacion == null) {
            throw new DatoInvalidoException("El estado de justificación es obligatorio.");
        }

        this.idAusencia = idAusencia;
        this.trabajador = trabajador;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.motivo = motivo;
        this.estadoJustificacion = estadoJustificacion;
        this.documentoRespaldo = documentoRespaldo == null ? "" : documentoRespaldo.trim();
    }

    /** True si la fecha del turno cae dentro del período de ausencia. */
    public boolean afectaTurno(Turno turno) {
        return !turno.getFecha().isBefore(fechaInicio) && !turno.getFecha().isAfter(fechaFin);
    }

    /** True si el período indicado se cruza con esta ausencia. */
    public boolean coincideConPeriodo(LocalDate inicio, LocalDate fin) {
        return !inicio.isAfter(fechaFin) && !fin.isBefore(fechaInicio);
    }

    public boolean esJustificada() {
        return estadoJustificacion == EstadoJustificacion.ACEPTADA;
    }

    public int getIdAusencia() { return idAusencia; }
    public Trabajador getTrabajador() { return trabajador; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public MotivoAusencia getMotivo() { return motivo; }
    public EstadoJustificacion getEstadoJustificacion() { return estadoJustificacion; }
    public void setEstadoJustificacion(EstadoJustificacion estado) { this.estadoJustificacion = estado; }
    public String getDocumentoRespaldo() { return documentoRespaldo; }

    @Override
    public String toString() {
        return "A" + idAusencia + " " + trabajador.getNombre() + " " + fechaInicio + " a " + fechaFin
                + " [" + motivo + ", " + estadoJustificacion + "]";
    }
}