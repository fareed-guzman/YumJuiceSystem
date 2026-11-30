package com.yumjuice.models;

import com.yumjuice.exceptions.ReglaNegocioException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/**
 * Ausencia de un trabajador entre dos fechas. Si "horas" es null cubre el día
 * completo; si no, solo ese rango en cada día del período.
 * El motivo (lo que dice el trabajador) y la justificación (lo que decide la
 * gerente) son datos independientes.
 */
public class Ausencia {

    public enum Motivo { ENFERMEDAD, CALAMIDAD_DOMESTICA, FUERZA_MAYOR, PERMISO_AUTORIZADO, SIN_MOTIVO }

    public enum Justificacion { PENDIENTE, ACEPTADA, RECHAZADA }

    private final int id;
    private final Trabajador trabajador;
    private final LocalDate desde;
    private final LocalDate hasta;
    private final RangoHorario horas;
    private final Motivo motivo;
    private Justificacion justificacion;
    private final String documento;

    public Ausencia(int id, Trabajador trabajador, LocalDate desde, LocalDate hasta, RangoHorario horas,
                    Motivo motivo, Justificacion justificacion, String documento) {
        if (trabajador == null || desde == null || hasta == null || motivo == null || justificacion == null)
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "Complete trabajador, fechas, motivo y estado de justificación.");
        if (hasta.isBefore(desde))
            throw new ReglaNegocioException("FECHAS", "La fecha de fin no puede ser anterior a la de inicio.");
        this.id = id;
        this.trabajador = trabajador;
        this.desde = desde;
        this.hasta = hasta;
        this.horas = horas;
        this.motivo = motivo;
        this.justificacion = justificacion;
        this.documento = documento;
    }

    public int getId() { return id; }
    public Trabajador getTrabajador() { return trabajador; }
    public LocalDate getDesde() { return desde; }
    public LocalDate getHasta() { return hasta; }
    public RangoHorario getHoras() { return horas; }
    public Motivo getMotivo() { return motivo; }
    public Justificacion getJustificacion() { return justificacion; }
    public void setJustificacion(Justificacion j) { this.justificacion = j; }
    public String getDocumento() { return documento; }

    /** Tramo de ese día y rango que la ausencia deja sin trabajador, o null si no los toca. */
    public RangoHorario tramo(LocalDate dia, RangoHorario rango) {
        if (dia.isBefore(desde) || dia.isAfter(hasta)) return null;
        return horas == null ? rango : horas.interseccion(rango);
    }

    /** true si las dos ausencias coinciden en algún día y hora (para detectar duplicados). */
    public boolean solapaCon(Ausencia o) {
        boolean fechas = !desde.isAfter(o.hasta) && !o.desde.isAfter(hasta);
        boolean horario = horas == null || o.horas == null || horas.cruza(o.horas);
        return fechas && horario;
    }

    /** Solo cuenta como falta injustificada cuando la gerente la rechazó. */
    public boolean injustificada() {
        return justificacion == Justificacion.RECHAZADA;
    }

    /** Días de la ausencia que caen dentro del mes indicado. */
    public int diasEnMes(YearMonth mes) {
        LocalDate ini = desde.isBefore(mes.atDay(1)) ? mes.atDay(1) : desde;
        LocalDate fin = hasta.isAfter(mes.atEndOfMonth()) ? mes.atEndOfMonth() : hasta;
        return fin.isBefore(ini) ? 0 : (int) ChronoUnit.DAYS.between(ini, fin) + 1;
    }

    @Override
    public String toString() {
        return trabajador + " | " + desde + (desde.equals(hasta) ? "" : " a " + hasta)
                + (horas == null ? "" : " " + horas) + " | " + motivo + " | " + justificacion;
    }
}
