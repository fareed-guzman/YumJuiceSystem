package com.yumjuice.controllers;

import com.yumjuice.models.Asignacion;
import java.util.ArrayList;
import java.util.List;

public class ResultadoPropuesta {
    private final List<Asignacion> asignaciones = new ArrayList<>();
    private final List<String> avisos = new ArrayList<>();
    public List<Asignacion> getAsignaciones() { return asignaciones; }
    public List<String> getAvisos() { return avisos; }
}
