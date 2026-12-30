import { api } from "../shared/api.js";
import { daysAgo, showMinutes } from "../shared/dates.js";
import { element, fillSelect, showMessage } from "../shared/dom.js";
import { errorText } from "../shared/errors.js";
import { dayRow, statusLabel } from "./day-row.js";
import { INCIDENTS } from "./labels.js";

const form = document.querySelector("#filters");
const person = document.querySelector("#person");
const from = document.querySelector("#from");
const to = document.querySelector("#to");
const incident = document.querySelector("#incident");
const message = document.querySelector("#message");
const report = document.querySelector("#report");

function prepareFilters(people) {
    fillSelect(person, people, item => item.id, item => item.name);
    fillSelect(incident, Object.entries(INCIDENTS), ([type]) => type, ([, name]) => `Solo: ${name}`);
    from.value = daysAgo(14);
    to.value = daysAgo(0);
}

async function showTeam(people) {
    const today = daysAgo(0);
    const reports = await Promise.all(people.map(item => api.attendance(item.id, today, today)));
    const items = people.map((item, i) => {
        const row = element("li");
        row.append(element("span", item.name), statusLabel(reports[i].days[0].status));
        return row;
    });
    document.querySelector("#team").replaceChildren(...items);
}

async function showReport() {
    report.hidden = true;
    const attendance = await api.attendance(person.value, from.value, to.value);
    showTotals(attendance);
    showDays(attendance.days.filter(isWanted));
    report.hidden = false;
}

function showTotals(attendance) {
    document.querySelector("#expected").textContent = showMinutes(attendance.expectedMinutes);
    document.querySelector("#worked").textContent = showMinutes(attendance.workedMinutes);
    document.querySelector("#balance").textContent = showMinutes(attendance.balanceMinutes);
}

function showDays(days) {
    document.querySelector("#days").replaceChildren(...days.map(dayRow));
    document.querySelector("#empty").hidden = days.length > 0;
}

function isWanted(day) {
    if (incident.value === "") return true;
    if (incident.value === "ANY") return day.incidents.length > 0;
    return day.incidents.some(item => item.type === incident.value);
}

async function start() {
    const people = await api.people();
    prepareFilters(people);
    await Promise.all([showTeam(people), showReport()]);
}

async function attempt(action) {
    showMessage(message, "", "");
    try {
        await action();
    } catch (error) {
        showMessage(message, errorText(error), "bad");
    }
}

form.addEventListener("submit", event => {
    event.preventDefault();
    attempt(showReport);
});

attempt(start);
