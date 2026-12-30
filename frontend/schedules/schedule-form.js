import { api } from "../shared/api.js";
import { toIsoDate } from "../shared/dates.js";
import { drawPreview } from "./preview.js";
import { addRow, rowsOf } from "./rows.js";
import { scheduleFrom } from "./schedule-body.js";
import { onSubmit } from "./submit.js";

const form = document.querySelector("#schedule-form");
const type = form.elements.type;

export function startScheduleForm(onSaved) {
    addFirstRows();
    listenToButtons();
    type.addEventListener("change", showFieldsOfType);
    form.addEventListener("input", refresh);
    onSubmit(form, async () => {
        await api.addSchedule(scheduleFrom(form));
        await onSaved();
    }, "Horario guardado. Ya lo puedes asignar.");
    showFieldsOfType();
}

function addFirstRows() {
    const today = toIsoDate(new Date());
    form.elements.cycleStart.value = today;
    addRow("#slots", "#slot-row");
    addRow("#shifts", "#shift-row");
    addRow("#duties", "#duty-row").querySelector("[name=start]").value = `${today}T08:00`;
}

function listenToButtons() {
    form.addEventListener("click", event => {
        const button = event.target;
        if (button.id === "add-slot") addSlot();
        if (button.id === "add-shift") addRow("#shifts", "#shift-row");
        if (button.id === "add-duty") addRow("#duties", "#duty-row");
        if (button.classList.contains("remove")) button.closest(".row").remove();
        refresh();
    });
}

function addSlot() {
    const row = addRow("#slots", "#slot-row");
    row.querySelector("[name=start]").value = "17:00";
    row.querySelector("[name=end]").value = "20:00";
}

/** Fields of other types are disabled so that the browser does not ask for them. */
function showFieldsOfType() {
    for (const group of form.querySelectorAll("fieldset")) {
        const used = group.dataset.types.split(" ").includes(type.value);
        group.hidden = !used;
        group.disabled = !used;
    }
    fitSlotsToType();
    refresh();
}

/** A continuous schedule has one slot and a split one has at least two. */
function fitSlotsToType() {
    if (type.value === "CONTINUOUS") rowsOf("#slots").slice(1).forEach(row => row.remove());
    if (type.value === "SPLIT" && rowsOf("#slots").length < 2) addSlot();
}

function refresh() {
    document.querySelector("#add-slot").hidden = type.value !== "SPLIT";
    hideRemoveButtons("#slots", type.value === "SPLIT" ? 2 : 1);
    hideRemoveButtons("#shifts", 1);
    hideRemoveButtons("#duties", 1);
    for (const row of rowsOf("#shifts")) disableHoursOfDayOff(row);
    drawPreview(document.querySelector("#preview"), scheduleFrom(form));
}

function hideRemoveButtons(listId, minimum) {
    const rows = rowsOf(listId);
    for (const row of rows) row.querySelector(".remove").hidden = rows.length <= minimum;
}

function disableHoursOfDayOff(row) {
    const isDayOff = row.querySelector("[name=off]").checked;
    for (const name of ["shift", "start", "end"]) row.querySelector(`[name=${name}]`).disabled = isDayOff;
}
