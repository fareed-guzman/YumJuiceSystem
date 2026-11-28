
package com.yumjuice.controllers;

import com.yumjuice.exceptions.DatoInvalidoException;
import com.yumjuice.models.Trabajador;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GestorTrabajadores {

    private final Map<Integer, Trabajador> trabajadores = new HashMap<>();

    public void registrar(Trabajador t) throws DatoInvalidoException {
        if (t == null) {
            throw new DatoInvalidoException("No hay trabajador que registrar.");
        }

        if (trabajadores.containsKey(t.getIdTrabajador())) {
            throw new DatoInvalidoException("Ya existe un trabajador con el id " + t.getIdTrabajador() + ".");
        }

        trabajadores.put(t.getIdTrabajador(), t);
    }

    public Trabajador buscarPorId(int id) {
        return trabajadores.get(id);
    }

    public List<Trabajador> listarActivos() {
        List<Trabajador> lista = new ArrayList<>();

        for (Trabajador t : trabajadores.values()) {
            if (t.isActivo()) {
                lista.add(t);
            }
        }

        for (int i = 0; i < lista.size(); i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                if (lista.get(i).getIdTrabajador() > lista.get(j).getIdTrabajador()) {
                    Trabajador aux = lista.get(i);
                    lista.set(i, lista.get(j));
                    lista.set(j, aux);
                }
            }
        }

        return lista;
    }

    public List<Trabajador> listarTodos() {
        List<Trabajador> lista = new ArrayList<>(trabajadores.values());

        for (int i = 0; i < lista.size(); i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                if (lista.get(i).getIdTrabajador() > lista.get(j).getIdTrabajador()) {
                    Trabajador aux = lista.get(i);
                    lista.set(i,lista.get(j));
                    lista.set(j,aux);
                }
            }
        }

        return lista;
    }
}
