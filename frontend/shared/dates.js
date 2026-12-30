/** Dates travel as text: 2027-01-11 for a day and 2027-01-11T08:00 for a moment. */
export function toIsoDate(date) {
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${date.getFullYear()}-${month}-${day}`;
}

export function daysAgo(days) {
    const date = new Date();
    date.setDate(date.getDate() - days);
    return toIsoDate(date);
}

export function showDate(isoDate) {
    const options = { weekday: "short", day: "numeric", month: "short", year: "numeric" };
    return new Date(`${isoDate}T00:00`).toLocaleDateString("es-ES", options);
}

export function showTime(isoDateTime) {
    return isoDateTime.slice(11, 16);
}

export function showMinutes(minutes) {
    const sign = minutes < 0 ? "−" : "";
    const total = Math.abs(minutes);
    return `${sign}${Math.floor(total / 60)} h ${String(total % 60).padStart(2, "0")} min`;
}
