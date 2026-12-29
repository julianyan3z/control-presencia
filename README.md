# Control de presencia

Proyecto extraordinario de Ingeniería de Software 2 (ULPGC): sistema para registrar asistencia,
definir horarios y consultar su cumplimiento.

> Proyecto en desarrollo. De momento incluye el modelo de dominio de los horarios, su asignación y los fichajes.

## Requisitos

- JDK 21 o superior
- Maven 3.9 o superior

## Compilar y probar

```bash
mvn test
```

## Tipos de horario

| Tipo | Clase | Ejemplo |
| --- | --- | --- |
| Corrido | `ContinuousSchedule` | Oficina, de lunes a viernes de 08:00 a 15:00 |
| Partido | `SplitSchedule` | Restaurante, de 12:00 a 16:00 y de 20:00 a 00:00 |
| Turnos rotatorios | `RotatingShiftSchedule` | Planta de hospital: mañana, noche y libre, en ciclo |
| Guardias | `OnCallSchedule` | Guardia médica de 24 horas, presencial o localizada |

Un tramo que cruza la medianoche pertenece al día en que empieza.

## Asignaciones y calendario

`WorkCalendar` decide qué trabajo se espera de una persona en una fecha, con esta prioridad:

1. Excepción personal (`ScheduleException`): permiso, baja u horario especial.
2. Festivo, salvo que el horario indique que se trabaja en festivos.
3. Horario asignado (`Assignment`): el personal tiene prioridad sobre el del grupo.

## Fichajes

`TimeSheet` guarda los fichajes de una persona en orden, los agrupa en sesiones y suma las horas trabajadas.
Rechaza los duplicados (mismo tipo en menos de un minuto), los que llegan fuera de orden, una entrada
con otra ya abierta y una salida sin entrada previa.
