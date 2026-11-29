package com.yumjuice.main;

import com.yumjuice.controllers.GestorAusencias;
import com.yumjuice.controllers.GestorCobertura;
import com.yumjuice.controllers.GestorRestricciones;
import com.yumjuice.controllers.GestorTrabajadores;
import com.yumjuice.controllers.GestorTurnos;
import com.yumjuice.controllers.ResultadoCobertura;
import com.yumjuice.exceptions.DatoInvalidoException;
import com.yumjuice.models.Asignacion;
import com.yumjuice.models.Ausencia;
import com.yumjuice.models.EstadoJustificacion;
import com.yumjuice.models.MotivoAusencia;
import com.yumjuice.models.SolicitudCobertura;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;

public class PruebasModulo2 {

    public static void main(String[] args) throws Exception {
        vf03();
        vf04();
        casosDeError();
        solicitudDuplicada();
    }

    // VF03: caso normal
    private static void vf03() throws Exception {
        titulo("VF03 - Registro de ausencia y generación de cobertura (caso normal)");
        Escenario e = new Escenario();
        Trabajador ana = e.crear(1, "Ana", DayOfWeek.THURSDAY);
        Trabajador luis = e.crear(2, "Luis", DayOfWeek.MONDAY, DayOfWeek.THURSDAY);
        e.crear(3, "Marta", DayOfWeek.THURSDAY);
        Trabajador pedro = e.crear(4, "Pedro", DayOfWeek.THURSDAY);

        LocalDate jueves = LocalDate.of(2026, 12, 10);
        // Luis ya tiene 8 horas esa semana (lunes), Marta 0
        Turno lunes = e.turnos.registrarTurno(LocalDate.of(2026, 12, 7), LocalTime.of(8, 0), LocalTime.of(16, 0), 1);
        e.turnos.asignarYConfirmar(luis, lunes);

        Turno t5 = e.turnos.registrarTurno(jueves, LocalTime.of(8, 0), LocalTime.of(16, 0), 2);
        e.turnos.asignarYConfirmar(ana, t5);
        e.turnos.asignarYConfirmar(pedro, t5);

        Ausencia ausencia = e.ausencias.registrar(1, jueves, jueves, MotivoAusencia.ENFERMEDAD,
                EstadoJustificacion.PENDIENTE, "");
        System.out.println("Ausencia registrada: " + ausencia);

        ResultadoCobertura r = e.cobertura.generarCobertura(ausencia);
        mostrarResultado(r);
        System.out.println("Estado del turno " + t5 + ": " + e.turnos.estadoDe(t5));

        SolicitudCobertura s = e.cobertura.proponerReasignacion();
        mostrarSolicitud(e, s);

        Asignacion nueva = e.cobertura.confirmarReemplazo(s);
        System.out.println("La gerente confirma: " + nueva);
        System.out.println("Estado del turno: " + e.turnos.estadoDe(t5) + " | solicitud: " + s.getEstado());
        for (Asignacion a : e.turnos.getAsignaciones()) {
            System.out.println("   " + a);
        }
    }

    // VF04: caso alternativo (todos los candidatos rechazados)
    private static void vf04() throws Exception {
        titulo("VF04 - Validación de candidatos (caso alternativo)");
        Escenario e = new Escenario();
        Trabajador ana = e.crear(1, "Ana", DayOfWeek.FRIDAY);
        Trabajador luis = e.crear(2, "Luis", DayOfWeek.FRIDAY);
        e.crear(3, "Marta", DayOfWeek.FRIDAY);

        LocalDate viernes = LocalDate.of(2026, 12, 11);
        Turno t6 = e.turnos.registrarTurno(viernes, LocalTime.of(8, 0), LocalTime.of(16, 0), 1);
        Turno otro = e.turnos.registrarTurno(viernes, LocalTime.of(8, 0), LocalTime.of(16, 0), 1);
        e.turnos.asignarYConfirmar(ana, t6);
        e.turnos.asignarYConfirmar(luis, otro);

        e.ausencias.registrar(3, viernes, viernes, MotivoAusencia.CALAMIDAD_DOMESTICA,
                EstadoJustificacion.PENDIENTE, "");
        Ausencia ausenciaAna = e.ausencias.registrar(1, viernes, viernes, MotivoAusencia.ENFERMEDAD,
                EstadoJustificacion.PENDIENTE, "");

        mostrarResultado(e.cobertura.generarCobertura(ausenciaAna));
        SolicitudCobertura s = e.cobertura.proponerReasignacion();
        mostrarSolicitud(e, s);
        System.out.println("Estado del turno " + t6 + ": " + e.turnos.estadoDe(t6));
        for (String alerta : e.cobertura.getAlertas()) {
            System.out.println(alerta);
        }
    }

    // Casos con datos incorrectos (validaciones V1 a V6)
    private static void casosDeError() throws Exception {
        titulo("Casos de error en el registro de ausencias");
        Escenario e = new Escenario();
        e.crear(1, "Ana", DayOfWeek.THURSDAY);
        LocalDate d10 = LocalDate.of(2026, 12, 10);
        LocalDate d11 = LocalDate.of(2026, 12, 11);

        intentar("Fecha de fin anterior al inicio", () ->
                e.ausencias.registrar(1, d11, d10, MotivoAusencia.ENFERMEDAD, EstadoJustificacion.PENDIENTE, ""));
        intentar("Trabajador inexistente", () ->
                e.ausencias.registrar(99, d10, d10, MotivoAusencia.ENFERMEDAD, EstadoJustificacion.PENDIENTE, ""));
        intentar("Fecha con formato inválido", () -> GestorAusencias.parsearFecha("2026-13-45", "fecha de inicio"));
        intentar("Motivo fuera de la enumeración", () -> GestorAusencias.parsearMotivo("VACACIONES"));

        e.ausencias.registrar(1, d10, LocalDate.of(2026, 12, 12), MotivoAusencia.ENFERMEDAD,
                EstadoJustificacion.PENDIENTE, "");
        intentar("Ausencia duplicada (período coincidente)", () ->
                e.ausencias.registrar(1, d11, d11, MotivoAusencia.ENFERMEDAD, EstadoJustificacion.PENDIENTE, ""));
        intentar("Resolver justificación con estado PENDIENTE", () ->
                e.ausencias.resolverJustificacion(1, EstadoJustificacion.PENDIENTE));
    }

    // V8: dos ausencias sobre el mismo turno actualizan la misma solicitud
    private static void solicitudDuplicada() throws Exception {
        titulo("Solicitud duplicada (V8): se actualiza, no se duplica");
        Escenario e = new Escenario();
        Trabajador ana = e.crear(1, "Ana", DayOfWeek.THURSDAY);
        Trabajador luis = e.crear(2, "Luis", DayOfWeek.THURSDAY);
        LocalDate jueves = LocalDate.of(2026, 12, 10);
        Turno t = e.turnos.registrarTurno(jueves, LocalTime.of(8, 0), LocalTime.of(16, 0), 2);
        e.turnos.asignarYConfirmar(ana, t);
        e.turnos.asignarYConfirmar(luis, t);

        mostrarResultado(e.cobertura.generarCobertura(
                e.ausencias.registrar(1, jueves, jueves, MotivoAusencia.ENFERMEDAD, EstadoJustificacion.PENDIENTE, "")));
        mostrarResultado(e.cobertura.generarCobertura(
                e.ausencias.registrar(2, jueves, jueves, MotivoAusencia.FUERZA_MAYOR, EstadoJustificacion.PENDIENTE, "")));
        System.out.println("Solicitudes en cola: " + e.cobertura.solicitudesEnOrden());
    }

    // ---------------- utilidades de impresión ----------------
    private static void titulo(String texto) {
        System.out.println();
        System.out.println("==== " + texto + " ====");
    }

    private static void mostrarResultado(ResultadoCobertura r) {
        for (Asignacion a : r.getAsignacionesAfectadas()) {
            System.out.println("Asignación afectada: " + a);
        }
        for (String m : r.getMensajes()) {
            System.out.println(m);
        }
    }

    private static void mostrarSolicitud(Escenario e, SolicitudCobertura s) {
        System.out.println("Solicitud atendida: " + s);
        LocalDate lunes = s.getTurno().getFecha().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (Trabajador t : s.getCandidatos()) {
            System.out.println("   Candidato: " + t + " | horas semana: " + e.turnos.horasAcumuladas(t, lunes));
        }
        for (String motivo : s.getMotivosRechazo()) {
            System.out.println("   Rechazado: " + motivo);
        }
        System.out.println("   Propuesta: " + (s.getCandidatoPropuesto() == null ? "ninguna" : s.getCandidatoPropuesto()));
    }

    private interface Accion {
        void ejecutar() throws Exception;
    }

    private static void intentar(String descripcion, Accion accion) {
        try {
            accion.ejecutar();
            System.out.println("  [!] " + descripcion + ": se esperaba un error y no ocurrió.");
        } catch (Exception ex) {
            System.out.println("  OK " + descripcion + " -> " + ex.getMessage());
        }
    }

    /** Arma gestores nuevos para cada caso de prueba. */
    private static class Escenario {
        final GestorTrabajadores trabajadores = new GestorTrabajadores();
        final GestorRestricciones restricciones = new GestorRestricciones();
        final GestorTurnos turnos = new GestorTurnos(trabajadores, restricciones);
        final GestorAusencias ausencias = new GestorAusencias(trabajadores);
        final GestorCobertura cobertura = new GestorCobertura(turnos, trabajadores, ausencias, restricciones);

        Escenario() {
            cobertura.setFechaReferencia(LocalDate.of(2026, 12, 1));
        }

        Trabajador crear(int id, String nombre, DayOfWeek... dias) throws DatoInvalidoException {
            Trabajador t = new Trabajador(id, nombre, "Cajero");
            for (DayOfWeek d : dias) {
                t.agregarDisponibilidad(d, LocalTime.of(7, 0), LocalTime.of(17, 0));
            }
            trabajadores.registrar(t);
            return t;
        }
    }
}
