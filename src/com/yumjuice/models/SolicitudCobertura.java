package com.yumjuice.models;

import java.time.LocalDateTime;

/**
 * Necesidad de reemplazo de un turno en un tramo (hueco). Se ordena por:
 * 1) inicio del hueco más próximo, 2) más personal faltante, 3) orden de creación.
 */
public class SolicitudCobertura implements Comparable<SolicitudCobertura> {
    private final Turno turno;
    private RangoHorario hueco;
    private int faltantes = 1;
    private final long orden;

    public SolicitudCobertura(Turno turno, RangoHorario hueco, long orden) {
        this.turno = turno;
        this.hueco = hueco;
        this.orden = orden;
    }

    public Turno turno() { return turno; }
    public RangoHorario hueco() { return hueco; }
    public int faltantes() { return faltantes; }

    public LocalDateTime inicio() { return turno.fecha().atTime(hueco.inicio()); }

    /** Otro ausente en el mismo turno: el hueco crece y falta una persona más. */
    public void ampliar(RangoHorario otroHueco) {
        hueco = hueco.abarca(otroHueco);
        faltantes++;
    }

    public void cubrirUno() { faltantes--; }

    @Override
    public int compareTo(SolicitudCobertura o) {
        int c = inicio().compareTo(o.inicio());
        if (c != 0) return c;
        c = Integer.compare(o.faltantes, faltantes); // más faltantes primero
        if (c != 0) return c;
        return Long.compare(orden, o.orden);
    }

    @Override
    public String toString() {
        return "T" + turno.id() + " " + turno.fecha() + " " + hueco + " (faltan " + faltantes + ")";
    }
}
