package com.yumjuice.controllers;

import com.yumjuice.exceptions.DatoInvalidoException;
import com.yumjuice.models.Ausencia;
import com.yumjuice.models.EstadoJustificacion;
import com.yumjuice.models.MotivoAusencia;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class GestorAusencias {
    private final GestorTrabajadores gestorTrabajadores;
    private final List<Ausencia> ausencias = new ArrayList<>();
    private int siguienteId = 1;

    public GestorAusencias(GestorTrabajadores gestorTrabajadores) {
        this.gestorTrabajadores = gestorTrabajadores;
    }

    /** Validaciones V1 a V6 del Módulo 2. */
    public Ausencia registrar(int idTrabajador, LocalDate inicio, LocalDate fin, MotivoAusencia motivo,
                              EstadoJustificacion estado, String documento) throws DatoInvalidoException {

        // V1, V5, V6: obligatorios y valores de enumeración
        if (inicio == null || fin == null || motivo == null || estado == null) {
            throw new DatoInvalidoException(
                    "Debe completar la fecha de inicio, la fecha de fin, el motivo y el estado de justificación.");
        }
        // V2
        if (fin.isBefore(inicio)) {
            throw new DatoInvalidoException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        // V3
        Trabajador t = gestorTrabajadores.buscarPorId(idTrabajador);
        if (t == null) {
            throw new DatoInvalidoException("No existe un trabajador con el id " + idTrabajador + ".");
        }
        // V4
        for (Ausencia a : ausencias) {
            if (a.getTrabajador() == t && a.coincideConPeriodo(inicio, fin)) {
                throw new DatoInvalidoException("Ya existe una ausencia de " + t.getNombre() + " entre "
                        + a.getFechaInicio() + " y " + a.getFechaFin() + ".");
            }
        }

        Ausencia nueva = new Ausencia(siguienteId, t, inicio, fin, motivo, estado, documento);
        ausencias.add(nueva);
        siguienteId++;
        return nueva;
    }

    public List<Ausencia> historial(int idTrabajador) {
        List<Ausencia> lista = new ArrayList<>();
        for (Ausencia a : ausencias) {
            if (a.getTrabajador().getIdTrabajador() == idTrabajador) {
                lista.add(a);
            }
        }
        return lista;
    }

    public List<Ausencia> listarTodas() {
        return new ArrayList<>(ausencias);
    }

    public Ausencia buscarPorId(int idAusencia) {
        for (Ausencia a : ausencias) {
            if (a.getIdAusencia() == idAusencia) {
                return a;
            }
        }
        return null;
    }

    /** PENDIENTE pasa a ACEPTADA o RECHAZADA. No cambia el motivo ni borra la ausencia. */
    public void resolverJustificacion(int idAusencia, EstadoJustificacion nuevo) throws DatoInvalidoException {
        Ausencia a = buscarPorId(idAusencia);
        if (a == null) {
            throw new DatoInvalidoException("No existe una ausencia con el id " + idAusencia + ".");
        }
        if (nuevo != EstadoJustificacion.ACEPTADA && nuevo != EstadoJustificacion.RECHAZADA) {
            throw new DatoInvalidoException("El nuevo estado debe ser ACEPTADA o RECHAZADA.");
        }
        if (a.getEstadoJustificacion() != EstadoJustificacion.PENDIENTE) {
            throw new DatoInvalidoException("La justificación de esta ausencia ya fue resuelta.");
        }
        a.setEstadoJustificacion(nuevo);
    }

    /** V11: el trabajador tiene una ausencia que coincide con la fecha del turno. */
    public boolean tieneAusencia(Trabajador t, Turno turno) {
        for (Ausencia a : ausencias) {
            if (a.getTrabajador() == t && a.afectaTurno(turno)) {
                return true;
            }
        }
        return false;
    }

    // ---------- Conversión de texto a tipos (para la ventana) ----------

    public static LocalDate parsearFecha(String texto, String campo) throws DatoInvalidoException {
        if (texto == null || texto.trim().isEmpty()) {
            throw new DatoInvalidoException("La " + campo + " es obligatoria.");
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new DatoInvalidoException("La " + campo + " no tiene un formato válido (aaaa-mm-dd).");
        }
    }

    public static MotivoAusencia parsearMotivo(String texto) throws DatoInvalidoException {
        if (texto == null || texto.trim().isEmpty()) {
            throw new DatoInvalidoException("El motivo es obligatorio.");
        }
        try {
            return MotivoAusencia.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DatoInvalidoException("El motivo '" + texto + "' no es válido.");
        }
    }

    public static EstadoJustificacion parsearEstado(String texto) throws DatoInvalidoException {
        if (texto == null || texto.trim().isEmpty()) {
            throw new DatoInvalidoException("El estado de justificación es obligatorio.");
        }
        try {
            return EstadoJustificacion.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new DatoInvalidoException("El estado de justificación '" + texto + "' no es válido.");
        }
    }
}