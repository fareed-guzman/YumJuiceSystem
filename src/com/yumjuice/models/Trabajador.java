package com.yumjuice.models;

import com.yumjuice.exceptions.ReglaNegocioException;

import java.time.DayOfWeek;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public class Trabajador {
    private final int id;
    private final String nombre;
    private final String cargo;
    private boolean activo = true;
    private final Map<DayOfWeek, RangoHorario> disponibilidad = new EnumMap<>(DayOfWeek.class);

    public Trabajador(int id, String nombre, String cargo) {
        this.id = id;
        this.nombre = nombre;
        this.cargo = cargo;
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCargo() { return cargo; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public Map<DayOfWeek, RangoHorario> getDisponibilidad() {
        return Collections.unmodifiableMap(disponibilidad);
    }

    public void agregarDisponibilidad(DayOfWeek dia, RangoHorario rango) {
        if (disponibilidad.containsKey(dia))
            throw new ReglaNegocioException("DISPONIBILIDAD-DUPLICADA",
                    nombre + " ya tiene disponibilidad registrada para ese día (" + disponibilidad.get(dia) + ").");
        disponibilidad.put(dia, rango);
    }

    public boolean disponibleEn(DayOfWeek dia, RangoHorario rango) {
        RangoHorario disp = disponibilidad.get(dia);
        return disp != null && disp.contiene(rango);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
