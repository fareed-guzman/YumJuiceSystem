package com.yumjuice.controllers;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import com.yumjuice.models.Asignacion;
import com.yumjuice.models.RangoHorario;
import com.yumjuice.exceptions.ReglaNegocioException;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

/**
 * MÓDULO 1: planificación semanal y validación de turnos.
 * Registra trabajadores, disponibilidad y turnos; genera una propuesta
 * semanal que la gerente confirma o descarta. El sistema propone; la gerente decide (RN-04).
 */
public class Planificador {
    private final Datos datos;
    private final Validador validador;

    public Planificador(Datos datos, Validador validador) {
        this.datos = datos;
        this.validador = validador;
    }

    // ---------- Registro (funcionalidades de apoyo) ----------

    public Trabajador registrarTrabajador(int id, String nombre, String cargo) {
        if (id <= 0)
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "El identificador debe ser un entero positivo.");
        if (vacio(nombre) || vacio(cargo))
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "El nombre y el cargo son obligatorios.");
        if (datos.trabajadores.containsKey(id))
            throw new ReglaNegocioException("ID-DUPLICADO", "Ya existe un trabajador con id " + id + ".");
        Trabajador t = new Trabajador(id, nombre.trim(), cargo.trim());
        datos.trabajadores.put(id, t);
        return t;
    }

    public void registrarDisponibilidad(int idTrabajador, DayOfWeek dia, RangoHorario rango) {
        Trabajador t = datos.trabajador(idTrabajador);
        if (dia == null)
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "Seleccione el día de la semana.");
        if (!Validador.HORARIO_LOCAL.contiene(rango))
            throw new ReglaNegocioException("FUERA-DE-LOCAL",
                    "La disponibilidad debe estar dentro del horario del local (" + Validador.HORARIO_LOCAL + ").");
        if (Validador.horasEfectivas(rango) > Validador.HORAS_MAX_TURNO + Validador.EPS)
            throw new ReglaNegocioException("ART-47-DIARIA",
                    "La disponibilidad supera las " + (int) Validador.HORAS_MAX_TURNO + " horas diarias.");
        t.agregarDisponibilidad(dia, rango); // rechaza si ese día ya tiene una
    }

    public Turno registrarTurno(int id, LocalDate fecha, RangoHorario rango, int requeridos) {
        if (id <= 0)
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "El identificador del turno debe ser positivo.");
        if (datos.turnos.containsKey(id))
            throw new ReglaNegocioException("ID-DUPLICADO", "Ya existe un turno con id " + id + ".");
        Turno turno = new Turno(id, fecha, rango, requeridos); // valida fecha, rango y requeridos
        if (!Validador.HORARIO_LOCAL.contiene(rango))
            throw new ReglaNegocioException("FUERA-DE-LOCAL",
                    "El turno debe estar dentro del horario del local (" + Validador.HORARIO_LOCAL + ").");
        if (Validador.horasEfectivas(rango) > Validador.HORAS_MAX_TURNO + Validador.EPS)
            throw new ReglaNegocioException("ART-47-DIARIA",
                    "El turno supera las " + (int) Validador.HORAS_MAX_TURNO + " horas diarias.");
        datos.turnos.put(id, turno);
        return turno;
    }

    /** Crea un turno de apertura a cierre en cada día de la semana que aún no tenga turnos. */
    public List<Turno> crearTurnosBase(LocalDate semana, int requeridos) {
        LocalDate lunes = Datos.lunesDe(semana);
        List<Turno> creados = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate dia = lunes.plusDays(i);
            boolean existe = datos.turnos.values().stream().anyMatch(t -> t.fecha().equals(dia));
            if (!existe)
                creados.add(registrarTurno(datos.siguienteIdTurno(), dia, Validador.HORARIO_LOCAL, requeridos));
        }
        return creados;
    }

    /** Turno manual para casos especiales: la gerente decide, así que queda CONFIRMADA. */
    public Asignacion asignarManual(int idTurno, int idTrabajador) {
        Turno turno = datos.turno(idTurno);
        Trabajador t = datos.trabajador(idTrabajador);
        if (datos.faltantes(turno) == 0)
            throw new ReglaNegocioException("TURNO-COMPLETO", "El turno " + idTurno + " ya tiene el personal requerido.");
        validador.exigir(t, turno.fecha(), turno.rango());
        Asignacion a = new Asignacion(t, turno, turno.rango(), Asignacion.Estado.CONFIRMADA);
        datos.asignaciones.add(a);
        return a;
    }

    // ---------- Propuesta semanal ----------

    /**
     * Genera la propuesta de la semana: para cada turno (en orden cronológico)
     * elige entre los trabajadores válidos a los de menor carga semanal.
     * Reemplaza cualquier propuesta anterior.
     */
    public List<Asignacion> generarPropuesta(LocalDate semana) {
        if (datos.trabajadores.values().stream().allMatch(t -> t.getDisponibilidad().isEmpty()))
            throw new ReglaNegocioException("SIN-DISPONIBILIDAD", "Registre al menos una disponibilidad antes de generar la propuesta.");
        descartarPropuesta();

        List<Asignacion> nuevas = new ArrayList<>();
        for (Turno turno : turnosDeSemana(semana)) {
            List<Trabajador> elegidos = datos.trabajadores.values().stream()
                    .filter(t -> validador.reglaIncumplida(t, turno.fecha(), turno.rango()) == null)
                    .sorted(Comparator.comparingDouble((Trabajador t) -> datos.horasSemana(t, turno.fecha()))
                            .thenComparingInt(Trabajador::getId))
                    .limit(datos.faltantes(turno))
                    .toList();
            for (Trabajador t : elegidos) {
                Asignacion a = new Asignacion(t, turno, turno.rango(), Asignacion.Estado.PROPUESTA);
                datos.asignaciones.add(a);
                nuevas.add(a);
            }
        }
        return nuevas;
    }

    public List<Asignacion> propuesta() {
        return datos.asignaciones.stream().filter(a -> a.estado() == Asignacion.Estado.PROPUESTA).toList();
    }

    /** Confirma toda la propuesta o ninguna: si algo choca con un turno ya confirmado, no cambia nada. */
    public int confirmarPropuesta() {
        List<Asignacion> propuestas = propuesta();
        if (propuestas.isEmpty())
            throw new ReglaNegocioException("SIN-PROPUESTA", "No hay una propuesta para confirmar.");
        for (Asignacion p : propuestas)
            for (Asignacion c : datos.asignaciones)
                if (c.estado() == Asignacion.Estado.CONFIRMADA && c.trabajador() == p.trabajador()
                        && c.cruza(p.fecha(), p.rango()))
                    throw new ReglaNegocioException("RN-01",
                            p.trabajador() + " ya tiene confirmado el turno " + c.turno().id() + " en ese horario.");
        propuestas.forEach(p -> p.setEstado(Asignacion.Estado.CONFIRMADA));
        return propuestas.size();
    }

    /** Botón "Limpiar": descarta la propuesta sin tocar lo confirmado. */
    public void descartarPropuesta() {
        datos.asignaciones.removeIf(a -> a.estado() == Asignacion.Estado.PROPUESTA);
    }

    /** Avisos para la gerente: turnos sin personal completo (con el motivo de cada descarte) y falta de descanso semanal. */
    public List<String> avisos(LocalDate semana) {
        List<String> avisos = new ArrayList<>();
        for (Turno turno : turnosDeSemana(semana)) {
            if (datos.faltantes(turno) == 0) continue;
            String motivos = datos.trabajadores.values().stream()
                    .filter(t -> !datos.asignado(t, turno))
                    .map(t -> {
                        ReglaNegocioException v = validador.reglaIncumplida(t, turno.fecha(), turno.rango());
                        return v == null ? null : v.getMessage();
                    })
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining(" "));
            avisos.add(turno + ": " + datos.cobertura(turno) + (motivos.isEmpty() ? "" : " → " + motivos));
        }
        LocalDate lunes = Datos.lunesDe(semana);
        for (Trabajador t : datos.trabajadores.values())
            if (datos.horasSemana(t, lunes) > 0 && !validador.tieneDescansoSemanal(t, lunes))
                avisos.add(t + " no tiene 2 días consecutivos de descanso en la semana del " + lunes + ".");
        return avisos;
    }

    private List<Turno> turnosDeSemana(LocalDate semana) {
        LocalDate lunes = Datos.lunesDe(semana);
        LocalDate domingo = lunes.plusDays(6);
        return datos.turnos.values().stream()
                .filter(t -> !t.fecha().isBefore(lunes) && !t.fecha().isAfter(domingo))
                .sorted(Comparator.comparing(Turno::fecha)
                        .thenComparing(t -> t.rango().inicio())
                        .thenComparingInt(Turno::id))
                .toList();
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }
}