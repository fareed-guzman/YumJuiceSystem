package com.yumjuice.controllers;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.yumjuice.models.SolicitudCobertura;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

/**
 * INTEGRACIÓN: punto único de ensamblaje de los dos módulos.
 *  - Crea UNA sola instancia de Datos y la entrega al Módulo 1 (Planificador)
 *    y al Módulo 2 (GestorCobertura), de modo que ambos trabajan sobre la misma información.
 *  - Ambos módulos comparten el mismo Validador (reglas de negocio).
 *  - Ofrece procesos que cruzan los dos módulos (alertas y resumen semanal).
 * La interfaz gráfica solo habla con esta clase.
 */
public class SistemaYumJuice {

    /** Conteo de turnos de una semana según su estado de cobertura. */
    public record ResumenSemana(int turnos, int cubiertos, int parciales, int descubiertos, int solicitudesPendientes) { }

    private final LocalDate hoy;
    private final Datos datos = new Datos();
    private final Validador validador = new Validador(datos);
    private final Planificador planificador = new Planificador(datos, validador);
    private final GestorCobertura cobertura;

    public SistemaYumJuice(LocalDate hoy) {
        this.hoy = hoy;
        this.cobertura = new GestorCobertura(datos, validador, hoy);
    }

    public LocalDate hoy() { return hoy; }
    public Datos datos() { return datos; }
    public Validador validador() { return validador; }
    public Planificador planificador() { return planificador; }
    public GestorCobertura cobertura() { return cobertura; }

    /** Turnos de la semana (lunes a domingo) de la fecha dada, en orden cronológico. */
    public List<Turno> turnosDeSemana(LocalDate semana) {
        LocalDate lunes = Datos.lunesDe(semana);
        LocalDate domingo = lunes.plusDays(6);
        return datos.turnos.values().stream()
                .filter(t -> !t.fecha().isBefore(lunes) && !t.fecha().isAfter(domingo))
                .sorted(Comparator.comparing(Turno::fecha)
                        .thenComparing(t -> t.rango().inicio())
                        .thenComparingInt(Turno::id))
                .toList();
    }

    /** Todos los turnos registrados, en orden cronológico. */
    public List<Turno> todosLosTurnos() {
        return datos.turnos.values().stream()
                .sorted(Comparator.comparing(Turno::fecha)
                        .thenComparing(t -> t.rango().inicio())
                        .thenComparingInt(Turno::id))
                .toList();
    }

    /** Turnos que hoy tienen una solicitud de cobertura pendiente (Módulo 2), por urgencia. */
    public List<Turno> turnosAfectados() {
        return cobertura.solicitudes().stream().map(SolicitudCobertura::turno).toList();
    }

    /**
     * Avisos para la gerente que combinan ambos módulos: turnos sin personal completo y
     * falta de descanso semanal (Módulo 1) más trabajadores que superan el umbral de faltas
     * injustificadas del mes (Módulo 2).
     */
    public List<String> alertas(LocalDate semana) {
        List<String> alertas = new ArrayList<>(planificador.avisos(semana));
        YearMonth mes = YearMonth.from(semana);
        for (Trabajador t : datos.trabajadores.values())
            if (cobertura.superaUmbralFaltas(t, mes))
                alertas.add(t + " acumula " + cobertura.faltasInjustificadas(t, mes)
                        + " faltas injustificadas en " + mes + " (umbral: " + Validador.UMBRAL_FALTAS_MES + ").");
        return alertas;
    }

    public ResumenSemana resumen(LocalDate semana) {
        int cubiertos = 0, parciales = 0, descubiertos = 0;
        List<Turno> turnos = turnosDeSemana(semana);
        for (Turno t : turnos) {
            switch (datos.cobertura(t)) {
                case CUBIERTO -> cubiertos++;
                case PARCIAL -> parciales++;
                case DESCUBIERTO -> descubiertos++;
            }
        }
        return new ResumenSemana(turnos.size(), cubiertos, parciales, descubiertos, cobertura.solicitudes().size());
    }
}