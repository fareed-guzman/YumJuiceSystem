package com.yumjuice.controllers;

import com.yumjuice.exceptions.AsignacionNoPermitidaException;
import com.yumjuice.exceptions.DatoInvalidoException;
import com.yumjuice.models.Asignacion;
import com.yumjuice.models.Ausencia;
import com.yumjuice.models.EstadoAsignacion;
import com.yumjuice.models.EstadoSolicitud;
import com.yumjuice.models.SolicitudCobertura;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public class GestorCobertura {
    private final GestorTurnos gestorTurnos;
    private final GestorTrabajadores gestorTrabajadores;
    private final GestorAusencias gestorAusencias;
    private final GestorRestricciones validador;

    // Cola de prioridad: orden de atención (usa compareTo de SolicitudCobertura)
    private final PriorityQueue<SolicitudCobertura> cola = new PriorityQueue<>();
    // Índice por id de turno: evita solicitudes duplicadas (solo solicitudes activas)
    private final Map<Integer, SolicitudCobertura> solicitudesPorTurno = new HashMap<>();
    private final List<String> alertas = new ArrayList<>();

    private int siguienteIdSolicitud = 1;
    private long siguienteOrden = 1;
    private LocalDate fechaReferencia = LocalDate.now();   // "futuras" = desde esta fecha

    public GestorCobertura(GestorTurnos gestorTurnos, GestorTrabajadores gestorTrabajadores,
                           GestorAusencias gestorAusencias, GestorRestricciones validador) {
        this.gestorTurnos = gestorTurnos;
        this.gestorTrabajadores = gestorTrabajadores;
        this.gestorAusencias = gestorAusencias;
        this.validador = validador;
    }

    public void setFechaReferencia(LocalDate fechaReferencia) {
        this.fechaReferencia = fechaReferencia;
    }

    // ------------------------------------------------------------------
    // 1. Detección de turnos afectados (algoritmo O(n) sobre las asignaciones)
    // ------------------------------------------------------------------
    public ResultadoCobertura generarCobertura(Ausencia ausencia) throws DatoInvalidoException {
        if (ausencia == null) {
            throw new DatoInvalidoException("No hay ausencia que procesar.");
        }

        ResultadoCobertura resultado = new ResultadoCobertura();
        List<Turno> turnosAfectados = new ArrayList<>();

        for (Asignacion a : gestorTurnos.getAsignaciones()) {
            if (a.getTrabajador() != ausencia.getTrabajador() || !a.esVigente()) {
                continue;
            }
            Turno turno = a.getTurno();
            if (turno.getFecha().isBefore(fechaReferencia) || !ausencia.afectaTurno(turno)) {
                continue;
            }
            a.marcarAfectada();   // se conserva la asignación original (trazabilidad)
            resultado.getAsignacionesAfectadas().add(a);
            if (!turnosAfectados.contains(turno)) {
                turnosAfectados.add(turno);
            }
        }

        // V7
        if (turnosAfectados.isEmpty()) {
            resultado.getMensajes().add("La ausencia se registró, pero no afecta turnos futuros: "
                    + "no genera solicitudes de cobertura.");
            return resultado;
        }

        for (Turno turno : turnosAfectados) {
            SolicitudCobertura s = crearOActualizarSolicitud(turno, resultado);
            if (s != null && !resultado.getSolicitudes().contains(s)) {
                resultado.getSolicitudes().add(s);
            }
        }
        return resultado;
    }

    // V8: si ya hay solicitud activa para el turno, se actualiza (no se duplica)
    private SolicitudCobertura crearOActualizarSolicitud(Turno turno, ResultadoCobertura resultado)
            throws DatoInvalidoException {

        int faltante = turno.getPersonalRequerido() - gestorTurnos.contarVigentes(turno);
        SolicitudCobertura existente = solicitudesPorTurno.get(turno.getIdTurno());

        if (faltante <= 0) {
            if (existente != null) {
                cola.remove(existente);
                solicitudesPorTurno.remove(turno.getIdTurno());
                existente.setEstado(EstadoSolicitud.CANCELADA);
            }
            resultado.getMensajes().add("T" + turno.getIdTurno() + " sigue cubierto con el resto del personal: "
                    + "no requiere reemplazo.");
            return null;
        }

        if (existente != null) {
            cola.remove(existente);                 // O(n): se saca y se vuelve a insertar
            existente.actualizarFaltante(faltante); // cambió la prioridad
            cola.add(existente);                    // O(log n)
            resultado.getMensajes().add("Se actualizó la solicitud S" + existente.getIdSolicitud()
                    + " de T" + turno.getIdTurno() + " (faltan " + faltante + ").");
            return existente;
        }

        SolicitudCobertura nueva = new SolicitudCobertura(siguienteIdSolicitud, turno, faltante, siguienteOrden);
        siguienteIdSolicitud++;
        siguienteOrden++;
        solicitudesPorTurno.put(turno.getIdTurno(), nueva);
        cola.add(nueva);
        resultado.getMensajes().add("Se creó la solicitud S" + nueva.getIdSolicitud()
                + " para T" + turno.getIdTurno() + " (faltan " + faltante + ").");
        return nueva;
    }

    // ------------------------------------------------------------------
    // 2. Búsqueda de candidatos (V9 a V13) y propuesta de reemplazo
    // ------------------------------------------------------------------
    public List<Trabajador> buscarCandidatos(SolicitudCobertura solicitud, List<String> rechazos) {
        Turno turno = solicitud.getTurno();
        List<Trabajador> candidatos = new ArrayList<>();

        for (Trabajador t : gestorTrabajadores.listarTodos()) {
            if (solicitud.fueRechazado(t) || yaTieneAsignacion(t, turno)) {
                continue;
            }
            if (!t.isActivo()) {                                            // V10
                rechazos.add(t.getNombre() + " se descarta: está inactivo.");
                continue;
            }
            if (!t.estaDisponible(turno)) {                                 // V9 (RN-02)
                rechazos.add(t.getNombre() + " se descarta: no está disponible en el horario de T"
                        + turno.getIdTurno() + ".");
                continue;
            }
            if (gestorAusencias.tieneAusencia(t, turno)) {                  // V11
                rechazos.add(t.getNombre() + " se descarta: tiene una ausencia registrada que coincide con T"
                        + turno.getIdTurno() + ".");
                continue;
            }
            String conflicto = validador.motivoConflicto(t, turno,          // V12 y V13
                    gestorTurnos.asignacionesVigentesDe(t));
            if (conflicto != null) {
                rechazos.add(conflicto);
                continue;
            }
            candidatos.add(t);
        }

        // Menor carga horaria semanal primero; empate por id
        final LocalDate lunes = turno.getFecha().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        candidatos.sort((a, b) -> {
            int c = Double.compare(gestorTurnos.horasAcumuladas(a, lunes), gestorTurnos.horasAcumuladas(b, lunes));
            if (c != 0) {
                return c;
            }
            return Integer.compare(a.getIdTrabajador(), b.getIdTrabajador());
        });
        return candidatos;
    }

    /** Extrae la solicitud más prioritaria (poll) y le busca reemplazo. No asigna nada definitivo. */
    public SolicitudCobertura proponerReasignacion() throws DatoInvalidoException {
        SolicitudCobertura s = cola.poll();   // O(log n)
        if (s == null) {
            throw new DatoInvalidoException("No hay solicitudes de cobertura pendientes.");
        }

        List<String> rechazos = new ArrayList<>();
        List<Trabajador> candidatos = buscarCandidatos(s, rechazos);
        s.registrarResultadoBusqueda(candidatos, rechazos);

        if (candidatos.isEmpty()) {
            s.setEstado(EstadoSolicitud.SIN_CANDIDATOS);
            alertas.add("ALERTA: T" + s.getTurno().getIdTurno() + " queda "
                    + gestorTurnos.estadoDe(s.getTurno()).name().toUpperCase()
                    + ": no hay candidatos válidos para " + s.getPersonalFaltante() + " puesto(s).");
        } else {
            s.setEstado(EstadoSolicitud.PROPUESTA);
        }
        return s;
    }

    // ------------------------------------------------------------------
    // 3. Decisión de la gerente
    // ------------------------------------------------------------------
    public Asignacion confirmarReemplazo(SolicitudCobertura s)
            throws DatoInvalidoException, AsignacionNoPermitidaException {

        if (s == null || s.getEstado() != EstadoSolicitud.PROPUESTA || s.getCandidatoPropuesto() == null) {
            throw new DatoInvalidoException("La solicitud no tiene una propuesta de reemplazo por confirmar.");
        }

        Trabajador reemplazo = s.getCandidatoPropuesto();
        Turno turno = s.getTurno();

        if (gestorAusencias.tieneAusencia(reemplazo, turno)) {
            throw new AsignacionNoPermitidaException(reemplazo.getNombre()
                    + " tiene una ausencia registrada que coincide con T" + turno.getIdTurno() + ".");
        }

        // Revalida con las reglas del Módulo 1 (disponibilidad, superposición, descanso)
        Asignacion nueva = gestorTurnos.asignarYConfirmar(reemplazo, turno);

        // La asignación original no se borra: queda como Reemplazada
        for (Asignacion a : gestorTurnos.getAsignaciones()) {
            if (a.getTurno() == turno && a.getEstado() == EstadoAsignacion.Afectada) {
                a.marcarReemplazada();
                break;
            }
        }

        int faltante = turno.getPersonalRequerido() - gestorTurnos.contarVigentes(turno);
        if (faltante > 0) {
            s.actualizarFaltante(faltante);   // aún faltan puestos: vuelve a la cola
            cola.add(s);
        } else {
            s.setEstado(EstadoSolicitud.CONFIRMADA);
            solicitudesPorTurno.remove(turno.getIdTurno());
        }
        return nueva;
    }

    /** La gerente descarta al candidato propuesto; la solicitud vuelve a la cola sin él. */
    public void rechazarReemplazo(SolicitudCobertura s) throws DatoInvalidoException {
        if (s == null || s.getEstado() != EstadoSolicitud.PROPUESTA) {
            throw new DatoInvalidoException("La solicitud no tiene una propuesta de reemplazo por rechazar.");
        }
        s.rechazarCandidatoPropuesto();
        cola.add(s);
    }

    /** Vuelve a intentar una solicitud que quedó SIN_CANDIDATOS (por ejemplo, tras cambiar disponibilidades). */
    public void reintentar(SolicitudCobertura s) throws DatoInvalidoException {
        if (s == null || s.getEstado() != EstadoSolicitud.SIN_CANDIDATOS) {
            throw new DatoInvalidoException("Solo se pueden reintentar solicitudes sin candidatos.");
        }
        s.reiniciarBusqueda();
        cola.add(s);
    }

    // ------------------------------------------------------------------
    // Consultas (para tablas y mensajes de la ventana)
    // ------------------------------------------------------------------
    /** Solicitudes en cola, ordenadas por prioridad (copia: no altera la cola). */
    public List<SolicitudCobertura> solicitudesEnOrden() {
        List<SolicitudCobertura> lista = new ArrayList<>(cola);
        Collections.sort(lista);
        return lista;
    }

    public SolicitudCobertura buscarSolicitudPorTurno(int idTurno) {
        return solicitudesPorTurno.get(idTurno);
    }

    public List<Asignacion> turnosAfectadosVigentes() {
        List<Asignacion> lista = new ArrayList<>();
        for (Asignacion a : gestorTurnos.getAsignaciones()) {
            if (a.getEstado() == EstadoAsignacion.Afectada) {
                lista.add(a);
            }
        }
        return lista;
    }

    public List<String> getAlertas() { return alertas; }

    private boolean yaTieneAsignacion(Trabajador t, Turno turno) {
        for (Asignacion a : gestorTurnos.getAsignaciones()) {
            if (a.getTrabajador() == t && a.getTurno() == turno && a.esVigente()) {
                return true;
            }
        }
        return false;
    }
}