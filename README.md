# Control de presencia

Proyecto extraordinario de Ingeniería de Software 2 (ULPGC): sistema para registrar asistencia,
definir horarios y consultar su cumplimiento.

> Proyecto en desarrollo. Incluye el backend y las tres webs. Faltan Docker, las capturas y la idea propia.

## Requisitos

- JDK 21 o superior
- Maven 3.9 o superior

## Compilar y probar

```bash
mvn test
```

## Ejecutar el backend

```bash
mvn -pl backend compile exec:java
```

Queda disponible en `http://localhost:8080/api`; por ejemplo, `http://localhost:8080/api/people`.
Las rutas, los cuerpos y los errores están en el [contrato de la API](docs/api-contract.md).

Se configura con variables de entorno:

| Variable | Por defecto | Uso |
| --- | --- | --- |
| `PRESENCE_PORT` | `8080` | Puerto HTTP |
| `PRESENCE_DB` | `presence.db` | Archivo de la base de datos |
| `PRESENCE_ZONE` | `Atlantic/Canary` | Zona horaria de los fichajes |
| `PRESENCE_EXAMPLE_DATA` | `true` | Cargar datos de ejemplo si la base de datos está vacía |
| `PRESENCE_WEB_ORIGIN` | `http://localhost:8081` | Dirección desde la que se sirven las webs |

Los datos de ejemplo son cuatro personas ficticias, de `P001` a `P004`, con un horario de cada tipo.
Incluyen fichajes de la semana anterior con un retraso, una salida temprana y una salida sin fichar.
Para empezar de cero, para el backend y borra el archivo `presence.db`.

## Ejecutar las webs

Con el backend en marcha, en otra terminal:

```bash
cd frontend
jwebserver -p 8081
```

`jwebserver` viene con el JDK, en su carpeta `bin`. Después se abre `http://localhost:8081`
(con `localhost`, no con `127.0.0.1`, porque el backend solo acepta esa dirección).

| Web | Dirección | Para qué sirve |
| --- | --- | --- |
| Fichar | `/clock/` | Registrar entradas y salidas |
| Consulta | `/reports/` | Estado del día, horas e incidencias por persona y periodo |
| Horarios | `/schedules/` | Crear y asignar horarios, festivos y permisos |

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

Si alguien olvida fichar la salida, puede volver a entrar cuando han pasado 12 horas desde su entrada.
La sesión olvidada queda abierta y no suma horas.

## Incidencias

`IncidentDetector` compara las sesiones con los tramos previstos, usando la tolerancia del horario.

| Incidencia | Cuándo aparece |
| --- | --- |
| `LATE_ARRIVAL` | Se entra después de la tolerancia, o aún no se ha entrado y el tramo sigue en curso |
| `EARLY_DEPARTURE` | La última salida es anterior al final del tramo menos la tolerancia |
| `ABSENCE` | El tramo ha terminado sin ningún fichaje |
| `MISSING_CLOCK_OUT` | Han pasado más de 2 horas desde el final del tramo sin fichar la salida |

En un horario partido se evalúa cada tramo por separado. Las guardias localizadas no generan incidencias.

## Consulta

`AttendanceCalculator` calcula, para cada día, el estado, las horas esperadas, las trabajadas y las incidencias.
Una sesión cuenta para el día del turno al que pertenece: quien entra a las 00:30 en un turno de noche
sigue trabajando en el turno del día anterior.

Una ausencia resta las horas del tramo. Si la persona tiene una excepción ese día, no se espera que trabaje.

## Arquitectura del backend

El backend sigue una arquitectura hexagonal. Las dependencias apuntan siempre hacia el dominio.
`Main` crea todas las piezas y las conecta.

| Paquete | Contenido |
| --- | --- |
| `architecture.domain` | Reglas de horarios, calendario, fichajes e incidencias |
| `architecture.ports.in` | Operaciones que ofrece la aplicación, como `AttendanceUseCases` o `ScheduleUseCases` |
| `architecture.ports.out` | Lo que la aplicación necesita de fuera: `PersonRepository`, `ClockEventRepository`, `ScheduleRepository` y `CalendarRepository` |
| `architecture.usecases` | Implementación de los casos de uso, como `AttendanceService` |
| `infrastructure.adapters.in.http` | API HTTP: traduce entre JSON y los casos de uso |
| `infrastructure.adapters.out.sqlite` | Repositorios que guardan los datos en SQLite |

`AttendanceService` usa siempre la hora del servidor. Para entrar hace falta un horario asignado en esa fecha;
para salir no, porque un turno de noche puede terminar cuando la asignación ya ha acabado.

## Arquitectura de las webs

Cada web tiene su carpeta con su HTML, su CSS y su JavaScript, sin librerías. Las tres comparten `frontend/shared`:

| Archivo | Contenido |
| --- | --- |
| `presence-api.js` | Puerto: lo que las webs necesitan del backend |
| `http-presence-api.js` | Adaptador que lo cumple con HTTP y JSON |
| `api.js` | Elige el adaptador |

Las páginas solo conocen el puerto. Para comunicarse de otra forma basta con escribir otro adaptador
y cambiar `api.js`.

## Modelo de datos

La base de datos es un archivo SQLite. Las tablas se crean solas la primera vez, en `Schema`.

| Tablas | Qué guardan |
| --- | --- |
| `people` | Personas y su grupo |
| `clock_events` | Fichajes: persona, tipo, fecha y hora, y origen |
| `schedules` | Datos comunes de todos los horarios: tipo, nombre, tolerancia y si se trabaja en festivos |
| `schedule_days`, `schedule_slots` | Días y tramos de los horarios corridos y partidos |
| `rotation_shifts` | Turnos del ciclo rotatorio, en orden |
| `on_call_duties` | Guardias: inicio, duración y modalidad |
| `assignments` | Horario asignado a una persona o a un grupo durante un periodo |
| `holidays` | Festivos |
| `schedule_exceptions`, `exception_slots` | Permisos, bajas u horarios especiales de una persona |

Las incidencias no se guardan: se calculan a partir de los fichajes y del horario.

## Trazabilidad

Los fichajes solo se pueden añadir. Dos disparadores de la base de datos impiden modificarlos o borrarlos.
