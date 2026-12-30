const TEXTS = {
    NO_CONNECTION: "No se puede conectar con el servidor. Comprueba que está en marcha.",
    INVALID_DATA: "Hay algún dato que falta o no es válido. Revisa el formulario.",
    PERSON_NOT_FOUND: "Esa persona no existe.",
    SCHEDULE_NOT_FOUND: "Ese horario no existe.",
    DUPLICATED: "Ese fichaje ya está registrado. Espera un minuto antes de repetirlo.",
    OUT_OF_ORDER: "Ya hay un fichaje posterior a este.",
    ALREADY_CLOCKED_IN: "Ya has fichado la entrada.",
    NOT_CLOCKED_IN: "No puedes fichar la salida sin haber entrado.",
    NO_ASSIGNED_SCHEDULE: "No tienes ningún horario asignado.",
    DATE_OUT_OF_PERIOD: "Tu horario no está en vigor hoy.",
    CONFLICT: "Ya existe, o coincide con otro que ya estaba.",
};

export function errorText(error) {
    return TEXTS[error.code] ?? "Algo ha fallado. Vuelve a intentarlo.";
}
