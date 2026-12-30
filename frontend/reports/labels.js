/** Text and colour of each status of the API. */
export const STATUS = {
    DAY_OFF: { text: "Libre", kind: "quiet" },
    PENDING: { text: "Pendiente", kind: "quiet" },
    PRESENT: { text: "Presente", kind: "good" },
    COMPLETED: { text: "Correcto", kind: "good" },
    LATE: { text: "Con retraso", kind: "warn" },
    ABSENT: { text: "Ausente", kind: "bad" },
    MISSING_CLOCK_OUT: { text: "Falta la salida", kind: "bad" },
    WITH_INCIDENTS: { text: "Con incidencias", kind: "warn" },
};

export const INCIDENTS = {
    LATE_ARRIVAL: "Retraso",
    EARLY_DEPARTURE: "Salida temprana",
    ABSENCE: "Tramo sin fichar",
    MISSING_CLOCK_OUT: "Salida sin fichar",
};
