# Contrato de la API

Comunicación por HTTP con cuerpos JSON en UTF-8. Dirección por defecto: `http://localhost:8080/api`.

- Fechas: `2027-01-11`. Horas: `08:00`. Fecha y hora: `2027-01-11T08:00`, sin zona, en la zona del servidor.
- Los campos vacíos no aparecen en las respuestas.

## Operaciones

| Método | Ruta | Qué hace | Éxito |
| --- | --- | --- | --- |
| GET | `/health` | Indica si el backend funciona | 200 |
| GET, POST | `/people` | Lista o crea personas | 200, 201 |
| GET | `/people/{id}/presence` | Indica si la persona está dentro | 200 |
| GET | `/people/{id}/clock-events?from=&to=` | Fichajes de una persona en un periodo | 200 |
| GET | `/people/{id}/attendance?from=&to=` | Horas, estado e incidencias de cada día | 200 |
| POST | `/clock-events` | Registra una entrada o una salida | 201 |
| GET, POST | `/schedules` | Lista o crea horarios | 200, 201 |
| GET, POST | `/assignments` | Lista o crea asignaciones de horario | 200, 201 |
| GET, POST | `/holidays` | Lista o crea festivos | 200, 201 |
| GET, POST | `/exceptions` | Lista o crea excepciones personales | 200, 201 |

## Cuerpos

### Persona

```json
{"id": "P005", "name": "Persona Ejemplo", "group": "oficina"}
```

### Fichaje

La hora y el origen los pone el servidor. `type` es `IN` o `OUT`.

```json
{"personId": "P001", "type": "IN"}
```

Respuesta:

```json
{"personId": "P001", "type": "IN", "at": "2027-01-11T08:00", "origin": "WEB"}
```

### Presencia

```json
{"personId": "P001", "present": true}
```

### Consulta de asistencia

`from` y `to` son obligatorios, se incluyen los dos y no pueden abarcar más de un año.

```json
{"personId": "P001", "expectedMinutes": 420, "workedMinutes": 385, "balanceMinutes": -35,
 "days": [
   {"date": "2027-01-12", "status": "WITH_INCIDENTS",
    "expectedMinutes": 420, "workedMinutes": 385, "balanceMinutes": -35,
    "planned": [{"start": "2027-01-12T08:00", "end": "2027-01-12T15:00", "attendanceRequired": true}],
    "sessions": [{"start": "2027-01-12T08:35", "end": "2027-01-12T15:00"}],
    "incidents": [{"type": "LATE_ARRIVAL", "plannedStart": "2027-01-12T08:00", "minutes": 35}]}
 ]}
```

- Las horas esperadas solo cuentan los tramos que ya han terminado.
- Una sesión sin `end` sigue abierta y todavía no suma horas.

| Estado | Significado |
| --- | --- |
| `DAY_OFF` | No tiene que trabajar |
| `PENDING` | Tiene que trabajar, pero aún no toca |
| `PRESENT` | Está dentro ahora |
| `COMPLETED` | Jornada sin incidencias |
| `LATE` | Debería haber entrado y no lo ha hecho |
| `ABSENT` | No ha fichado |
| `MISSING_CLOCK_OUT` | Falta fichar la salida |
| `WITH_INCIDENTS` | Ha trabajado, con algún retraso, salida temprana o tramo sin fichar |

Los tipos de incidencia son `LATE_ARRIVAL`, `EARLY_DEPARTURE`, `ABSENCE` y `MISSING_CLOCK_OUT`.

### Horario

Todos llevan `id`, `type`, `name`, `toleranceMinutes` y `worksOnHolidays`. El resto depende del tipo.

Corrido (`CONTINUOUS`), con un solo tramo. El partido (`SPLIT`) es igual, con dos o más tramos:

```json
{"id": "oficina", "type": "CONTINUOUS", "name": "Oficina", "toleranceMinutes": 10, "worksOnHolidays": false,
 "days": ["MONDAY", "TUESDAY"], "slots": [{"start": "08:00", "end": "15:00"}]}
```

Turnos rotatorios (`ROTATING`). Un turno sin horas es un día libre:

```json
{"id": "planta", "type": "ROTATING", "name": "Planta", "toleranceMinutes": 5, "worksOnHolidays": true,
 "cycleStart": "2027-01-01", "shifts": [{"name": "Noche", "start": "23:00", "end": "07:00"}, {"name": "Off"}]}
```

Guardias (`ON_CALL`). `mode` es `ON_SITE` (presencial) o `REMOTE` (localizada):

```json
{"id": "guardias", "type": "ON_CALL", "name": "Guardias", "toleranceMinutes": 15, "worksOnHolidays": true,
 "duties": [{"start": "2027-01-11T08:00", "durationMinutes": 1440, "mode": "ON_SITE"}]}
```

### Asignación

Lleva `personId` o `group`, pero no los dos. Sin `to`, no tiene fecha de fin. El servidor añade el `id`.

```json
{"scheduleId": "oficina", "group": "oficina", "from": "2027-01-01", "to": "2027-12-31"}
```

### Festivo

```json
{"date": "2027-05-30", "name": "Día de Canarias"}
```

### Excepción

Sin `slots`, la persona libra. Con ellos, sustituyen a su horario habitual. El servidor añade el `id`.

```json
{"personId": "P001", "from": "2027-02-01", "to": "2027-02-05", "reason": "Permiso", "slots": []}
```

## Errores

```json
{"code": "PERSON_NOT_FOUND", "message": "PERSON not found: P999"}
```

`code` es estable y sirve para que cada frontend muestre su propio texto. `message` es solo orientativo.

| Estado | Código | Motivo |
| --- | --- | --- |
| 400 | `INVALID_DATA` | Falta un campo o su valor no es válido |
| 400 | `INVALID_JSON` | El cuerpo no es JSON válido |
| 404 | `PERSON_NOT_FOUND`, `SCHEDULE_NOT_FOUND` | No existe la persona o el horario |
| 404 | `HTTP_404` | No existe la ruta |
| 409 | `DUPLICATED` | Fichaje repetido en menos de un minuto |
| 409 | `ALREADY_CLOCKED_IN` | Entrada con otra ya abierta |
| 409 | `NOT_CLOCKED_IN` | Salida sin entrada previa |
| 409 | `OUT_OF_ORDER` | La hora no es posterior a la del último fichaje |
| 409 | `NO_ASSIGNED_SCHEDULE` | La persona no tiene ningún horario asignado |
| 409 | `DATE_OUT_OF_PERIOD` | Tiene horarios, pero ninguno cubre esa fecha |
| 409 | `CONFLICT` | Identificador repetido o periodo que se solapa con otro |
| 500 | `INTERNAL_ERROR` | Error inesperado |
