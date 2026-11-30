package com.yumjuice.controllers;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.yumjuice.models.Asignacion;
import com.yumjuice.models.Ausencia;
import com.yumjuice.exceptions.ReglaNegocioException;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

/**
 * Información compartida por los dos módulos. Es la única fuente de datos:
 * Planificador y GestorCobertura reciben la misma instancia.
 package com.yumjuice.controllers;

 import java.time.DayOfWeek;
 import java.time.LocalDate;
 import java.time.temporal.TemporalAdjusters;
 import java.util.ArrayList;
 import java.util.LinkedHashMap;
 import java.util.List;
 import java.util.Map;

 import com.yumjuice.models.Asignacion;
 import com.yumjuice.models.Ausencia;
 import com.yumjuice.exceptions.ReglaNegocioException;
 import com.yumjuice.models.Trabajador;
 import com.yumjuice.models.Turno;

 /**
 * Información compartida por los dos módulos. Es la única fuente de datos:
 * Planificador y GestorCobertura reciben la misma instancia.
 */
public class Datos {
    public final Map<Integer, Trabajador> trabajadores = new LinkedHashMap<>();
    public final Map<Integer, Turno> turnos = new LinkedHashMap<>();
    public final List<Asignacion> asignaciones = new ArrayList<>();
    public final List<Ausencia> ausencias = new ArrayList<>();

    /** Lunes de la semana a la que pertenece la fecha. */
    public static LocalDate lunesDe(LocalDate fecha) {
        return fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public Trabajador trabajador(int id) {
        Trabajador t = trabajadores.get(id);
        if (t == null) throw new ReglaNegocioException("NO-EXISTE", "No existe un trabajador con id " + id + ".");
        return t;
    }

    public Turno turno(int id) {
        Turno t = turnos.get(id);
        if (t == null) throw new ReglaNegocioException("NO-EXISTE", "No existe un turno con id " + id + ".");
        return t;
    }

    public int siguienteIdTurno() {
        return turnos.keySet().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
    }

    /** Horas efectivas activas del trabajador en la semana (lunes a domingo) de la fecha dada. */
    public double horasSemana(Trabajador t, LocalDate semana) {
        LocalDate lunes = lunesDe(semana);
        LocalDate domingo = lunes.plusDays(6);
        return asignaciones.stream()
                .filter(a -> a.trabajador() == t && a.activa()
                        && !a.fecha().isBefore(lunes) && !a.fecha().isAfter(domingo))
                .mapToDouble(a -> Validador.horasEfectivas(a.rango()))
                .sum();
    }

    /** Todas las asignaciones del turno, incluidas las canceladas (historial). */
    public List<Asignacion> asignacionesDe(Turno turno) {
        return asignaciones.stream().filter(a -> a.turno().id() == turno.id()).toList();
    }

    public boolean asignado(Trabajador t, Turno turno) {
        return asignaciones.stream()
                .anyMatch(a -> a.activa() && a.trabajador() == t && a.turno().id() == turno.id());
    }

    private double horasCubiertas(Turno turno) {
        return asignaciones.stream()
                .filter(a -> a.activa() && a.turno().id() == turno.id())
                .mapToDouble(a -> Validador.horasEfectivas(a.rango()))
                .sum();
    }

    /** Cantidad de personas que aún faltan para completar el turno (por horas cubiertas). */
    public int faltantes(Turno turno) {
        double porPersona = Validador.horasEfectivas(turno.rango());
        double cubiertas = horasCubiertas(turno) / porPersona;
        return Math.max(0, (int) Math.ceil(turno.requeridos() - cubiertas - Validador.EPS));
    }

    public Turno.Cobertura cobertura(Turno turno) {
        if (faltantes(turno) == 0) return Turno.Cobertura.CUBIERTO;
        return horasCubiertas(turno) > Validador.EPS ? Turno.Cobertura.PARCIAL : Turno.Cobertura.DESCUBIERTO;
    }
}