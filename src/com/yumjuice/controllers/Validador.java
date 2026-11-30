package com.yumjuice.controllers;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.yumjuice.models.Asignacion;
import com.yumjuice.models.Ausencia;
import com.yumjuice.models.RangoHorario;
import com.yumjuice.exceptions.ReglaNegocioException;
import com.yumjuice.models.Trabajador;

/**
 * Todas las reglas de negocio en un solo lugar. Lo usan los dos módulos:
 * el Módulo 1 para planificar y el Módulo 2 para validar reemplazos.
 */
public class Validador {

    // ===== Parámetros: se cambian aquí sin tocar la lógica =====
    public static final RangoHorario HORARIO_LOCAL = new RangoHorario(LocalTime.of(8, 0), LocalTime.of(17, 0));
    public static final RangoHorario ALMUERZO = new RangoHorario(LocalTime.of(12, 0), LocalTime.of(13, 0));
    public static final double HORAS_MAX_TURNO = 8;   // Art. 47 Código del Trabajo (verificar texto vigente)
    public static final double HORAS_MAX_SEMANA = 40; // Art. 47 Código del Trabajo (verificar texto vigente)
    public static final int DESCANSO_MIN_HORAS = 12;  // política interna (RN-05)
    public static final int UMBRAL_FALTAS_MES = 3;    // política interna: alerta a la gerente
    static final double EPS = 1e-6;                   // tolerancia al comparar horas decimales

    private final Datos datos;

    public Validador(Datos datos) {
        this.datos = datos;
    }

    /** Horas trabajadas de un rango, sin contar la hora de almuerzo. */
    public static double horasEfectivas(RangoHorario r) {
        RangoHorario almuerzo = r.interseccion(ALMUERZO);
        return r.horas() - (almuerzo == null ? 0 : almuerzo.horas());
    }

    /**
     * Revisa si el trabajador puede cubrir ese rango en esa fecha.
     * Devuelve la regla que se incumple o null si puede. No lanza la excepción:
     * así sirve igual para filtrar candidatos (descartar y seguir) que para
     * rechazar una operación (el que llama hace "throw").
     */
    public ReglaNegocioException reglaIncumplida(Trabajador t, LocalDate fecha, RangoHorario r) {
        if (!t.isActivo())
            return new ReglaNegocioException("INACTIVO", t + " está inactivo.");
        if (!HORARIO_LOCAL.contiene(r))
            return new ReglaNegocioException("FUERA-DE-LOCAL",
                    "El horario " + r + " está fuera del horario del local (" + HORARIO_LOCAL + ").");
        if (horasEfectivas(r) > HORAS_MAX_TURNO + EPS)
            return new ReglaNegocioException("ART-47-DIARIA",
                    "El turno supera las " + (int) HORAS_MAX_TURNO + " horas diarias.");
        if (!t.disponibleEn(fecha.getDayOfWeek(), r))
            return new ReglaNegocioException("RN-02", t + " no está disponible el " + fecha + " en " + r + ".");

        for (Ausencia a : datos.ausencias)
            if (a.getTrabajador() == t && a.tramo(fecha, r) != null)
                return new ReglaNegocioException("AUSENCIA", t + " tiene una ausencia registrada que coincide con ese horario.");

        LocalDateTime ini = fecha.atTime(r.inicio());
        LocalDateTime fin = fecha.atTime(r.fin());
        for (Asignacion a : datos.asignaciones) {
            if (a.trabajador() != t || !a.activa()) continue;
            if (a.cruza(fecha, r))
                return new ReglaNegocioException("RN-01",
                        t + " se cruza con el turno " + a.turno().id() + " (" + a.rango() + ").");
            // Sin cruce, una de las dos va antes: se mide el descanso entre ambas.
            Duration descanso = a.fin().isAfter(ini)
                    ? Duration.between(fin, a.inicio())
                    : Duration.between(a.fin(), ini);
            if (descanso.compareTo(Duration.ofHours(DESCANSO_MIN_HORAS)) < 0)
                return new ReglaNegocioException("RN-05",
                        t + " no tendría el descanso mínimo de " + DESCANSO_MIN_HORAS + " h respecto al turno " + a.turno().id() + ".");
        }

        if (datos.horasSemana(t, fecha) + horasEfectivas(r) > HORAS_MAX_SEMANA + EPS)
            return new ReglaNegocioException("ART-47-SEMANAL",
                    t + " superaría las " + (int) HORAS_MAX_SEMANA + " horas semanales.");
        return null;
    }

    /** Igual que reglaIncumplida(), pero lanza la excepción si hay incumplimiento. */
    public void exigir(Trabajador t, LocalDate fecha, RangoHorario r) {
        ReglaNegocioException v = reglaIncumplida(t, fecha, r);
        if (v != null) throw v;
    }

    /** Aviso (no bloqueante): el trabajador debe tener 2 días consecutivos libres en la semana. */
    public boolean tieneDescansoSemanal(Trabajador t, LocalDate semana) {
        LocalDate lunes = Datos.lunesDe(semana);
        for (int i = 0; i < 6; i++) {
            if (!trabaja(t, lunes.plusDays(i)) && !trabaja(t, lunes.plusDays(i + 1))) return true;
        }
        return false;
    }

    private boolean trabaja(Trabajador t, LocalDate dia) {
        return datos.asignaciones.stream()
                .anyMatch(a -> a.trabajador() == t && a.activa() && a.fecha().equals(dia));
    }
}
