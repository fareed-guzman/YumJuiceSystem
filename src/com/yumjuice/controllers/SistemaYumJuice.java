package com.yumjuice.controllers;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.yumjuice.models.SolicitudCobertura;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;


public class SistemaYumJuice {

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

    public List<Turno> todosLosTurnos() {
        return datos.turnos.values().stream()
                .sorted(Comparator.comparing(Turno::fecha)
                        .thenComparing(t -> t.rango().inicio())
                        .thenComparingInt(Turno::id))
                .toList();
    }

    public List<Turno> turnosAfectados() {
        return cobertura.solicitudes().stream().map(SolicitudCobertura::turno).toList();
    }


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