import { api } from "../shared/api.js";
import { showDate } from "../shared/dates.js";
import { element, fillSelect, showMessage } from "../shared/dom.js";
import { errorText } from "../shared/errors.js";
import { startScheduleForm } from "./schedule-form.js";
import { onSubmit } from "./submit.js";

const assignmentForm = document.querySelector("#assignment-form");
const holidayForm = document.querySelector("#holiday-form");
const exceptionForm = document.querySelector("#exception-form");
let people = [];
let schedules = [];

async function loadPeople() {
    people = await api.people();
    const groups = [...new Set(people.map(person => person.group))];
    const target = assignmentForm.elements.target;
    fillSelect(target, groups, group => `group:${group}`, group => `Grupo ${group}`);
    fillSelect(target, people, person => `personId:${person.id}`, person => person.name);
    fillSelect(exceptionForm.elements.person, people, person => person.id, person => person.name);
}

async function loadSchedules() {
    schedules = await api.schedules();
    const select = assignmentForm.elements.schedule;
    select.replaceChildren();
    fillSelect(select, schedules, schedule => schedule.id, schedule => schedule.name);
}

async function showAssignments() {
    showList("#assignments", await api.assignments(), assignment => {
        const target = assignment.group ? `Grupo ${assignment.group}` : nameOf(people, assignment.personId);
        return `${target}: ${nameOf(schedules, assignment.scheduleId)}, ${periodText(assignment)}`;
    });
}

async function showHolidays() {
    showList("#holidays", await api.holidays(), holiday => `${showDate(holiday.date)}: ${holiday.name}`);
}

async function showExceptions() {
    showList("#exceptions", await api.exceptions(), exception => {
        const hours = exception.slots.map(slot => `${slot.start}–${slot.end}`).join(" y ") || "libra";
        return `${nameOf(people, exception.personId)}: ${exception.reason} (${hours}), ${periodText(exception)}`;
    });
}

function showList(listId, items, textOf) {
    document.querySelector(listId).replaceChildren(...items.map(item => element("li", textOf(item))));
}

function nameOf(items, id) {
    return items.find(item => item.id === id)?.name ?? id;
}

function periodText({ from, to }) {
    return to ? `del ${showDate(from)} al ${showDate(to)}` : `desde el ${showDate(from)}`;
}

async function saveAssignment({ schedule, target, from, to }) {
    const [field, ...rest] = target.value.split(":");
    await api.assign({
        scheduleId: schedule.value, [field]: rest.join(":"), from: from.value, to: to.value || undefined,
    });
    await showAssignments();
}

async function saveHoliday({ date, name }) {
    await api.addHoliday({ date: date.value, name: name.value });
    await showHolidays();
}

async function saveException({ person, reason, from, to, start, end }) {
    const hasHours = start.value || end.value;
    await api.addException({
        personId: person.value, reason: reason.value, from: from.value, to: to.value || undefined,
        slots: hasHours ? [{ start: start.value, end: end.value }] : [],
    });
    await showExceptions();
}

async function start() {
    startScheduleForm(loadSchedules);
    onSubmit(assignmentForm, saveAssignment, "Horario asignado.");
    onSubmit(holidayForm, saveHoliday, "Festivo añadido.");
    onSubmit(exceptionForm, saveException, "Guardado.");
    try {
        await Promise.all([loadPeople(), loadSchedules()]);
        await Promise.all([showAssignments(), showHolidays(), showExceptions()]);
    } catch (error) {
        showMessage(document.querySelector("#schedule-form .message"), errorText(error), "bad");
    }
}

start();
