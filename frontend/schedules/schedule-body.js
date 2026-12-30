import { isChecked, rowsOf, valueIn } from "./rows.js";

/** Turns the form into the JSON that the API expects. Each type adds its own fields. */
export function scheduleFrom(form) {
    const { name, type, tolerance, holidays, cycleStart } = form.elements;
    const common = {
        id: idFrom(name.value),
        type: type.value,
        name: name.value.trim(),
        toleranceMinutes: Number(tolerance.value),
        worksOnHolidays: holidays.checked,
    };
    if (type.value === "ROTATING") return { ...common, cycleStart: cycleStart.value, shifts: shifts() };
    if (type.value === "ON_CALL") return { ...common, duties: duties() };
    return { ...common, days: days(), slots: slots() };
}

/** "Oficina de día" becomes "oficina-de-dia". */
function idFrom(name) {
    const withoutAccents = name.trim().toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
    return withoutAccents.replace(/[^a-z0-9]+/g, "-");
}

function days() {
    return [...document.querySelectorAll("#days input:checked")].map(input => input.value);
}

function slots() {
    return rowsOf("#slots").map(row => ({ start: valueIn(row, "start"), end: valueIn(row, "end") }));
}

function shifts() {
    return rowsOf("#shifts").map(row => {
        if (isChecked(row, "off")) return { name: "Off" };
        return { name: valueIn(row, "shift"), start: valueIn(row, "start"), end: valueIn(row, "end") };
    });
}

function duties() {
    return rowsOf("#duties").map(row => ({
        start: valueIn(row, "start"),
        durationMinutes: Number(valueIn(row, "hours")) * 60,
        mode: valueIn(row, "mode"),
    }));
}
