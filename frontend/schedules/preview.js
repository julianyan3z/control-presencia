import { showDate } from "../shared/dates.js";
import { element } from "../shared/dom.js";

const DAY_MINUTES = 24 * 60;
const WEEK = {
    MONDAY: "Lunes", TUESDAY: "Martes", WEDNESDAY: "Miércoles", THURSDAY: "Jueves",
    FRIDAY: "Viernes", SATURDAY: "Sábado", SUNDAY: "Domingo",
};

/** Draws one line per day. A bar that crosses midnight stays on the day it starts. */
export function drawPreview(target, schedule) {
    target.replaceChildren(...linesOf(schedule).map(drawLine));
}

function linesOf(schedule) {
    if (schedule.type === "ROTATING") return schedule.shifts.map(shiftLine);
    if (schedule.type === "ON_CALL") return schedule.duties.filter(duty => duty.start).map(dutyLine);
    return Object.entries(WEEK).map(([day, name]) => {
        const slots = schedule.days.includes(day) ? schedule.slots : [];
        return { label: name, bars: slots.filter(isComplete).map(slot => slotBar(slot)) };
    });
}

function shiftLine(shift, index) {
    const bars = isComplete(shift) ? [slotBar(shift, `${shift.name} `)] : [];
    return { label: `Día ${index + 1}`, bars };
}

function dutyLine(duty) {
    const [date, time] = duty.start.split("T");
    const start = minutesOf(time);
    const text = `${time}, ${duty.durationMinutes / 60} h`;
    return { label: showDate(date).slice(0, -5), bars: [{ start, end: start + duty.durationMinutes, text }] };
}

function slotBar(slot, prefix = "") {
    const start = minutesOf(slot.start);
    const end = minutesOf(slot.end);
    const crossesMidnight = end <= start;
    return {
        start,
        end: crossesMidnight ? end + DAY_MINUTES : end,
        text: `${prefix}${slot.start}–${slot.end}`,
    };
}

function isComplete(slot) {
    return Boolean(slot.start && slot.end);
}

function minutesOf(time) {
    const [hours, minutes] = time.split(":").map(Number);
    return hours * 60 + minutes;
}

function drawLine({ label, bars }) {
    const line = element("div", "", "preview-day");
    const track = element("div", bars.length === 0 ? "Libre" : "", "track");
    track.append(...bars.map(drawBar));
    line.append(element("span", label), track);
    return line;
}

function drawBar({ start, end, text }) {
    const bar = element("div", text, "bar");
    bar.title = text;
    bar.style.left = `${start / DAY_MINUTES * 100}%`;
    bar.style.width = `${(Math.min(end, DAY_MINUTES) - start) / DAY_MINUTES * 100}%`;
    return bar;
}
