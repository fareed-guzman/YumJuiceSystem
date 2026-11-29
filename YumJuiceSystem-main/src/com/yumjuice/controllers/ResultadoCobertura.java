package com.yumjuice.controllers;

import com.yumjuice.models.Asignacion;
import com.yumjuice.models.SolicitudCobertura;
import java.util.ArrayList;
import java.util.List;

public class ResultadoCobertura {
    private final List<Asignacion> asignacionesAfectadas = new ArrayList<>();
    private final List<SolicitudCobertura> solicitudes = new ArrayList<>();
    private final List<String> mensajes = new ArrayList<>();

    public List<Asignacion> getAsignacionesAfectadas() { return asignacionesAfectadas; }
    public List<SolicitudCobertura> getSolicitudes() { return solicitudes; }
    public List<String> getMensajes() { return mensajes; }
}