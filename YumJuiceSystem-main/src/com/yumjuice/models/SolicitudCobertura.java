package com.yumjuice.models;

import com.yumjuice.exceptions.DatoInvalidoException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SolicitudCobertura implements Comparable<SolicitudCobertura> {
    private final int idSolicitud;
    private final Turno turno;
    private final long orden;              // orden de creación (desempate)
    private int personalFaltante;
    private EstadoSolicitud estado;
    private Trabajador candidatoPropuesto;
    private final List<Trabajador> candidatos = new ArrayList<>();
    private final List<String> motivosRechazo = new ArrayList<>();
    private final Set<Integer> candidatosRechazados = new HashSet<>();

    public SolicitudCobertura(int idSolicitud, Turno turno, int personalFaltante, long orden)
            throws DatoInvalidoException {
        if (turno == null) {
            throw new DatoInvalidoException("La solicitud necesita un turno.");
        }
        if (personalFaltante < 1) {
            throw new DatoInvalidoException("El personal faltante debe ser al menos 1.");
        }
        this.idSolicitud = idSolicitud;
        this.turno = turno;
        this.personalFaltante = personalFaltante;
        this.orden = orden;
        this.estado = EstadoSolicitud.PENDIENTE;
    }

    /**
     * Prioridad: 1) turno que empieza antes, 2) mayor personal faltante,
     * 3) solicitud creada antes.
     */
    @Override
    public int compareTo(SolicitudCobertura otra) {
        int c = this.turno.inicio().compareTo(otra.turno.inicio());
        if (c != 0) {
            return c;
        }
        c = Integer.compare(otra.personalFaltante, this.personalFaltante);
        if (c != 0) {
            return c;
        }
        return Long.compare(this.orden, otra.orden);
    }

    /** Actualiza el faltante y reinicia la búsqueda de candidatos. */
    public void actualizarFaltante(int nuevoFaltante) {
        this.personalFaltante = nuevoFaltante;
        reiniciarBusqueda();
    }

    public void reiniciarBusqueda() {
        this.estado = EstadoSolicitud.PENDIENTE;
        this.candidatoPropuesto = null;
        this.candidatos.clear();
        this.motivosRechazo.clear();
    }

    public void registrarResultadoBusqueda(List<Trabajador> validos, List<String> rechazos) {
        candidatos.clear();
        candidatos.addAll(validos);
        motivosRechazo.clear();
        motivosRechazo.addAll(rechazos);
        candidatoPropuesto = validos.isEmpty() ? null : validos.get(0);
    }

    /** La gerente rechaza al candidato propuesto: no volverá a ofrecerse para esta solicitud. */
    public void rechazarCandidatoPropuesto() {
        if (candidatoPropuesto != null) {
            candidatosRechazados.add(candidatoPropuesto.getIdTrabajador());
        }
        reiniciarBusqueda();
    }

    public boolean fueRechazado(Trabajador t) {
        return candidatosRechazados.contains(t.getIdTrabajador());
    }

    public boolean esActiva() {
        return estado != EstadoSolicitud.CONFIRMADA && estado != EstadoSolicitud.CANCELADA;
    }

    public int getIdSolicitud() { return idSolicitud; }
    public Turno getTurno() { return turno; }
    public long getOrden() { return orden; }
    public int getPersonalFaltante() { return personalFaltante; }
    public EstadoSolicitud getEstado() { return estado; }
    public void setEstado(EstadoSolicitud estado) { this.estado = estado; }
    public Trabajador getCandidatoPropuesto() { return candidatoPropuesto; }
    public List<Trabajador> getCandidatos() { return candidatos; }
    public List<String> getMotivosRechazo() { return motivosRechazo; }

    @Override
    public String toString() {
        return "S" + idSolicitud + " -> " + turno + " | faltan " + personalFaltante + " | " + estado;
    }
}