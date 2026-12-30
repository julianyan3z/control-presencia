import { api } from "../shared/api.js";
import { daysAgo, showDate, showTime, toIsoDate } from "../shared/dates.js";
import { element, fillSelect, showMessage } from "../shared/dom.js";
import { errorText } from "../shared/errors.js";

const person = document.querySelector("#person");
const state = document.querySelector("#state");
const inButton = document.querySelector("#in");
const outButton = document.querySelector("#out");
const message = document.querySelector("#message");
const recent = document.querySelector("#recent");
const eventList = document.querySelector("#events");

function showClock() {
    const now = new Date();
    document.querySelector("#today").textContent = showDate(toIsoDate(now));
    document.querySelector("#time").textContent = now.toLocaleTimeString("es-ES");
}

async function loadPeople() {
    const people = await api.people();
    fillSelect(person, people, item => item.id, item => item.name);
}

async function showPerson() {
    const personId = person.value;
    clearPerson();
    if (!personId) return;
    const [presence, events] = await Promise.all([
        api.presence(personId),
        api.clockEvents(personId, daysAgo(1), daysAgo(0)),
    ]);
    if (personId !== person.value) return;
    showState(presence.present, events);
    showEvents(events);
}

function clearPerson() {
    state.textContent = "";
    recent.hidden = true;
    setButtonsEnabled(false);
}

/** Both buttons stay available: whoever forgot to clock out has to be able to clock in again. */
function showState(present, events) {
    const forgotten = present && events.length === 0;
    if (forgotten) state.textContent = "Tienes una salida antigua sin fichar. Si empiezas ahora, ficha la entrada.";
    else state.textContent = present ? "Estás dentro." : "Estás fuera.";
    inButton.classList.toggle("secondary", present && !forgotten);
    outButton.classList.toggle("secondary", !present || forgotten);
    setButtonsEnabled(true);
}

function showEvents(events) {
    const rows = events.toReversed().map(event => {
        const row = element("li");
        row.append(element("span", event.type === "IN" ? "Entrada" : "Salida"));
        row.append(element("span", `${showDate(event.at.slice(0, 10))}, ${showTime(event.at)}`));
        return row;
    });
    eventList.replaceChildren(...rows);
    recent.hidden = events.length === 0;
}

async function clock(type) {
    setButtonsEnabled(false);
    const event = await api.clock(person.value, type);
    const name = type === "IN" ? "Entrada registrada" : "Salida registrada";
    showMessage(message, `${name} a las ${showTime(event.at)}.`, "good");
    await showPerson();
}

function setButtonsEnabled(enabled) {
    inButton.disabled = !enabled;
    outButton.disabled = !enabled;
}

/** Runs an action and shows its error, if there is one. */
async function attempt(action) {
    showMessage(message, "", "");
    try {
        await action();
    } catch (error) {
        showMessage(message, errorText(error), "bad");
        setButtonsEnabled(person.value !== "");
    }
}

person.addEventListener("change", () => attempt(showPerson));
inButton.addEventListener("click", () => attempt(() => clock("IN")));
outButton.addEventListener("click", () => attempt(() => clock("OUT")));

showClock();
setInterval(showClock, 1000);
attempt(loadPeople);
