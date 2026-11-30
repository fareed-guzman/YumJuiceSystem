package com.yumjuice.controllers;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import com.yumjuice.models.Asignacion;
import com.yumjuice.models.Ausencia;
import com.yumjuice.models.RangoHorario;
import com.yumjuice.exceptions.ReglaNegocioException;
import com.yumjuice.models.SolicitudCobertura;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

/**
 * MÓDULO 2: ausencias y cobertura de turnos.
 *  - PriorityQueue: ordena las solicitudes pendientes por urgencia.
 *  - HashMap (id de turno -> solicitud): evita duplicados en O(1).
 * Una solicitud existe mientras falte cubrir algo; al resolverse sale de ambas estructuras.
 */
public class GestorCobertura {
    private final Datos datos;
    private final Validador validador;
    private final LocalDate hoy; // solo se atienden asignaciones desde hoy (las futuras)

    private final PriorityQueue<SolicitudCobertura> cola = new PriorityQueue<>();
    private final Map<Integer, SolicitudCobertura> porTurno = new HashMap<>();
    private long contador = 0;
    private int proximoIdAusencia = 1;

    public GestorCobertura(Datos datos, Validador validador, LocalDate hoy) {
        this.datos = datos;
        this.validador = validador;
        this.hoy = hoy;
    }

    // ---------- Ausencias ----------

    /**
     * Registra la ausencia, detecta las asignaciones afectadas (O(n)) y crea o
     * actualiza las solicitudes de cobertura. Una lista vacía significa que la
     * ausencia no afecta ningún turno futuro y no requiere cobertura.
     * "horas" null = día completo.
     */
    public List<SolicitudCobertura> registrarAusencia(int idTrabajador, LocalDate desde, LocalDate hasta,
            RangoHorario horas, Ausencia.Motivo motivo, Ausencia.Justificacion justificacion, String documento) {
        Trabajador t = datos.trabajador(idTrabajador);
        Ausencia nueva = new Ausencia(proximoIdAusencia, t, desde, hasta, horas, motivo, justificacion, documento);
        for (Ausencia a : datos.ausencias)
            if (a.getTrabajador() == t && a.solapaCon(nueva))
                throw new ReglaNegocioException("AUSENCIA-DUPLICADA",
                        t + " ya tiene una ausencia registrada que coincide con ese período.");
        proximoIdAusencia++;
        datos.ausencias.add(nueva);

        List<SolicitudCobertura> afectadas = new ArrayList<>();
        for (Asignacion a : List.copyOf(datos.asignaciones)) { // copia: recortar() agrega asignaciones
            if (a.trabajador() != t || !a.activa() || a.fecha().isBefore(hoy)) continue;
            RangoHorario hueco = nueva.tramo(a.fecha(), a.rango());
            if (hueco == null) continue;
            recortar(a, hueco);
            SolicitudCobertura s = solicitar(a.turno(), hueco);
            if (!afectadas.contains(s)) afectadas.add(s);
        }
        return afectadas;
    }

    /** La gerente revisa la ausencia: PENDIENTE pasa a ACEPTADA o RECHAZADA. El motivo no cambia. */
    public void justificar(int idAusencia, Ausencia.Justificacion nueva) {
        if (nueva == null)
            throw new ReglaNegocioException("DATOS-OBLIGATORIOS", "Seleccione el estado de justificación.");
        datos.ausencias.stream().filter(a -> a.getId() == idAusencia).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("NO-EXISTE", "No existe la ausencia " + idAusencia + "."))
                .setJustificacion(nueva);
    }

    public List<Ausencia> historial(int idTrabajador) {
        Trabajador t = datos.trabajador(idTrabajador);
        return datos.ausencias.stream().filter(a -> a.getTrabajador() == t).toList();
    }

    public int faltasInjustificadas(Trabajador t, YearMonth mes) {
        return datos.ausencias.stream()
                .filter(a -> a.getTrabajador() == t && a.injustificada())
                .mapToInt(a -> a.diasEnMes(mes))
                .sum();
    }

    public boolean superaUmbralFaltas(Trabajador t, YearMonth mes) {
        return faltasInjustificadas(t, mes) >= Validador.UMBRAL_FALTAS_MES;
    }

    // ---------- Cobertura ----------

    /** Solicitudes pendientes en orden de atención (la primera es la más urgente). */
    public List<SolicitudCobertura> solicitudes() {
        return cola.stream().sorted().toList();
    }

    public SolicitudCobertura siguiente() {
        return cola.peek();
    }

    /** Candidatos válidos para el hueco, de menor a mayor carga semanal. El primero es la propuesta. */
    public List<Trabajador> candidatos(SolicitudCobertura s) {
        return datos.trabajadores.values().stream()
                .filter(t -> validador.reglaIncumplida(t, s.turno().fecha(), s.hueco()) == null)
                .sorted(Comparator.comparingDouble((Trabajador t) -> datos.horasSemana(t, s.turno().fecha()))
                        .thenComparingInt(Trabajador::getId))
                .toList();
    }

    /** Trabajadores descartados y la regla que incumplen (para informar a la gerente). */
    public Map<Trabajador, String> descartados(SolicitudCobertura s) {
        Map<Trabajador, String> motivos = new LinkedHashMap<>();
        for (Trabajador t : datos.trabajadores.values()) {
            ReglaNegocioException v = validador.reglaIncumplida(t, s.turno().fecha(), s.hueco());
            if (v != null) motivos.put(t, "[" + v.getCodigo() + "] " + v.getMessage());
        }
        return motivos;
    }

    /** La gerente confirma el reemplazo: se vuelve a validar y se registra la nueva asignación. */
    public Asignacion confirmarReemplazo(SolicitudCobertura s, Trabajador t) {
        if (porTurno.get(s.turno().id()) != s)
            throw new ReglaNegocioException("SOLICITUD-INEXISTENTE", "La solicitud ya no está pendiente.");
        validador.exigir(t, s.turno().fecha(), s.hueco());
        Asignacion a = new Asignacion(t, s.turno(), s.hueco(), Asignacion.Estado.CONFIRMADA);
        datos.asignaciones.add(a);

        cola.remove(s);                 // se retira antes de cambiar sus datos...
        s.cubrirUno();
        if (s.faltantes() > 0) cola.add(s); // ...y se reinserta solo si aún falta personal
        else porTurno.remove(s.turno().id());
        return a;
    }

    /** Alertas para la gerente: solicitudes sin ningún candidato válido. */
    public List<String> alertas() {
        return solicitudes().stream()
                .filter(s -> candidatos(s).isEmpty())
                .map(s -> "Sin candidatos para " + s + ": el turno queda " + datos.cobertura(s.turno()) + ".")
                .toList();
    }

    // ---------- Internos ----------

    /** Conserva el historial: la asignación original pasa a CANCELADA y se recrean los tramos no afectados. */
    private void recortar(Asignacion a, RangoHorario hueco) {
        Asignacion.Estado estado = a.estado();
        a.setEstado(Asignacion.Estado.CANCELADA);
        if (hueco.inicio().isAfter(a.rango().inicio()))
            datos.asignaciones.add(new Asignacion(a.trabajador(), a.turno(),
                    new RangoHorario(a.rango().inicio(), hueco.inicio()), estado));
        if (hueco.fin().isBefore(a.rango().fin()))
            datos.asignaciones.add(new Asignacion(a.trabajador(), a.turno(),
                    new RangoHorario(hueco.fin(), a.rango().fin()), estado));
    }

    /** Crea la solicitud del turno o, si ya existe, la actualiza y la reubica en la cola. */
    private SolicitudCobertura solicitar(Turno turno, RangoHorario hueco) {
        SolicitudCobertura s = porTurno.get(turno.id());
        if (s == null) {
            s = new SolicitudCobertura(turno, hueco, ++contador);
            porTurno.put(turno.id(), s);
        } else {
            cola.remove(s); // la cola no se reordena sola: se retira, se modifica y se reinserta
            s.ampliar(hueco);
        }
        cola.add(s);
        return s;
    }
}
