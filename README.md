# Yum Juice System

Sistema de apoyo a la gerente de Yum Juice para planificar turnos semanales y cubrir ausencias de personal. Está desarrollado en Java con interfaz gráfica Swing y aplica estructuras de datos y algoritmos de Programación III.

## Integrantes del equipo

| Integrante | Responsabilidad |
|---|---|
| Zaskia Sunta | Módulo 1: planificación semanal y validación de turnos |
| Iveth Castro | Módulo 2: ausencias y cobertura de turnos |
| Fareed Guzmán | Integración de los módulos, verificación y repositorio |

## Módulos del sistema

**Módulo 1: Planificación semanal y validación de turnos.** Registra trabajadores, su disponibilidad y los turnos. Genera una propuesta semanal que la gerente confirma o descarta. Valida disponibilidad, superposición, descanso mínimo, horario del local y horas máximas.

**Módulo 2: Ausencias y cobertura de turnos.** Registra ausencias, detecta los turnos afectados y crea solicitudes de cobertura. Propone reemplazos según la menor carga horaria semanal y la gerente decide.

Ambos módulos trabajan sobre los mismos datos y las mismas reglas de negocio (clase `Validador`), unidos por la clase `SistemaYumJuice`.

## Estructuras de datos y algoritmos

- `PriorityQueue`: ordena las solicitudes de cobertura por urgencia (inicio del turno, personal faltante y orden de creación).
- `HashMap`: indexa las solicitudes por identificador de turno para evitar duplicados.
- `LinkedHashMap`, `ArrayList` y `EnumMap`: almacenan trabajadores, turnos, asignaciones, ausencias y disponibilidad.
- Algoritmos: detección de turnos afectados por una ausencia, selección de candidatos por menor carga y propuesta semanal.

## Estructura del proyecto

- `src/com/yumjuice/models/`: Trabajador, Turno, Asignacion, Ausencia, SolicitudCobertura y RangoHorario.
- `src/com/yumjuice/controllers/`: Datos, Validador, Planificador, GestorCobertura y SistemaYumJuice.
- `src/com/yumjuice/exceptions/`: ReglaNegocioException.
- `src/com/yumjuice/main/`: Ventana (interfaz gráfica) y Main (casos de verificación VF01 a VF06 por consola).
- `docs/`: informe técnico y diagrama UML.

## Estado del proyecto

- **Progreso 1:** formulación del problema, diseño, UML, alternativas y selección de la solución.
- **Progreso 2:** dos módulos funcionales con interfaz gráfica, estructuras de datos implementadas y casos de verificación funcional.
- **Pendiente para la entrega final:** historial y justificación de ausencias en pantalla, ausencias por horas en la interfaz, reglas laborales de horas extraordinarias y persistencia de datos.

## Documentación

- [Informe técnico del Progreso 1 (PDF)](docs/Informe_Tecnico_Avance_1.pdf)
- [Diagrama UML](docs/UML.md)

## Instrucciones para ejecutar

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/fareed-guzman/YumJuiceSystem.git
   ```
2. Abrir la carpeta `YumJuiceSystem` en IntelliJ IDEA.
3. Verificar que el proyecto use un JDK 17 o superior.
4. Para abrir la interfaz gráfica, ejecutar el método `main` de `com.yumjuice.main.Ventana`.
5. Para correr los casos de verificación por consola (VF01 a VF06), ejecutar `com.yumjuice.main.Main`. Deben aparecer seis líneas `[CUMPLE]`.
