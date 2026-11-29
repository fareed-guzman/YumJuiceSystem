package com.yumjuice.models;

import com.yumjuice.exceptions.DatoInvalidoException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class Trabajador {
    private final int idTrabajador;
    private final String nombre;
    private final String cargo;
    private boolean activo;
    private final Map<DayOfWeek, List<RangoHorario>> disponibilidad = new EnumMap<>(DayOfWeek.class);

    public Trabajador(int idTrabajador, String nombre, String cargo) throws DatoInvalidoException {
        if (idTrabajador <= 0) {
            throw new DatoInvalidoException("El identificador debe ser un entero positivo.");
        }
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new DatoInvalidoException("El nombre del trabajador es obligatorio.");
        }
        if (cargo == null || cargo.trim().isEmpty()) {
            throw new DatoInvalidoException("El cargo del trabajador es obligatorio.");
        }
        this.idTrabajador = idTrabajador;
        this.nombre = nombre.trim();
        this.cargo = cargo.trim();
        this.activo = true;
    }

    public void agregarDisponibilidad(DayOfWeek dia, LocalTime inicio, LocalTime fin) throws DatoInvalidoException {
        if (dia == null) {
            throw new DatoInvalidoException("El día de la disponibilidad es obligatorio.");
        }
        RangoHorario rango = new RangoHorario(inicio, fin);
        disponibilidad.computeIfAbsent(dia, d -> new ArrayList<>()).add(rango);
    }

    public boolean estaDisponible(Turno turno) {
        List<RangoHorario> rangos = disponibilidad.get(turno.getFecha().getDayOfWeek());
        if (rangos == null) {
            return false;
        }
        for (RangoHorario r : rangos) {
            if (r.contiene(turno.getHoraInicio(), turno.getHoraFin())) {
                return true;
            }
        }
        return false;
    }

    public int getIdTrabajador() { return idTrabajador; }
    public String getNombre() { return nombre; }
    public String getCargo() { return cargo; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public Map<DayOfWeek, List<RangoHorario>> getDisponibilidad() { return disponibilidad; }

    @Override
    public String toString() {
        return nombre + " (id " + idTrabajador + ")";
    }
}
