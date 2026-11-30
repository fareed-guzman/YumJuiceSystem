package com.yumjuice.main;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import com.yumjuice.controllers.Datos;
import com.yumjuice.controllers.GestorCobertura;
import com.yumjuice.controllers.Planificador;
import com.yumjuice.controllers.SistemaYumJuice;
import com.yumjuice.controllers.Validador;
import com.yumjuice.models.Asignacion;
import com.yumjuice.models.Ausencia.Justificacion;
import com.yumjuice.models.Ausencia.Motivo;
import com.yumjuice.models.RangoHorario;
import com.yumjuice.exceptions.ReglaNegocioException;
import com.yumjuice.models.SolicitudCobertura;
import com.yumjuice.models.Trabajador;
import com.yumjuice.models.Turno;

/** Casos de verificación funcional VF01 a VF06 por consola (sin interfaz gráfica). */
public class Main {
    static final LocalDate HOY = LocalDate.of(2026, 12, 1);
    static final RangoHorario DIA = Validador.HORARIO_LOCAL; // 08:00-17:00

    // Cada caso arma su propio sistema con datos independientes.
    static Datos datos;
    static Planificador plan;
    static GestorCobertura cobertura;

    static void nuevoSistema() {
        datos = new Datos();
        Validador validador = new Validador(datos);
        plan = new Planificador(datos, validador);
        cobertura = new GestorCobertura(datos, validador, HOY);
    }

    static void trabajador(int id, String nombre, DayOfWeek... dias) {
        plan.registrarTrabajador(id, nombre, "Cajero");
        for (DayOfWeek d : dias) plan.registrarDisponibilidad(id, d, DIA);
    }

    static void resultado(String caso, String descripcion, boolean cumple) {
        System.out.println((cumple ? "[CUMPLE]    " : "[NO CUMPLE] ") + caso + " - " + descripcion);
    }

    static LocalDate fecha(int dia) { return LocalDate.of(2026, 12, dia); }

    public static void main(String[] args) {
        vf01();
        vf02();
        vf03();
        vf04();
        vf05();
        vf06();
    }

    /** Caso normal: propuesta semanal con elección por menor carga. */
    static void vf01() {
        nuevoSistema();
        trabajador(1, "Ana", DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        trabajador(2, "Luis", DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        trabajador(3, "Marta", DayOfWeek.TUESDAY);
        Turno t1 = plan.registrarTurno(1, fecha(7), DIA, 2);
        Turno t2 = plan.registrarTurno(2, fecha(8), DIA, 1);

        List<Asignacion> propuesta = plan.generarPropuesta(fecha(7));
        String quien = propuesta.stream().map(a -> "T" + a.turno().id() + ":" + a.trabajador()).toList().toString();
        System.out.println("VF01 propuesta " + quien);
        boolean ok = quien.equals("[T1:Ana, T1:Luis, T2:Marta]")
                && datos.cobertura(t1) == Turno.Cobertura.CUBIERTO && datos.cobertura(t2) == Turno.Cobertura.CUBIERTO
                && plan.avisos(fecha(7)).isEmpty()
                && datos.horasSemana(datos.trabajador(1), fecha(7)) == 8
                && datos.horasSemana(datos.trabajador(3), fecha(7)) == 8;
        resultado("VF01", "Generación de propuesta semanal", ok);
        plan.confirmarPropuesta();
    }

    /** Alternativo: superposición (RN-01) y turno sin candidatos. */
    static void vf02() {
        nuevoSistema();
        trabajador(1, "Ana", DayOfWeek.WEDNESDAY);
        plan.registrarTurno(3, fecha(9), RangoHorario.de("08:00", "16:00"), 1);
        Turno t4 = plan.registrarTurno(4, fecha(9), RangoHorario.de("12:00", "17:00"), 1);
        plan.asignarManual(3, 1);

        plan.generarPropuesta(fecha(9));
        List<String> avisos = plan.avisos(fecha(9));
        System.out.println("VF02 avisos " + avisos);
        String codigo = "";
        try { plan.asignarManual(4, 1); } catch (ReglaNegocioException e) { codigo = e.getCodigo(); }

        boolean ok = codigo.equals("RN-01") && plan.propuesta().isEmpty()
                && datos.cobertura(t4) == Turno.Cobertura.DESCUBIERTO
                && avisos.size() == 1 && avisos.get(0).contains("turno 3")
                && datos.asignaciones.get(0).estado() == Asignacion.Estado.CONFIRMADA;
        resultado("VF02", "Superposición RN-01 y turno sin candidatos", ok);
    }

    /** Caso normal Módulo 2: ausencia de día completo y reemplazo por menor carga. */
    static void vf03() {
        nuevoSistema();
        trabajador(1, "Ana", DayOfWeek.THURSDAY);
        trabajador(2, "Luis", DayOfWeek.MONDAY, DayOfWeek.THURSDAY);
        trabajador(3, "Marta", DayOfWeek.THURSDAY);
        plan.registrarTurno(9, fecha(7), DIA, 1);
        plan.asignarManual(9, 2);                       // Luis ya acumula 8 h esa semana
        Turno t5 = plan.registrarTurno(5, fecha(10), DIA, 1);
        plan.asignarManual(5, 1);

        List<SolicitudCobertura> sol = cobertura.registrarAusencia(1, fecha(10), fecha(10), null,
                Motivo.ENFERMEDAD, Justificacion.PENDIENTE, null);
        List<Trabajador> candidatos = cobertura.candidatos(sol.get(0));
        System.out.println("VF03 solicitud " + sol + " candidatos " + candidatos);
        boolean antes = sol.size() == 1 && candidatos.toString().equals("[Marta, Luis]")
                && datos.cobertura(t5) == Turno.Cobertura.DESCUBIERTO;

        cobertura.confirmarReemplazo(sol.get(0), candidatos.get(0));
        boolean ok = antes && datos.cobertura(t5) == Turno.Cobertura.CUBIERTO && cobertura.solicitudes().isEmpty();
        resultado("VF03", "Ausencia día completo y cobertura", ok);
    }

    /** Alternativo Módulo 2: todos los candidatos son rechazados. */
    static void vf04() {
        nuevoSistema();
        trabajador(1, "Ana", DayOfWeek.FRIDAY);
        trabajador(2, "Luis", DayOfWeek.FRIDAY);
        trabajador(3, "Marta", DayOfWeek.FRIDAY);
        Turno t6 = plan.registrarTurno(6, fecha(11), DIA, 1);
        plan.asignarManual(6, 1);
        Turno t8 = plan.registrarTurno(8, fecha(11), RangoHorario.de("08:00", "16:00"), 1);
        plan.asignarManual(8, 2);
        cobertura.registrarAusencia(3, fecha(11), fecha(11), null, Motivo.FUERZA_MAYOR, Justificacion.ACEPTADA, null);

        SolicitudCobertura s = cobertura.registrarAusencia(1, fecha(11), fecha(11), null,
                Motivo.SIN_MOTIVO, Justificacion.PENDIENTE, null).get(0);
        System.out.println("VF04 descartados " + cobertura.descartados(s));
        System.out.println("VF04 alertas " + cobertura.alertas());
        boolean ok = cobertura.candidatos(s).isEmpty()
                && cobertura.descartados(s).get(datos.trabajador(2)).contains("RN-01")
                && cobertura.descartados(s).get(datos.trabajador(3)).contains("AUSENCIA")
                && datos.cobertura(t6) == Turno.Cobertura.DESCUBIERTO
                && cobertura.alertas().size() == 1;
        resultado("VF04", "Candidatos rechazados y turno descubierto", ok);
    }

    /** Límite: ausencia de solo 2 horas; se reemplaza únicamente ese tramo. */
    static void vf05() {
        nuevoSistema();
        trabajador(1, "Ana", DayOfWeek.FRIDAY);
        trabajador(3, "Marta", DayOfWeek.FRIDAY);
        Turno t7 = plan.registrarTurno(7, fecha(11), DIA, 1);
        plan.asignarManual(7, 1);

        SolicitudCobertura s = cobertura.registrarAusencia(1, fecha(11), fecha(11),
                RangoHorario.de("10:00", "12:00"), Motivo.ENFERMEDAD, Justificacion.PENDIENTE, null).get(0);
        boolean parcial = datos.cobertura(t7) == Turno.Cobertura.PARCIAL && s.hueco().toString().equals("10:00-12:00");
        List<Trabajador> candidatos = cobertura.candidatos(s);
        cobertura.confirmarReemplazo(s, candidatos.get(0));
        datos.asignaciones.forEach(a -> System.out.println("VF05 " + a));
        boolean ok = parcial && candidatos.toString().equals("[Marta]")
                && datos.cobertura(t7) == Turno.Cobertura.CUBIERTO
                && datos.horasSemana(datos.trabajador(1), fecha(11)) == 6
                && datos.horasSemana(datos.trabajador(3), fecha(11)) == 2;
        resultado("VF05", "Ausencia parcial de 2 horas (caso límite)", ok);
    }

    /** Integración: los dos módulos sobre los mismos datos (planificar -> ausencia -> cobertura -> alertas). */
    static void vf06() {
        SistemaYumJuice sis = new SistemaYumJuice(HOY);
        Planificador p = sis.planificador();
        p.registrarTrabajador(1, "Ana", "Cajero");
        p.registrarTrabajador(2, "Luis", "Cajero");
        p.registrarDisponibilidad(1, DayOfWeek.MONDAY, DIA);
        p.registrarDisponibilidad(2, DayOfWeek.MONDAY, DIA);
        Turno t = p.registrarTurno(1, fecha(7), DIA, 1);

        // Módulo 1 propone y confirma: elige a Ana (misma carga, menor id)
        p.generarPropuesta(fecha(7));
        p.confirmarPropuesta();
        boolean planificado = sis.datos().asignado(sis.datos().trabajador(1), t)
                && sis.datos().cobertura(t) == Turno.Cobertura.CUBIERTO;

        // Módulo 2 usa esos mismos datos: la ausencia de Ana genera la solicitud y propone a Luis
        SolicitudCobertura s = sis.cobertura().registrarAusencia(1, fecha(7), fecha(7), null,
                Motivo.ENFERMEDAD, Justificacion.PENDIENTE, null).get(0);
        boolean afectado = sis.turnosAfectados().equals(List.of(t))
                && sis.resumen(fecha(7)).parciales() + sis.resumen(fecha(7)).descubiertos() == 1
                && sis.resumen(fecha(7)).solicitudesPendientes() == 1;
        List<Trabajador> candidatos = sis.cobertura().candidatos(s);
        sis.cobertura().confirmarReemplazo(s, candidatos.get(0));
        boolean cubierto = candidatos.toString().equals("[Luis]")
                && sis.resumen(fecha(7)).cubiertos() == 1 && sis.resumen(fecha(7)).solicitudesPendientes() == 0;

        // El Módulo 1 respeta lo que registró el Módulo 2: al regenerar, Ana (ausente) no vuelve a entrar
        p.generarPropuesta(fecha(7));
        boolean respeta = p.propuesta().isEmpty();

        // Tres días de ausencia rechazada superan el umbral y aparecen en las alertas generales
        p.registrarDisponibilidad(2, DayOfWeek.TUESDAY, DIA);
        sis.cobertura().registrarAusencia(2, fecha(14), fecha(16), null, Motivo.SIN_MOTIVO, Justificacion.RECHAZADA, null);
        boolean umbral = sis.alertas(fecha(14)).stream().anyMatch(a -> a.contains("Luis") && a.contains("faltas injustificadas"));

        System.out.println("VF06 planificado=" + planificado + " afectado=" + afectado + " cubierto=" + cubierto
                + " respeta=" + respeta + " umbral=" + umbral);
        resultado("VF06", "Integración Módulo 1 + Módulo 2 sobre los mismos datos",
                planificado && afectado && cubierto && respeta && umbral);
    }
}
